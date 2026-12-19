package at.wrk.tafel.admin.backend.modules.distribution.internal

import at.wrk.tafel.admin.backend.common.auth.model.TafelAuthentication
import at.wrk.tafel.admin.backend.common.pdf.PDFService
import at.wrk.tafel.admin.backend.database.common.audit.AuditLogWriter
import at.wrk.tafel.admin.backend.database.common.audit.AuditOperation
import at.wrk.tafel.admin.backend.database.common.audit.AuditScope
import at.wrk.tafel.admin.backend.database.common.lock.AdvisoryLockKey
import at.wrk.tafel.admin.backend.database.common.lock.AdvisoryLockService
import at.wrk.tafel.admin.backend.database.model.auth.UserRepository
import at.wrk.tafel.admin.backend.database.model.distribution.*
import at.wrk.tafel.admin.backend.database.model.distribution.GoodwillPackageListRow
import at.wrk.tafel.admin.backend.database.model.distribution.GoodwillPackageMatchRow
import at.wrk.tafel.admin.backend.database.model.household.GoodwillCustomerMatchRow
import at.wrk.tafel.admin.backend.database.model.household.HouseholdEntity
import at.wrk.tafel.admin.backend.database.model.household.HouseholdRepository
import at.wrk.tafel.admin.backend.database.model.logistics.FoodCollectionEntity
import at.wrk.tafel.admin.backend.database.model.logistics.RouteRepository
import at.wrk.tafel.admin.backend.database.model.logistics.ShelterRepository
import at.wrk.tafel.admin.backend.database.model.person.PersonEntity
import at.wrk.tafel.admin.backend.modules.base.country.testCountry1
import at.wrk.tafel.admin.backend.modules.base.exception.BusinessRuleException
import at.wrk.tafel.admin.backend.modules.base.exception.ConflictException
import at.wrk.tafel.admin.backend.modules.base.exception.NotFoundException
import at.wrk.tafel.admin.backend.modules.distribution.events.AllTicketsProcessedEvent
import at.wrk.tafel.admin.backend.modules.distribution.events.CheckinStartedEvent
import at.wrk.tafel.admin.backend.modules.distribution.events.DistributionClosedEvent
import at.wrk.tafel.admin.backend.modules.distribution.events.DistributionStartedEvent
import at.wrk.tafel.admin.backend.modules.distribution.events.FoodHandoutStartedEvent
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.DistributionItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.DistributionUpdateResponse
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillCustomerMatchItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillPackageItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillPackageListItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillPackageMatch
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillRecipient
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.HouseholdListItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.HouseholdListPdfModel
import at.wrk.tafel.admin.backend.modules.distribution.internal.ticket.TicketScreenTicketResponse
import at.wrk.tafel.admin.backend.modules.logistics.*
import at.wrk.tafel.admin.backend.security.testUser
import at.wrk.tafel.admin.backend.security.testUserEntity
import at.wrk.tafel.admin.backend.security.testUserPermissions
import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.github.romankh3.image.comparison.ImageComparison
import com.github.romankh3.image.comparison.model.ImageComparisonState
import com.github.romankh3.image.comparison.model.Rectangle
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.RelaxedMockK
import io.mockk.impl.annotations.SpyK
import io.mockk.junit5.MockKExtension
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.apache.commons.io.FileUtils
import org.apache.commons.io.IOUtils
import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.*
import org.junit.jupiter.api.extension.ExtendWith
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.util.MimeTypeUtils
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.imageio.ImageIO

@ExtendWith(MockKExtension::class)
internal class DistributionServiceTest {

    companion object {
        private val comparisonResultDirectory = File(
            System.getProperty("user.dir"),
            "build/custom-test-results/distributionservice-customerlist-comparison-results",
        )
        private const val CUSTOMER_LIST_REFERENCES_PATH = "/pdf-references/distribution/customerlist-references"

        @JvmStatic
        @BeforeAll
        fun beforeAll() {
            comparisonResultDirectory.mkdirs()
        }
    }

    @RelaxedMockK
    private lateinit var distributionRepository: DistributionRepository

    @RelaxedMockK
    private lateinit var userRepository: UserRepository

    @RelaxedMockK
    private lateinit var distributionHouseholdRepository: DistributionHouseholdRepository

    @RelaxedMockK
    private lateinit var householdRepository: HouseholdRepository

    @RelaxedMockK
    private lateinit var pdfService: PDFService

    @SpyK
    private var transactionTemplate: TransactionTemplate = TransactionTemplate(mockk(relaxed = true))

    @RelaxedMockK
    private lateinit var shelterRepository: ShelterRepository

    @RelaxedMockK
    private lateinit var routeRepository: RouteRepository

    @RelaxedMockK
    private lateinit var advisoryLockService: AdvisoryLockService

    @RelaxedMockK
    private lateinit var eventPublisher: ApplicationEventPublisher

    @RelaxedMockK
    private lateinit var auditLogWriter: AuditLogWriter

    @InjectMockKs
    private lateinit var service: DistributionService

    private val authentication = TafelAuthentication(
        sessionKey = "TOKEN",
        username = testUser.username,
        authorities = testUserPermissions.map { SimpleGrantedAuthority(it.key) },
    )

    private lateinit var testHouseholdEntity1: HouseholdEntity
    private lateinit var testHouseholdEntity2: HouseholdEntity

    @BeforeEach
    fun beforeEach() {
        SecurityContextHolder.setContext(SecurityContextImpl(authentication))

        testHouseholdEntity1 = HouseholdEntity(householdId = 100, validUntil = LocalDate.now(), locked = false).apply {
            id = 1
            issuer = testUserEntity
            createdAt = LocalDateTime.now()
            addressStreet = "Test-Straße"
            addressHouseNumber = "100"
            addressStairway = "1"
            addressPostalCode = 1010
            addressDoor = "21"
            addressCity = "Wien"
            telephoneNumber = "0043660123123"
            email = "test@mail.com"
        }
        run {
            val mainPersonEntity = PersonEntity(household = testHouseholdEntity1, country = testCountry1, isMainPerson = true)
            mainPersonEntity.id = 1
            mainPersonEntity.lastname = "Mustermann"
            mainPersonEntity.firstname = "Max"
            mainPersonEntity.birthDate = LocalDate.now().minusYears(30)
            mainPersonEntity.employer = "Employer 123"
            mainPersonEntity.income = BigDecimal("1000")
            mainPersonEntity.incomeDue = LocalDate.now()

            val addPerson1 = PersonEntity(household = testHouseholdEntity1, country = testCountry1)
            addPerson1.id = 2
            addPerson1.lastname = "Add pers 1"
            addPerson1.firstname = "Add pers 1"
            addPerson1.birthDate = LocalDate.now().minusYears(5)
            addPerson1.income = BigDecimal("100")
            addPerson1.incomeDue = LocalDate.now()
            addPerson1.excludeFromHousehold = false

            val addPerson2 = PersonEntity(household = testHouseholdEntity1, country = testCountry1)
            addPerson2.id = 3
            addPerson2.lastname = "Add pers 2"
            addPerson2.firstname = "Add pers 2"
            addPerson2.birthDate = LocalDate.now().minusYears(2)
            addPerson2.excludeFromHousehold = true

            testHouseholdEntity1.persons = mutableListOf(mainPersonEntity, addPerson1, addPerson2)
            testHouseholdEntity1.mainPerson = mainPersonEntity
        }

        testHouseholdEntity2 = HouseholdEntity(householdId = 200, validUntil = LocalDate.now(), locked = false).apply {
            id = 2
            createdAt = LocalDateTime.now()
            addressStreet = "Test-Straße 2"
            addressHouseNumber = "200"
            addressStairway = "1-2"
            addressPostalCode = 1010
            addressDoor = "21-2"
            addressCity = "Wien 2"
            telephoneNumber = "0043660123123"
            email = "test2@mail.com"
        }
        run {
            val mainPersonEntity = PersonEntity(household = testHouseholdEntity2, country = testCountry1, isMainPerson = true)
            mainPersonEntity.id = 20
            mainPersonEntity.lastname = "Mustermann"
            mainPersonEntity.firstname = "Max 2"
            mainPersonEntity.birthDate = LocalDate.now().minusYears(22)
            mainPersonEntity.employer = "Employer 123-2"
            mainPersonEntity.income = BigDecimal("2000")
            mainPersonEntity.incomeDue = LocalDate.now()

            testHouseholdEntity2.persons = mutableListOf(mainPersonEntity)
            testHouseholdEntity2.mainPerson = mainPersonEntity
        }

        every { userRepository.findByUsername(authentication.username!!) } returns testUserEntity
        every { advisoryLockService.withLock<Any>(any(), any()) } answers { secondArg<() -> Any>().invoke() }
        answerTicketQueriesFromTheDistribution()
    }

    /**
     * The tests describe a day through `DistributionEntity.households`; the repository's single-ticket
     * reads and counts answer from that list, the way the database would from its rows. What those
     * queries really select is covered by `DistributionTicketQueriesIT`.
     */
    private fun answerTicketQueriesFromTheDistribution() {
        val deletedTicketIds = mutableSetOf<Long>()
        fun tickets() = distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc()
            ?.households.orEmpty()
            .filterNot { it.id in deletedTicketIds }

        every { distributionHouseholdRepository.findByDistributionIdAndTicketNumber(any(), any()) } answers {
            tickets().firstOrNull { it.ticketNumber == secondArg<Int>() }
        }
        every { distributionHouseholdRepository.findByDistributionIdAndHouseholdHouseholdId(any(), any()) } answers {
            tickets().filter { it.household?.householdId == secondArg<Long>() }.minByOrNull { it.processed }
        }
        every { distributionHouseholdRepository.findByIdAndDistributionId(any(), any()) } answers {
            tickets().firstOrNull { it.id == firstArg<Long>() }
        }
        // the queue order: numbered tickets first, then the goodwill packages (no number) by id
        val callOrder = compareBy<DistributionHouseholdEntity, Int?>(nullsLast()) { it.ticketNumber }.thenBy { it.id }
        every { distributionHouseholdRepository.findNextUnprocessed(any()) } answers {
            tickets().filterNot { it.processed }.minWithOrNull(callOrder)
        }
        every { distributionHouseholdRepository.findLastProcessed(any()) } answers {
            tickets().filter { it.processed }.maxWithOrNull(callOrder)
        }
        every { distributionHouseholdRepository.countByDistributionIdAndProcessedTrue(any()) } answers { tickets().count { it.processed } }
        every { distributionHouseholdRepository.countAllByDistributionId(any()) } answers { tickets().size }
        every { distributionHouseholdRepository.existsByDistributionIdAndProcessedFalse(any()) } answers { tickets().any { !it.processed } }
        every { distributionHouseholdRepository.deleteUnprocessed(any()) } answers { if (deletedTicketIds.add(firstArg())) 1 else 0 }
    }

    @AfterEach
    fun afterEach() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `get distributions`() {
        every { distributionRepository.getDistributionEntityByEndedAtIsNotNullOrderByStartedAtDesc() } returns listOf(
            testDistributionEntity,
        )

        val distributions = service.getDistributions()

        assertThat(distributions).hasSameElementsAs(listOf(testDistributionEntity))
    }

    @Test
    fun `get distribution items`() {
        every { distributionRepository.getDistributionEntityByEndedAtIsNotNullOrderByStartedAtDesc() } returns listOf(
            testDistributionEntity,
        )

        val distributionItems = service.getDistributionItems()

        assertThat(distributionItems).containsExactly(
            DistributionItem(
                id = testDistributionEntity.id!!,
                startedAt = testDistributionEntity.startedAt!!,
                endedAt = testDistributionEntity.endedAt,
            ),
        )
    }

    @Test
    fun `create new distribution`() {
        every { userRepository.findByUsername(authentication.username!!) } returns testUserEntity
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val distributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity)
        distributionEntity.id = 123
        every { distributionRepository.save(any()) } returns distributionEntity
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            block.invoke()
            true
        }

        val distribution = service.createNewDistribution()

        assertThat(distribution).isEqualTo(distributionEntity)

        verify {
            distributionRepository.save(
                withArg {
                    assertThat(it.startedAt).isBetween(LocalDateTime.now().minusSeconds(1), LocalDateTime.now())
                    assertThat(it.endedAt).isNull()
                    assertThat(it.startedByUser).isEqualTo(testUserEntity)
                },
            )
        }
        verify { eventPublisher.publishEvent(DistributionStartedEvent(distributionEntity.id!!)) }
    }

    @Test
    fun `create new distribution publishes DistributionStartedEvent after the lock was released`() {
        every { userRepository.findByUsername(authentication.username!!) } returns testUserEntity
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val distributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity)
        distributionEntity.id = 123
        every { distributionRepository.save(any()) } returns distributionEntity

        var lockHeld = false
        var lockHeldWhilePublishing: Boolean? = null
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            lockHeld = true
            block.invoke()
            lockHeld = false
            true
        }
        every { eventPublisher.publishEvent(any<DistributionStartedEvent>()) } answers {
            lockHeldWhilePublishing = lockHeld
        }

        service.createNewDistribution()

        // The lock is transaction-level, so publishing inside the locked block would hold the lock,
        // its transaction and its connection for as long as the listeners take (push fan-out included).
        assertThat(lockHeldWhilePublishing).isEqualTo(false)
    }

    @Test
    fun `create new distribution forwards the error when publishing DistributionStartedEvent fails`() {
        every { userRepository.findByUsername(authentication.username!!) } returns testUserEntity
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val distributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity)
        distributionEntity.id = 123
        every { distributionRepository.save(any()) } returns distributionEntity
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            block.invoke()
            true
        }
        every { eventPublisher.publishEvent(any<DistributionStartedEvent>()) } throws IllegalStateException("Test exception")

        val exception = assertThrows<IllegalStateException> { service.createNewDistribution() }
        assertThat(exception.message).isEqualTo("Test exception")
    }

    @Test
    fun `create new distribution logs the start under the correct logger`() {
        every { userRepository.findByUsername(authentication.username!!) } returns testUserEntity
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val distributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity)
        distributionEntity.id = 123
        every { distributionRepository.save(any()) } returns distributionEntity
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            block.invoke()
            true
        }

        val logger = LoggerFactory.getLogger(DistributionService::class.java) as Logger
        val logAppender = ListAppender<ILoggingEvent>().apply { start() }
        logger.addAppender(logAppender)

        try {
            service.createNewDistribution()

            assertThat(logAppender.list).anySatisfy {
                assertThat(it.level).isEqualTo(Level.INFO)
                assertThat(it.formattedMessage).contains("Started distribution").contains("123")
            }
        } finally {
            logger.detachAppender(logAppender)
        }
    }

    @Test
    fun `create new distribution item`() {
        every { userRepository.findByUsername(authentication.username!!) } returns testUserEntity
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val distributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity)
        distributionEntity.id = 123
        every { distributionRepository.save(any()) } returns distributionEntity
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            block.invoke()
            true
        }

        val distributionItem = service.createNewDistributionItem()

        assertThat(distributionItem).isEqualTo(
            DistributionItem(
                id = distributionEntity.id!!,
                startedAt = distributionEntity.startedAt!!,
                endedAt = distributionEntity.endedAt,
            ),
        )
    }

    @Test
    fun `create new distribution with existing ongoing distribution`() {
        val ongoingDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns ongoingDistribution
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            block.invoke()
            true
        }

        val exception = assertThrows<ConflictException> {
            service.createNewDistribution()
        }

        assertThat(exception.body.detail).isEqualTo("Ausgabe bereits gestartet!")
    }

    @Test
    fun `create new distribution with existing lock`() {
        every { advisoryLockService.tryWithLock(any(), any()) } returns false

        val exception = assertThrows<ConflictException> {
            service.createNewDistribution()
        }

        assertThat(exception.body.detail).isEqualTo("Eine neue Ausgabe wird gerade gestartet. Bitte kurz warten und im Anschluss die Seite neu laden.")
    }

    @Test
    fun `current distribution found`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        val distribution = service.getCurrentDistribution()

        assertThat(distribution!!.id).isEqualTo(testDistributionEntity.id)
    }

    @Test
    fun `current distribution not found`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val distribution = service.getCurrentDistribution()

        assertThat(distribution).isNull()
    }

    @Test
    fun `current distribution update carries the registered customer count`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { distributionHouseholdRepository.countAllByDistributionId(activeDistribution.id!!) } returns 42

        val update = service.getCurrentDistributionUpdate()

        assertThat(update).isEqualTo(
            DistributionUpdateResponse(
                distribution = DistributionItem(
                    id = activeDistribution.id!!,
                    startedAt = activeDistribution.startedAt!!,
                    endedAt = activeDistribution.endedAt,
                ),
                registeredCustomers = 42,
            ),
        )
    }

    @Test
    fun `current distribution update without an open distribution has no count`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val update = service.getCurrentDistributionUpdate()

        assertThat(update).isEqualTo(DistributionUpdateResponse(distribution = null, registeredCustomers = null))
    }

    @Test
    fun `has current distribution true`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity.apply { endedAt = null }

        assertThat(service.hasCurrentDistribution()).isTrue()
    }

    @Test
    fun `has current distribution false`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        assertThat(service.hasCurrentDistribution()).isFalse()
    }

    @Test
    fun `close distribution when open`() {
        val distributionEntity = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns distributionEntity

        val savedDistributionId = 123L
        val savedDistribution = mockk<DistributionEntity>()
        every { savedDistribution.id } returns savedDistributionId
        every { savedDistribution.startedAt } returns LocalDateTime.now().minusHours(1)
        every { savedDistribution.endedAt } returns LocalDateTime.now()
        every { distributionRepository.save(any()) } returns savedDistribution

        every { userRepository.findByUsername(authentication.username!!) } returns testUserEntity
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            block.invoke()
            true
        }

        service.closeDistribution()

        verify {
            distributionRepository.save(
                withArg {
                    assertThat(it.endedAt).isBetween(LocalDateTime.now().minusSeconds(5), LocalDateTime.now())
                    assertThat(it.endedByUser).isEqualTo(testUserEntity)
                },
            )
        }
        verify { eventPublisher.publishEvent(DistributionEndedEvent(savedDistributionId)) }
        verify(exactly = 1) { transactionTemplate.transactionManager }
    }

    @Test
    fun `close distribution forwards the error when publishing DistributionEndedEvent fails`() {
        val distributionEntity = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns distributionEntity

        val savedDistributionId = 123L
        val savedDistribution = mockk<DistributionEntity>()
        every { savedDistribution.id } returns savedDistributionId
        every { savedDistribution.startedAt } returns LocalDateTime.now().minusHours(1)
        every { savedDistribution.endedAt } returns LocalDateTime.now()
        every { distributionRepository.save(any()) } returns savedDistribution

        every { userRepository.findByUsername(authentication.username!!) } returns testUserEntity
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            block.invoke()
            true
        }
        every { eventPublisher.publishEvent(any<DistributionEndedEvent>()) } throws IllegalStateException("Test exception")

        val exception = assertThrows<IllegalStateException> { service.closeDistribution() }
        assertThat(exception.message).isEqualTo("Test exception")
    }

    @Test
    fun `validate close distribution when not open`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val result = service.validateClose()

        assertThat(result.errors).containsExactly("Ausgabe nicht gestartet!")
        assertThat(result.warnings).isEmpty()
    }

    @Test
    fun `close distribution with existing lock`() {
        every { advisoryLockService.tryWithLock(any(), any()) } returns false

        val exception = assertThrows<ConflictException> {
            service.closeDistribution()
        }

        assertThat(exception.body.detail).isEqualTo("Die Ausgabe wird gerade geschlossen. Bitte kurz warten und im Anschluss die Seite neu laden.")
    }

    @Test
    fun `close distribution already closed by a concurrent request returns a conflict instead of crashing`() {
        // Simulates the race where the interceptor's active-distribution check passed before this
        // request acquired the lock, but a concurrent close already committed by the time it did.
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null
        every { advisoryLockService.tryWithLock(any(), any()) } answers {
            val block = secondArg<() -> Unit>()
            block.invoke()
            true
        }

        val exception = assertThrows<ConflictException> {
            service.closeDistribution()
        }

        assertThat(exception.body.detail).isEqualTo("Ausgabe bereits geschlossen!")
        verify(exactly = 0) { eventPublisher.publishEvent(any<DistributionEndedEvent>()) }
    }

    @Test
    fun `validate close distribution when statistic data is missing`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            endedAt = null
        }

        val result = service.validateClose()

        assertThat(result.errors).containsExactly("Statistik-Daten fehlen!")
        assertThat(result.warnings).isEmpty()
    }

    @Test
    fun `validate close distribution when not all routes are recorded`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            endedAt = null
            statistic = testDistributionStatisticEntity
            foodCollections = listOf(
                testFoodCollectionRoute1Entity,
            )
        }
        every { routeRepository.findByEnabledIsTrue() } returns listOf(testRoute1, testRoute2, testRoute3)

        val result = service.validateClose()

        assertThat(result.errors).isEmpty()
        assertThat(result.warnings).containsExactly("Die Route(n) Route 2, Route 3 wurden nicht erfasst!")
    }

    @Test
    fun `validate close distribution when a route is missing data`() {
        val distributionForRouteCheck = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            endedAt = null
            statistic = testDistributionStatisticEntity
        }
        distributionForRouteCheck.foodCollections = listOf(
            FoodCollectionEntity(distribution = distributionForRouteCheck, route = testRoute1),
            FoodCollectionEntity(distribution = distributionForRouteCheck, route = testRoute2),
        )
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns distributionForRouteCheck
        every { routeRepository.findByEnabledIsTrue() } returns listOf(testRoute1, testRoute2)

        val result = service.validateClose()

        assertThat(result.errors).containsExactly("Die Route(n) Route 1, Route 2 sind unvollständig!")
        assertThat(result.warnings).isEmpty()
    }

    @Test
    fun `assign customer without existing customer`() {
        val householdId = 1L
        val ticketNumber = 200

        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { householdRepository.findByHouseholdId(householdId) } returns null

        val exception = assertThrows<NotFoundException> {
            service.assignHouseholdToDistribution(
                householdId = householdId,
                ticketNumber = ticketNumber,
            )
        }

        assertThat(exception.body.detail).isEqualTo("Kunde Nr. $householdId nicht vorhanden!")
    }

    @Test
    fun `assign customer successful`() {
        val householdId = 1L
        val ticketNumber = 200

        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { householdRepository.findByHouseholdId(householdId) } returns testHouseholdEntity1
        every { distributionHouseholdRepository.save(any()) } returns mockk()

        service.assignHouseholdToDistribution(
            householdId = householdId,
            ticketNumber = ticketNumber,
        )

        verify {
            distributionHouseholdRepository.save(
                withArg {
                    assertThat(it.household).isEqualTo(testHouseholdEntity1)
                    assertThat(it.distribution).isEqualTo(activeDistribution)
                    assertThat(it.ticketNumber).isEqualTo(ticketNumber)
                },
            )
        }
        verify { advisoryLockService.withLock<Any>(AdvisoryLockKey.ASSIGN_HOUSEHOLD_TO_DISTRIBUTION, any()) }
    }

    /**
     * Regression guard (issue #3602): without taking CLOSE_DISTRIBUTION, this check-in could
     * straddle an in-flight closeDistribution() - turning getCurrentDistribution()!! into an NPE, or
     * committing after DistributionEndedEventListener already read the closing distribution's
     * households, silently excluding this one from that day's statistics/cost-contribution tracking.
     */
    @Test
    fun `assign customer takes the CLOSE_DISTRIBUTION lock before the assign lock`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { householdRepository.findByHouseholdId(any()) } returns testHouseholdEntity1
        every { distributionHouseholdRepository.save(any()) } returns mockk()

        service.assignHouseholdToDistribution(householdId = 1L, ticketNumber = 200)

        verify(exactly = 1) { advisoryLockService.acquireLock(AdvisoryLockKey.CLOSE_DISTRIBUTION) }
    }

    /**
     * The repository's conditional UPDATE is what decides whether this check-in was the first one -
     * a returned 1 means this caller won the stamp, so it is the one that announces the phase.
     */
    @Test
    fun `assign customer publishes CheckinStartedEvent when it is the first check-in`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { householdRepository.findByHouseholdId(any()) } returns testHouseholdEntity1
        every { distributionHouseholdRepository.save(any()) } returns mockk()
        every { distributionRepository.markCheckinStarted(activeDistribution.id!!, any()) } returns 1

        service.assignHouseholdToDistribution(householdId = 1L, ticketNumber = 200)

        verify { eventPublisher.publishEvent(CheckinStartedEvent(activeDistribution.id!!)) }
    }

    @Test
    fun `assign customer publishes no CheckinStartedEvent when the phase was already stamped`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { householdRepository.findByHouseholdId(any()) } returns testHouseholdEntity1
        every { distributionHouseholdRepository.save(any()) } returns mockk()
        every { distributionRepository.markCheckinStarted(any(), any()) } returns 0

        service.assignHouseholdToDistribution(householdId = 1L, ticketNumber = 200)

        verify(exactly = 0) { eventPublisher.publishEvent(any<CheckinStartedEvent>()) }
    }

    @Test
    fun `assign customer with existing entry (update)`() {
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
            )
        }
        val householdId = 1L
        val updatedTicketNumber = 300

        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { householdRepository.findByHouseholdId(householdId) } returns testHouseholdEntity1
        every { distributionHouseholdRepository.save(any()) } returns mockk()

        service.assignHouseholdToDistribution(
            householdId = householdId,
            ticketNumber = updatedTicketNumber,
        )

        verify {
            distributionHouseholdRepository.save(
                withArg {
                    assertThat(it.household).isEqualTo(testHouseholdEntity1)
                    assertThat(it.distribution).isEqualTo(testDistributionEntity)
                    assertThat(it.ticketNumber).isEqualTo(updatedTicketNumber)
                },
            )
        }
    }

    @Test
    fun `assign existing ticketnumber to another customer`() {
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
            )
        }
        val householdId = 2L
        val ticketNumber = 50

        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { householdRepository.findByHouseholdId(householdId) } returns testHouseholdEntity1

        val exception = assertThrows<ConflictException> {
            service.assignHouseholdToDistribution(
                householdId = householdId,
                ticketNumber = ticketNumber,
            )
        }
        assertThat(exception.body.detail).isEqualTo("Ticketnummer $ticketNumber bereits vergeben!")
    }

    @Test
    fun `re-submitting a household's own already-assigned ticket number is accepted, not rejected as taken`() {
        // A distinct local household/entry rather than the shared testDistributionHouseholdEntity1 -
        // assignHouseholdToDistribution mutates the existing entry in place (entry.household,
        // entry.processed), which would otherwise corrupt that shared singleton for every other test
        // still relying on its original state.
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                DistributionHouseholdEntity(
                    distribution = this,
                    household = testHouseholdEntity1,
                    ticketNumber = 50,
                    processed = true,
                ).apply { id = 999 },
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { householdRepository.findByHouseholdId(100) } returns testHouseholdEntity1
        every { distributionHouseholdRepository.save(any()) } returns mockk()

        service.assignHouseholdToDistribution(householdId = 100, ticketNumber = 50)

        verify {
            distributionHouseholdRepository.save(
                withArg {
                    assertThat(it.ticketNumber).isEqualTo(50)
                    assertThat(it.processed).isFalse()
                },
            )
        }
    }

    @Test
    fun `assign a locked household is refused`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        testHouseholdEntity1.locked = true
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { householdRepository.findByHouseholdId(100) } returns testHouseholdEntity1

        val exception = assertThrows<BusinessRuleException> {
            service.assignHouseholdToDistribution(householdId = 100, ticketNumber = 200)
        }

        assertThat(exception.statusCode.value()).isEqualTo(400)
        assertThat(exception.body.detail).isEqualTo("Kunde Nr. 100 ist gesperrt und kann kein Ticket erhalten!")
        verify(exactly = 0) { distributionHouseholdRepository.save(any()) }
        verify(exactly = 0) { distributionRepository.markCheckinStarted(any(), any()) }
    }

    @Test
    fun `a locked household cannot swap its existing ticket for another one`() {
        testHouseholdEntity1.locked = true
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                DistributionHouseholdEntity(distribution = this, household = testHouseholdEntity1, ticketNumber = 50).apply { id = 999 },
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { householdRepository.findByHouseholdId(100) } returns testHouseholdEntity1

        assertThrows<BusinessRuleException> {
            service.assignHouseholdToDistribution(householdId = 100, ticketNumber = 51)
        }
        verify(exactly = 0) { distributionHouseholdRepository.save(any()) }
    }

    @Test
    fun `a locked household may re-submit the ticket it already holds`() {
        testHouseholdEntity1.locked = true
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                DistributionHouseholdEntity(distribution = this, household = testHouseholdEntity1, ticketNumber = 50).apply { id = 999 },
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { householdRepository.findByHouseholdId(100) } returns testHouseholdEntity1
        every { distributionHouseholdRepository.save(any()) } returns mockk()

        service.assignHouseholdToDistribution(householdId = 100, ticketNumber = 50)

        verify { distributionHouseholdRepository.save(withArg { assertThat(it.ticketNumber).isEqualTo(50) }) }
    }

    @Test
    fun `assign an expired household is still accepted`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        testHouseholdEntity1.validUntil = LocalDate.now().minusMonths(2)
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { householdRepository.findByHouseholdId(100) } returns testHouseholdEntity1
        every { distributionHouseholdRepository.save(any()) } returns mockk()

        service.assignHouseholdToDistribution(householdId = 100, ticketNumber = 200)

        verify { distributionHouseholdRepository.save(withArg { assertThat(it.ticketNumber).isEqualTo(200) }) }
    }

    @Test
    fun `generate customerlist pdf - successful`() {
        val date = LocalDateTime.now()
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            startedAt = date
            endedAt = null
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { distributionHouseholdRepository.findByDistributionId(123) } returns listOf(
            testDistributionHouseholdEntity1,
            testDistributionHouseholdEntity2,
            testDistributionHouseholdEntity3,
        )

        val bytes = ByteArray(0)
        every { pdfService.generatePdf(any(), any()) } returns bytes

        val result = service.generateHouseholdListPdf()

        val expectedFormattedDate = DateTimeFormatter.ofPattern("dd.MM.yyyy").format(date)
        assertThat(result?.filename).isEqualTo("kundenliste-ausgabe-$expectedFormattedDate.pdf")
        assertThat(result?.bytes).isEqualTo(bytes)

        val entrySlot = slot<AuditLogWriter.PendingEntry>()
        verify { auditLogWriter.record(capture(entrySlot)) }
        assertThat(entrySlot.captured.entityType).isEqualTo(AuditScope.DISTRIBUTION_HOUSEHOLD_LIST_ENTITY_TYPE)
        assertThat(entrySlot.captured.entityId).isEqualTo(123L)
        assertThat(entrySlot.captured.businessKey).isEqualTo(expectedFormattedDate)
        assertThat(entrySlot.captured.operation).isEqualTo(AuditOperation.READ)
        assertThat(entrySlot.captured.changedFields).isEmpty()

        val householdListPdfModelSlot = slot<HouseholdListPdfModel>()
        verify {
            pdfService.generatePdf(
                capture(householdListPdfModelSlot),
                withArg {
                    assertThat(it).isEqualTo("/pdf-templates/distribution-customerlist/customerlist.xsl")
                },
            )
        }

        val pdfModel = householdListPdfModelSlot.captured
        assertThat(pdfModel.logoContentType).isEqualTo(MimeTypeUtils.IMAGE_PNG_VALUE)
        assertThat(pdfModel.logoBytes).isNotNull()
        assertThat(pdfModel).usingRecursiveComparison().ignoringFields("logoContentType", "logoBytes").isEqualTo(
            HouseholdListPdfModel(
                logoContentType = MimeTypeUtils.IMAGE_PNG_VALUE,
                logoBytes = ByteArray(0),
                title = "Kundenliste zur Ausgabe vom $expectedFormattedDate",
                halftimeTicketNumber = 51,
                countHouseholdsOverall = 3,
                countPersonsOverall = 4,
                households = listOf(
                    HouseholdListItem(
                        ticketNumber = 50,
                        householdId = 100,
                        countPersons = 2,
                        countInfants = 1,
                    ),
                    HouseholdListItem(
                        ticketNumber = 51,
                        householdId = 200,
                        countPersons = 1,
                        countInfants = 0,
                        halftime = true,
                    ),
                    HouseholdListItem(
                        ticketNumber = 52,
                        householdId = 300,
                        countPersons = 1,
                        countInfants = 0,
                    ),
                ),
            ),
        )
    }

    @Test
    fun `generate customerlist pdf treats a household member with a missing birth date as not an infant`() {
        val household = HouseholdEntity(householdId = 400, validUntil = LocalDate.now(), locked = false).apply {
            id = 4
        }
        val mainPerson = PersonEntity(household = household, country = testCountry1, isMainPerson = true).apply {
            id = 40
            birthDate = LocalDate.now().minusYears(30)
        }
        // birth date unknown - HouseholdEntity.Specs.postProcessingNecessary is what surfaces such
        // households for later correction, they're kept as household members in the meantime
        val addPersonWithoutBirthDate = PersonEntity(household = household, country = testCountry1).apply {
            id = 41
            birthDate = null
            excludeFromHousehold = false
        }
        household.persons = mutableListOf(mainPerson, addPersonWithoutBirthDate)
        household.mainPerson = mainPerson

        val localTestDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
        }
        val distributionHousehold = DistributionHouseholdEntity(
            distribution = localTestDistributionEntity,
            household = household,
            ticketNumber = 60,
        ).apply { id = 60 }

        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns localTestDistributionEntity
        every { distributionHouseholdRepository.findByDistributionId(123) } returns listOf(distributionHousehold)
        every { pdfService.generatePdf(any(), any()) } returns ByteArray(0)

        service.generateHouseholdListPdf()

        val householdListPdfModelSlot = slot<HouseholdListPdfModel>()
        verify { pdfService.generatePdf(capture(householdListPdfModelSlot), any()) }

        assertThat(householdListPdfModelSlot.captured.households).containsExactly(
            HouseholdListItem(ticketNumber = 60, householdId = 400, countPersons = 2, countInfants = 0),
        )
    }

    @Test
    fun `generate customerlist pdf lists goodwill packages after the numbered tickets and counts their persons`() {
        val localTestDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
        }
        val householdTicket = DistributionHouseholdEntity(
            distribution = localTestDistributionEntity,
            household = testHouseholdEntity2,
            ticketNumber = 10,
        ).apply { id = 10 }
        val laterGoodwillTicket = goodwillTicket(localTestDistributionEntity, id = 7, personCount = 2)
        val goodwillTicket = goodwillTicket(localTestDistributionEntity, id = 5, personCount = 3, infantCount = 1)

        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns localTestDistributionEntity
        every { distributionHouseholdRepository.findByDistributionId(123) } returns listOf(laterGoodwillTicket, householdTicket, goodwillTicket)
        every { pdfService.generatePdf(any(), any()) } returns ByteArray(0)

        service.generateHouseholdListPdf()

        val householdListPdfModelSlot = slot<HouseholdListPdfModel>()
        verify { pdfService.generatePdf(capture(householdListPdfModelSlot), any()) }

        val pdfModel = householdListPdfModelSlot.captured
        assertThat(pdfModel.households).containsExactly(
            HouseholdListItem(ticketNumber = 10, householdId = 200, countPersons = 1, countInfants = 0),
            // the halftime can fall on a goodwill package - marked on its row, with no number for the header
            HouseholdListItem(ticketNumber = null, householdId = null, goodwill = true, countPersons = 3, countInfants = 1, halftime = true),
            HouseholdListItem(ticketNumber = null, householdId = null, goodwill = true, countPersons = 2, countInfants = 0),
        )
        assertThat(pdfModel.halftimeTicketNumber).isNull()
        assertThat(pdfModel.countHouseholdsOverall).isEqualTo(3)
        assertThat(pdfModel.countPersonsOverall).isEqualTo(6)
    }

    @Test
    fun `assign goodwill ticket saves a ticket without a household and without a ticket number`() {
        val activeDistribution = testDistributionEntity.apply {
            endedAt = null
            households = emptyList()
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { distributionHouseholdRepository.save(any()) } answers { firstArg<DistributionHouseholdEntity>().apply { id = 77 } }
        every { distributionRepository.markCheckinStarted(activeDistribution.id!!, any()) } returns 1

        val id = service.assignGoodwillTicket(personCount = 2, infantCount = 1, recipient = GoodwillRecipient(" Max ", "Muster ", LocalDate.of(1990, 5, 1)))

        assertThat(id).isEqualTo(77)
        verify {
            distributionHouseholdRepository.save(
                withArg {
                    assertThat(it.household).isNull()
                    assertThat(it.goodwill).isTrue()
                    assertThat(it.goodwillPersonCount).isEqualTo(2)
                    assertThat(it.goodwillInfantCount).isEqualTo(1)
                    assertThat(it.goodwillFirstname).isEqualTo("Max")
                    assertThat(it.goodwillLastname).isEqualTo("Muster")
                    assertThat(it.goodwillBirthDate).isEqualTo(LocalDate.of(1990, 5, 1))
                    assertThat(it.ticketNumber).isNull()
                    assertThat(it.distribution).isEqualTo(activeDistribution)
                },
            )
        }
        verify(exactly = 1) { advisoryLockService.acquireLock(AdvisoryLockKey.CLOSE_DISTRIBUTION) }
        verify { advisoryLockService.withLock<Any>(AdvisoryLockKey.ASSIGN_HOUSEHOLD_TO_DISTRIBUTION, any()) }
        verify { eventPublisher.publishEvent(CheckinStartedEvent(activeDistribution.id!!)) }
    }

    @Test
    fun `assign goodwill ticket refuses more infants than persons`() {
        val exception = assertThrows<BusinessRuleException> {
            service.assignGoodwillTicket(personCount = 1, infantCount = 2, recipient = testRecipient)
        }

        assertThat(exception.body.detail).isEqualTo("Es können nicht mehr Kinder unter 3 Jahren als Personen angegeben werden!")
    }

    @Test
    fun `assign goodwill ticket refuses a blank name`() {
        val exception = assertThrows<BusinessRuleException> {
            service.assignGoodwillTicket(personCount = 1, infantCount = 0, recipient = GoodwillRecipient("  ", "Muster", LocalDate.of(1990, 5, 1)))
        }

        assertThat(exception.body.detail).isEqualTo("Vor- und Nachname sind für ein Kulanzpaket erforderlich!")
        verify(exactly = 0) { distributionHouseholdRepository.save(any()) }
    }

    @Test
    fun `goodwill recipient history lists the earlier packages found by trimmed name`() {
        every {
            distributionHouseholdRepository.findGoodwillPackagesOfRecipient("Max", "Muster", LocalDate.of(1990, 5, 1))
        } returns listOf(
            matchRow(exactName = true, sameBirthDate = true),
            matchRow(exactName = false, sameBirthDate = true),
            matchRow(exactName = true, sameBirthDate = false),
        )
        every {
            householdRepository.findPersonsMatchingGoodwillRecipient("Max", "Muster", LocalDate.of(1990, 5, 1))
        } returns listOf(
            customerRow(householdId = 4711L, exactName = false, sameBirthDate = true),
            customerRow(householdId = 4712L, exactName = true, sameBirthDate = false),
        )

        val result = service.getGoodwillRecipientHistory(GoodwillRecipient(" Max", "Muster ", LocalDate.of(1990, 5, 1)))

        assertThat(result.items.first()).isEqualTo(
            GoodwillPackageItem(
                distributionDate = LocalDate.of(2026, 11, 3),
                firstname = "Max",
                lastname = "Muster",
                birthDate = LocalDate.of(1990, 5, 1),
                personCount = 2,
                match = GoodwillPackageMatch.SAME,
            ),
        )
        assertThat(result.items.map { it.match }).containsExactly(
            GoodwillPackageMatch.SAME,
            GoodwillPackageMatch.SIMILAR_NAME,
            GoodwillPackageMatch.OTHER_BIRTH_DATE,
        )
        assertThat(result.items.map { it.birthDate }).containsExactly(LocalDate.of(1990, 5, 1), LocalDate.of(1990, 5, 1), null)
        assertThat(result.customers).containsExactly(
            GoodwillCustomerMatchItem(
                customerId = 4711,
                firstname = "Max",
                lastname = "Muster",
                birthDate = LocalDate.of(1990, 5, 1),
                mainPerson = false,
                validUntil = LocalDate.of(2027, 1, 31),
                locked = true,
                match = GoodwillPackageMatch.SIMILAR_NAME,
            ),
            // found by the name alone - its birth date was not known to the caller, so it isn't shown
            GoodwillCustomerMatchItem(
                customerId = 4712,
                firstname = "Max",
                lastname = "Muster",
                birthDate = null,
                mainPerson = false,
                validUntil = LocalDate.of(2027, 1, 31),
                locked = true,
                match = GoodwillPackageMatch.OTHER_BIRTH_DATE,
            ),
        )
        verify {
            auditLogWriter.record(
                AuditLogWriter.PendingEntry(
                    entityType = AuditScope.GOODWILL_RECIPIENT_HISTORY_ENTITY_TYPE,
                    entityId = null,
                    businessKey = "3 Treffer, Kunden: 4711, 4712",
                    operation = AuditOperation.READ,
                    changedFields = emptyMap(),
                ),
            )
        }
    }

    @Test
    fun `search goodwill packages pages the list and audits the read without the search term`() {
        val row = object : GoodwillPackageListRow {
            override val distributionStartedAt = LocalDateTime.of(2026, 11, 3, 8, 0)
            override val firstname: String? = null
            override val lastname: String? = null
            override val birthDate: LocalDate? = null
            override val personCount = 3
            override val infantCount = 1
        }
        every { distributionHouseholdRepository.findGoodwillPackages("Muster", PageRequest.of(1, 25)) } returns
            PageImpl(listOf(row), PageRequest.of(1, 25), 26)

        val result = service.searchGoodwillPackages(" Muster ", page = 2, pageSize = 25)

        assertThat(result.items).containsExactly(
            GoodwillPackageListItem(
                distributionDate = LocalDate.of(2026, 11, 3),
                firstname = null,
                lastname = null,
                birthDate = null,
                personCount = 3,
                infantCount = 1,
            ),
        )
        assertThat(result.totalCount).isEqualTo(26)
        assertThat(result.currentPage).isEqualTo(2)
        assertThat(result.totalPages).isEqualTo(2)
        assertThat(result.pageSize).isEqualTo(25)
        verify {
            auditLogWriter.record(
                AuditLogWriter.PendingEntry(
                    entityType = AuditScope.GOODWILL_PACKAGE_LIST_ENTITY_TYPE,
                    entityId = null,
                    businessKey = "Suche, 26 Treffer",
                    operation = AuditOperation.READ,
                    changedFields = emptyMap(),
                ),
            )
        }
    }

    @Test
    fun `search goodwill packages without a term lists them all`() {
        every { distributionHouseholdRepository.findGoodwillPackages(null, any()) } returns PageImpl(emptyList())

        service.searchGoodwillPackages("  ", page = null, pageSize = null)

        verify { distributionHouseholdRepository.findGoodwillPackages(null, PageRequest.of(0, 10)) }
    }

    @Test
    fun `delete goodwill ticket removes an uncalled goodwill package`() {
        val activeDistribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
        }
        val ticket = goodwillTicket(activeDistribution)
        activeDistribution.households = listOf(ticket)
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        service.deleteGoodwillTicket(ticket.id!!)

        verify { distributionHouseholdRepository.deleteUnprocessed(ticket.id!!) }
    }

    @Test
    fun `delete goodwill ticket refuses a household's ticket`() {
        val activeDistribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(testDistributionHouseholdEntity1)
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        assertThrows<BusinessRuleException> { service.deleteGoodwillTicket(testDistributionHouseholdEntity1.id!!) }

        verify(exactly = 0) { distributionHouseholdRepository.deleteUnprocessed(any()) }
    }

    @Test
    fun `delete goodwill ticket of an unknown id does nothing`() {
        val activeDistribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = emptyList()
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        service.deleteGoodwillTicket(5)

        verify(exactly = 0) { distributionHouseholdRepository.deleteUnprocessed(any()) }
    }

    @Test
    fun `get current ticket-screen ticket marks a goodwill package`() {
        val activeDistribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
        }
        activeDistribution.households = listOf(goodwillTicket(activeDistribution, personCount = 4))
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        val result = service.getCurrentTicketScreenTicket()

        assertThat(result.ticketNumber).isNull()
        assertThat(result.goodwill).isTrue()
        assertThat(result.goodwillPersonCount).isEqualTo(4)
        assertThat(result.householdId).isNull()
        assertThat(result.householdName).isNull()
        assertThat(result.pendingCostContribution).isNull()
    }

    @Test
    fun `goodwill packages are called after every numbered ticket, in the order they were handed out`() {
        every { distributionHouseholdRepository.save(any()) } answers { firstArg() }
        val activeDistribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
        }
        val laterGoodwill = goodwillTicket(activeDistribution, id = 2, personCount = 2)
        val earlierGoodwill = goodwillTicket(activeDistribution, id = 1, personCount = 3)
        val householdTicket = DistributionHouseholdEntity(
            distribution = activeDistribution,
            household = testHouseholdEntity1,
            ticketNumber = 40,
        ).apply { id = 3 }
        activeDistribution.households = listOf(laterGoodwill, earlierGoodwill, householdTicket)
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution
        every { distributionRepository.markFoodHandoutStarted(any(), any()) } returns 0
        every { distributionRepository.markTicketsCompleted(any(), any()) } returns 0

        assertThat(service.getCurrentTicketScreenTicket().ticketNumber).isEqualTo(40)

        val first = service.closeCurrentTicketAndGetNext(costContributionPaid = true)
        assertThat(first.goodwill).isTrue()
        assertThat(first.ticketNumber).isNull()
        assertThat(first.goodwillPersonCount).isEqualTo(3)

        val second = service.closeCurrentTicketAndGetNext(costContributionPaid = true)
        assertThat(second.goodwillPersonCount).isEqualTo(2)

        // "Ticket zurück" walks the same order backwards
        laterGoodwill.processed = true
        val reopened = service.reopenAndGetPreviousTicket()
        assertThat(reopened.goodwillPersonCount).isEqualTo(2)
        assertThat(laterGoodwill.processed).isFalse()
    }

    private val testRecipient = GoodwillRecipient(firstname = "Max", lastname = "Muster", birthDate = LocalDate.of(1990, 5, 1))

    private fun customerRow(householdId: Long, exactName: Boolean, sameBirthDate: Boolean) = object : GoodwillCustomerMatchRow {
        override val householdId = householdId
        override val firstname = "Max"
        override val lastname = "Muster"
        override val birthDate = LocalDate.of(1990, 5, 1)
        override val mainPerson = false
        override val validUntil = LocalDate.of(2027, 1, 31)
        override val locked = true
        override val exactName = exactName
        override val sameBirthDate = sameBirthDate
    }

    private fun matchRow(exactName: Boolean, sameBirthDate: Boolean) = object : GoodwillPackageMatchRow {
        override val distributionStartedAt = LocalDateTime.of(2026, 11, 3, 8, 0)
        override val firstname = "Max"
        override val lastname = "Muster"
        override val birthDate = LocalDate.of(1990, 5, 1)
        override val personCount = 2
        override val exactName = exactName
        override val sameBirthDate = sameBirthDate
    }

    private fun goodwillTicket(
        distribution: DistributionEntity,
        id: Long = 1005L,
        personCount: Int = 1,
        infantCount: Int = 0,
    ) = DistributionHouseholdEntity(
        distribution = distribution,
        household = null,
        ticketNumber = null,
        goodwill = true,
        goodwillPersonCount = personCount,
        goodwillInfantCount = infantCount,
    ).apply { this.id = id }

    @Test
    fun `get current ticketNumber without registered customers`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        val ticket = service.getCurrentTicketNumber()

        assertThat(ticket).isNull()
    }

    @Test
    fun `get current ticketNumber with open tickets left`() {
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
                testDistributionHouseholdEntity2,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val distributionHouseholdEntity = service.getCurrentTicketNumber()

        assertThat(distributionHouseholdEntity?.ticketNumber).isEqualTo(51)
    }

    @Test
    fun `get current ticket-screen ticket maps householdId, householdName, pending cost contribution and queue counts`() {
        val ticketScreenHousehold = HouseholdEntity(householdId = 500, validUntil = LocalDate.now()).apply {
            id = 1
            pendingCostContribution = BigDecimal("42.00")
        }
        val mainPersonEntity = PersonEntity(household = ticketScreenHousehold, country = testCountry1, isMainPerson = true).apply {
            id = 501
            firstname = "Erika"
            lastname = "Musterfrau"
        }
        ticketScreenHousehold.mainPerson = mainPersonEntity

        val testDistributionHouseholdEntity = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = ticketScreenHousehold,
            ticketNumber = 5,
            processed = false,
        ).apply {
            id = 1
            createdAt = LocalDateTime.now()
        }
        val otherProcessedDistributionHouseholdEntity = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity2,
            ticketNumber = 4,
            processed = true,
        ).apply {
            id = 2
            createdAt = LocalDateTime.now()
        }

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(testDistributionHouseholdEntity, otherProcessedDistributionHouseholdEntity)
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val ticket = service.getCurrentTicketScreenTicket()

        assertThat(ticket.ticketNumber).isEqualTo(5)
        assertThat(ticket.householdId).isEqualTo(500)
        assertThat(ticket.householdName).isEqualTo("Erika Musterfrau")
        assertThat(ticket.pendingCostContribution).isEqualTo(BigDecimal("42.00"))
        assertThat(ticket.processedTicketsCount).isEqualTo(1)
        assertThat(ticket.totalTicketsCount).isEqualTo(2)
    }

    @Test
    fun `get current ticket-screen ticket without active distribution`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val ticket = service.getCurrentTicketScreenTicket()

        assertThat(ticket).isEqualTo(TicketScreenTicketResponse(ticketNumber = null, householdId = null, pendingCostContribution = null))
    }

    @Test
    fun `get current ticketNumber value with open tickets left`() {
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
                testDistributionHouseholdEntity2,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val ticketNumber = service.getCurrentTicketNumberValue()

        assertThat(ticketNumber).isEqualTo(51)
    }

    @Test
    fun `get current ticketNumber for customer`() {
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
                testDistributionHouseholdEntity2,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val distributionHouseholdEntity = service.getCurrentTicketNumber(
            testDistributionHouseholdEntity2.household!!.householdId,
        )

        assertThat(distributionHouseholdEntity?.ticketNumber).isEqualTo(51)
    }

    @Test
    fun `get current ticketNumber with all tickets resolved`() {
        val testDistributionHouseholdEntity1 = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity1,
            ticketNumber = 1,
            processed = true,
        ).apply {
            id = 1
            createdAt = LocalDateTime.now()
        }

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val ticket = service.getCurrentTicketNumber()

        assertThat(ticket).isNull()
    }

    @Test
    fun `reopen ticket and previous one without registered customers`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        val ticket = service.reopenAndGetPreviousTicket()

        assertThat(ticket.ticketNumber).isNull()
    }

    @Test
    fun `reopen ticket and previous with open tickets before`() {
        every { distributionHouseholdRepository.save(any()) } returns mockk<DistributionHouseholdEntity>()

        val testDistributionHouseholdEntity1 = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity1,
            ticketNumber = 1,
            processed = true,
            costContributionPaid = true,
        ).apply {
            id = 1
            createdAt = LocalDateTime.now()
        }

        val testDistributionHouseholdEntity2 = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity2,
            ticketNumber = 2,
            processed = false,
        ).apply {
            id = 2
            createdAt = LocalDateTime.now()
        }

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
                testDistributionHouseholdEntity2,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val ticket = service.reopenAndGetPreviousTicket()

        assertThat(ticket?.ticketNumber).isEqualTo(1)
        verify {
            distributionHouseholdRepository.save(
                withArg {
                    assertThat(it.costContributionPaid).isTrue()
                    assertThat(it.processed).isFalse()
                },
            )
        }
    }

    @Test
    fun `reopen ticket and previous without open tickets before`() {
        every { distributionHouseholdRepository.save(any()) } returns mockk<DistributionHouseholdEntity>()

        val testDistributionHouseholdEntity1 = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity1,
            ticketNumber = 1,
            processed = false,
        ).apply {
            id = 1
            createdAt = LocalDateTime.now()
        }

        val testDistributionHouseholdEntity2 = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity2,
            ticketNumber = 2,
            processed = false,
        ).apply {
            id = 2
            createdAt = LocalDateTime.now()
        }

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
                testDistributionHouseholdEntity2,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val ticket = service.reopenAndGetPreviousTicket()

        assertThat(ticket?.ticketNumber).isEqualTo(1)
        verify(exactly = 0) {
            distributionHouseholdRepository.save(any())
        }
    }

    @Test
    fun `last ended distribution time reads the most recently ended distribution`() {
        val endedAt = LocalDateTime.now().minusDays(1)
        val endedDistribution = DistributionEntity(startedAt = endedAt.minusHours(6), startedByUser = testUserEntity).apply {
            id = 122
            this.endedAt = endedAt
        }
        every { distributionRepository.findFirstByEndedAtIsNotNullOrderByStartedAtDesc() } returns endedDistribution

        assertThat(service.getLastEndedDistributionTime()).isEqualTo(endedAt)
    }

    @Test
    fun `close current ticket and next without registered customers`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        val ticket = service.closeCurrentTicketAndGetNext(
            costContributionPaid = false,
        )

        assertThat(ticket.ticketNumber).isNull()
    }

    @Test
    fun `close current ticket and next with open tickets left`() {
        every { distributionHouseholdRepository.save(any()) } returns mockk<DistributionHouseholdEntity>()

        val testDistributionHouseholdEntity1 = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity1,
            ticketNumber = 1,
            processed = false,
            costContributionPaid = false,
        ).apply {
            id = 1
            createdAt = LocalDateTime.now()
        }

        val testDistributionHouseholdEntity2 = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity2,
            ticketNumber = 2,
            processed = false,
            costContributionPaid = false,
        ).apply {
            id = 2
            createdAt = LocalDateTime.now()
        }

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
                testDistributionHouseholdEntity2,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val ticket = service.closeCurrentTicketAndGetNext(
            costContributionPaid = true,
        )

        assertThat(ticket?.ticketNumber).isEqualTo(2)
        verify {
            distributionHouseholdRepository.save(
                withArg {
                    assertThat(it.costContributionPaid).isTrue()
                    assertThat(it.processed).isTrue()
                },
            )
        }
    }

    @Test
    fun `close current ticket without a new decision keeps the recorded costContributionPaid`() {
        every { distributionHouseholdRepository.save(any()) } returns mockk<DistributionHouseholdEntity>()

        // A ticket reopened via reopenAndGetPreviousTicket keeps the paid/unpaid decision it was
        // originally processed with - re-closing it with costContributionPaid = null (the forward
        // arrow on the control screen) must not overwrite that decision.
        val reopenedDistributionHouseholdEntity = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity1,
            ticketNumber = 1,
            processed = false,
            costContributionPaid = false,
        ).apply {
            id = 1
            createdAt = LocalDateTime.now()
        }

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                reopenedDistributionHouseholdEntity,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        service.closeCurrentTicketAndGetNext(costContributionPaid = null)

        verify {
            distributionHouseholdRepository.save(
                withArg {
                    assertThat(it.costContributionPaid).isFalse()
                    assertThat(it.processed).isTrue()
                },
            )
        }
    }

    @Test
    fun `close current ticket never records a goodwill package as unpaid`() {
        every { distributionHouseholdRepository.save(any()) } returns mockk<DistributionHouseholdEntity>()
        val activeDistribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
        }
        activeDistribution.households = listOf(goodwillTicket(activeDistribution))
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        service.closeCurrentTicketAndGetNext(costContributionPaid = false, costContributionPaidAmount = BigDecimal("2.00"))

        verify {
            distributionHouseholdRepository.save(
                withArg {
                    assertThat(it.costContributionPaid).isTrue()
                    assertThat(it.costContributionPaidAmount).isNull()
                    assertThat(it.processed).isTrue()
                },
            )
        }
    }

    @Test
    fun `close current ticket and next with all tickets resolved`() {
        val testDistributionHouseholdEntity1 = DistributionHouseholdEntity(
            distribution = testDistributionEntity,
            household = testHouseholdEntity1,
            ticketNumber = 1,
            processed = true,
        ).apply {
            id = 1
            createdAt = LocalDateTime.now()
        }

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val ticket = service.closeCurrentTicketAndGetNext(false)

        assertThat(ticket.ticketNumber).isNull()
    }

    /**
     * Reading the current ticket happens on every ticket-screen poll and on every customer detail
     * view, so it made up half of a distribution day's whole log file while telling nobody anything
     * - see https://github.com/wrk-tafel/admin/issues/3106.
     */
    @Test
    fun `reading the current ticket logs nothing`() {
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(testDistributionHouseholdEntity1, testDistributionHouseholdEntity2)
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        val logEvents = captureServiceLogs {
            service.getCurrentTicketNumber()
            service.getCurrentTicketNumberValue()
            service.getCurrentTicketScreenTicket()
        }

        assertThat(logEvents).isEmpty()
    }

    @Test
    fun `closing a ticket logs it with household and distribution context`() {
        val distribution = distributionWithUnprocessedTickets(count = 2)

        val logEvents = captureServiceLogs { service.closeCurrentTicketAndGetNext(costContributionPaid = false) }

        assertThat(logEvents).hasSize(1)
        assertThat(logEvents.first().level).isEqualTo(Level.INFO)
        assertThat(logEvents.first().formattedMessage).isEqualTo(
            "Processed ticket 1 (household: ${testHouseholdEntity1.householdId}, " +
                "distribution: ID ${distribution.id}), next one: 2",
        )
    }

    @Test
    fun `reopening a ticket logs it with household and distribution context`() {
        val distribution = distributionWithUnprocessedTickets()
        distribution.households.first().processed = true

        val logEvents = captureServiceLogs { service.reopenAndGetPreviousTicket() }

        assertThat(logEvents).hasSize(1)
        assertThat(logEvents.first().level).isEqualTo(Level.INFO)
        assertThat(logEvents.first().formattedMessage).isEqualTo(
            "Reopened ticket 1 (household: ${testHouseholdEntity1.householdId}, distribution: ID ${distribution.id})",
        )
    }

    @Test
    fun `deleting a ticket logs it with household and distribution context`() {
        val distribution = distributionWithUnprocessedTickets()

        val logEvents = captureServiceLogs { service.deleteCurrentTicket(testHouseholdEntity1.householdId) }

        assertThat(logEvents).hasSize(1)
        assertThat(logEvents.first().level).isEqualTo(Level.INFO)
        assertThat(logEvents.first().formattedMessage).isEqualTo(
            "Deleted ticket 1 (household: ${testHouseholdEntity1.householdId}, distribution: ID ${distribution.id})",
        )
    }

    @Test
    fun `deleting a ticket that does not exist logs nothing`() {
        distributionWithUnprocessedTickets()

        val logEvents = captureServiceLogs { service.deleteCurrentTicket(999) }

        assertThat(logEvents).isEmpty()
    }

    private fun captureServiceLogs(block: () -> Unit): List<ILoggingEvent> {
        val logger = LoggerFactory.getLogger(DistributionService::class.java) as Logger
        val logAppender = ListAppender<ILoggingEvent>().apply { start() }
        logger.addAppender(logAppender)

        try {
            block()
            return logAppender.list.toList()
        } finally {
            logger.detachAppender(logAppender)
        }
    }

    /**
     * A processed ticket is the trigger, not a displayed one: the ticket-screen control page issues
     * `show-current` as it loads, so a displayed ticket would announce the hand-out as started the
     * moment somebody merely opened that page.
     */
    @Test
    fun `closing a ticket publishes FoodHandoutStartedEvent when it is the first processed one`() {
        val distribution = distributionWithUnprocessedTickets()
        every { distributionRepository.markFoodHandoutStarted(distribution.id!!, any()) } returns 1

        service.closeCurrentTicketAndGetNext(costContributionPaid = false)

        verify { eventPublisher.publishEvent(FoodHandoutStartedEvent(distribution.id!!)) }
    }

    @Test
    fun `closing a ticket publishes no FoodHandoutStartedEvent once the phase was stamped`() {
        distributionWithUnprocessedTickets()
        every { distributionRepository.markFoodHandoutStarted(any(), any()) } returns 0

        service.closeCurrentTicketAndGetNext(costContributionPaid = false)

        verify(exactly = 0) { eventPublisher.publishEvent(any<FoodHandoutStartedEvent>()) }
    }

    @Test
    fun `closing the last open ticket publishes AllTicketsProcessedEvent with the number served`() {
        val distribution = distributionWithUnprocessedTickets(count = 1)
        every { distributionRepository.markTicketsCompleted(distribution.id!!, any()) } returns 1

        service.closeCurrentTicketAndGetNext(costContributionPaid = false)

        verify { eventPublisher.publishEvent(AllTicketsProcessedEvent(distributionId = distribution.id!!, ticketCount = 1)) }
    }

    @Test
    fun `closing a ticket with others still open publishes no AllTicketsProcessedEvent`() {
        distributionWithUnprocessedTickets(count = 2)
        every { distributionRepository.markTicketsCompleted(any(), any()) } returns 1

        service.closeCurrentTicketAndGetNext(costContributionPaid = false)

        verify(exactly = 0) { eventPublisher.publishEvent(any<AllTicketsProcessedEvent>()) }
    }

    /**
     * Reopening the last ticket and closing it again must not announce the end a second time - the
     * stamp has already been taken, so the conditional UPDATE matches nothing.
     */
    @Test
    fun `closing the last ticket again publishes no second AllTicketsProcessedEvent`() {
        distributionWithUnprocessedTickets(count = 1)
        every { distributionRepository.markTicketsCompleted(any(), any()) } returns 0

        service.closeCurrentTicketAndGetNext(costContributionPaid = false)

        verify(exactly = 0) { eventPublisher.publishEvent(any<AllTicketsProcessedEvent>()) }
    }

    @Test
    fun `skipping closes the current ticket without a cost contribution and returns the next one`() {
        val distribution = distributionWithTickets(count = 2)
        distribution.households.first().costContributionPaid = false

        val ticket = service.skipCurrentTicketAndGetNext()

        assertThat(ticket.ticketNumber).isEqualTo(2)
        assertThat(ticket.processedTicketsCount).isEqualTo(1)
        val skipped = distribution.households.first()
        assertThat(skipped.processed).isTrue()
        assertThat(skipped.skipped).isTrue()
        assertThat(skipped.costContributionPaid).isTrue()
    }

    @Test
    fun `skipping the last open ticket publishes AllTicketsProcessedEvent like processing it`() {
        val distribution = distributionWithTickets(count = 1)
        every { distributionRepository.markTicketsCompleted(distribution.id!!, any()) } returns 1

        service.skipCurrentTicketAndGetNext()

        verify { eventPublisher.publishEvent(AllTicketsProcessedEvent(distributionId = distribution.id!!, ticketCount = 1)) }
    }

    @Test
    fun `skipping without an open ticket changes nothing`() {
        val activeDistribution = testDistributionEntity.apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns activeDistribution

        val ticket = service.skipCurrentTicketAndGetNext()

        assertThat(ticket.ticketNumber).isNull()
        verify(exactly = 0) { distributionHouseholdRepository.save(any()) }
    }

    @Test
    fun `skipping when the distribution was already closed reports a conflict`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        assertThrows<ConflictException> { service.skipCurrentTicketAndGetNext() }
    }

    @Test
    fun `a skipped ticket reopened and re-closed by the forward arrow stays skipped`() {
        val distribution = distributionWithTickets(count = 2)

        service.skipCurrentTicketAndGetNext()
        service.reopenAndGetPreviousTicket()
        assertThat(distribution.households.first().processed).isFalse()
        service.closeCurrentTicketAndGetNext(costContributionPaid = null)

        assertThat(distribution.households.first().skipped).isTrue()
    }

    @Test
    fun `a skipped ticket reopened and then served is no longer skipped`() {
        val distribution = distributionWithTickets(count = 2)

        service.skipCurrentTicketAndGetNext()
        service.reopenAndGetPreviousTicket()
        service.closeCurrentTicketAndGetNext(costContributionPaid = false)

        val served = distribution.households.first()
        assertThat(served.skipped).isFalse()
        assertThat(served.costContributionPaid).isFalse()
    }

    @Test
    fun `close current ticket with a partial payment records the paid amount as unpaid`() {
        val distribution = distributionWithTickets(count = 2)

        val ticket = service.closeCurrentTicketAndGetNext(costContributionPaid = false, costContributionPaidAmount = BigDecimal("3"))

        assertThat(ticket.ticketNumber).isEqualTo(2)
        val closed = distribution.households.first()
        assertThat(closed.processed).isTrue()
        assertThat(closed.costContributionPaid).isFalse()
        assertThat(closed.costContributionPaidAmount).isEqualByComparingTo("3")
    }

    @Test
    fun `a partial payment reopened and re-decided as fully paid drops the partial amount`() {
        val distribution = distributionWithTickets(count = 2)

        service.closeCurrentTicketAndGetNext(costContributionPaid = false, costContributionPaidAmount = BigDecimal("3"))
        service.reopenAndGetPreviousTicket()
        service.closeCurrentTicketAndGetNext(costContributionPaid = true)

        val closed = distribution.households.first()
        assertThat(closed.costContributionPaid).isTrue()
        assertThat(closed.costContributionPaidAmount).isNull()
    }

    @Test
    fun `a partial payment reopened and re-closed by the forward arrow keeps the partial amount`() {
        val distribution = distributionWithTickets(count = 2)

        service.closeCurrentTicketAndGetNext(costContributionPaid = false, costContributionPaidAmount = BigDecimal("3"))
        service.reopenAndGetPreviousTicket()
        service.closeCurrentTicketAndGetNext(costContributionPaid = null)

        assertThat(distribution.households.first().costContributionPaidAmount).isEqualByComparingTo("3")
    }

    @Test
    fun `skipping a reopened partially paid ticket drops the partial amount`() {
        val distribution = distributionWithTickets(count = 2)

        service.closeCurrentTicketAndGetNext(costContributionPaid = false, costContributionPaidAmount = BigDecimal("3"))
        service.reopenAndGetPreviousTicket()
        service.skipCurrentTicketAndGetNext()

        assertThat(distribution.households.first().costContributionPaidAmount).isNull()
    }

    @Test
    fun `a partial amount without costContributionPaid false is rejected`() {
        distributionWithTickets(count = 2)

        assertThrows<BusinessRuleException> {
            service.closeCurrentTicketAndGetNext(costContributionPaid = true, costContributionPaidAmount = BigDecimal("3"))
        }
        assertThrows<BusinessRuleException> {
            service.closeCurrentTicketAndGetNext(costContributionPaid = null, costContributionPaidAmount = BigDecimal("3"))
        }
    }

    @Test
    fun `household for a ticket number of the current distribution`() {
        distributionWithTickets(count = 2)

        assertThat(service.getHouseholdIdForTicketNumber(2)).isEqualTo(testHouseholdEntity2.householdId)
    }

    @Test
    fun `household for a ticket number nobody holds is not found`() {
        distributionWithTickets(count = 2)

        val exception = assertThrows<NotFoundException> { service.getHouseholdIdForTicketNumber(3) }
        assertThat(exception.body.detail).isEqualTo("Ticket 3 wurde in der laufenden Ausgabe nicht vergeben!")
    }

    /** Open tickets 1..[count] (at most 2), each held by a household of its own. */
    private fun distributionWithTickets(count: Int): DistributionEntity {
        every { distributionHouseholdRepository.save(any()) } answers { firstArg() }

        val distribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
        }
        distribution.households = listOf(testHouseholdEntity1, testHouseholdEntity2).take(count).mapIndexed { index, household ->
            DistributionHouseholdEntity(
                distribution = distribution,
                household = household,
                ticketNumber = index + 1,
            ).apply {
                id = index + 1L
                createdAt = LocalDateTime.now()
            }
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns distribution
        return distribution
    }

    private fun distributionWithUnprocessedTickets(count: Int = 1): DistributionEntity {
        every { distributionHouseholdRepository.save(any()) } returns mockk<DistributionHouseholdEntity>()

        val distribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
        }
        distribution.households = (1..count).map { number ->
            DistributionHouseholdEntity(
                distribution = distribution,
                household = testHouseholdEntity1,
                ticketNumber = number,
                processed = false,
                costContributionPaid = false,
            ).apply {
                id = number.toLong()
                createdAt = LocalDateTime.now()
            }
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns distribution
        return distribution
    }

    @Test
    fun `delete current ticket of customer`() {
        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 123
            endedAt = null
            households = listOf(
                testDistributionHouseholdEntity1,
                testDistributionHouseholdEntity2,
            )
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity

        service.deleteCurrentTicket(testDistributionHouseholdEntity2.household!!.householdId)

        verify(exactly = 1) { distributionHouseholdRepository.deleteUnprocessed(testDistributionHouseholdEntity2.id!!) }
    }

    /**
     * The request that loses a race against another delete of the same ticket (a double click on
     * the check-in screen, issue #3873) finds the row already gone - which is the state it asked for.
     */
    @Test
    fun `deleting a ticket another request has just deleted logs nothing and publishes no event`() {
        distributionWithUnprocessedTickets(count = 1)
        every { distributionHouseholdRepository.deleteUnprocessed(any()) } returns 0

        val logEvents = captureServiceLogs { service.deleteCurrentTicket(testHouseholdEntity1.householdId) }

        assertThat(logEvents).isEmpty()
        verify(exactly = 0) { distributionRepository.markTicketsCompleted(any(), any()) }
        verify(exactly = 0) { eventPublisher.publishEvent(any<AllTicketsProcessedEvent>()) }
    }

    /**
     * Deleting (rather than processing) the last unprocessed ticket reaches the same "everyone
     * served" state as closing it, but via a different code path - see issue #3637.
     */
    @Test
    fun `deleting the last unprocessed ticket publishes AllTicketsProcessedEvent`() {
        val distribution = distributionWithUnprocessedTickets(count = 1)
        every { distributionRepository.markTicketsCompleted(distribution.id!!, any()) } returns 1

        service.deleteCurrentTicket(testHouseholdEntity1.householdId)

        verify { eventPublisher.publishEvent(AllTicketsProcessedEvent(distributionId = distribution.id!!, ticketCount = 0)) }
    }

    @Test
    fun `deleting a ticket with others still unprocessed publishes no AllTicketsProcessedEvent`() {
        distributionWithUnprocessedTickets(count = 2)

        service.deleteCurrentTicket(testHouseholdEntity1.householdId)

        verify(exactly = 0) { eventPublisher.publishEvent(any<AllTicketsProcessedEvent>()) }
    }

    @Test
    fun `deleting the last unprocessed ticket a second time publishes no second AllTicketsProcessedEvent`() {
        distributionWithUnprocessedTickets(count = 1)
        every { distributionRepository.markTicketsCompleted(any(), any()) } returns 0

        service.deleteCurrentTicket(testHouseholdEntity1.householdId)

        verify(exactly = 0) { eventPublisher.publishEvent(any<AllTicketsProcessedEvent>()) }
    }

    /**
     * Regression guard (issue #3602): a bare `getCurrentDistribution()!!` used to turn a distribution
     * closing between the interceptor's check and this read into an unguarded NPE (500) instead of
     * the graceful conflict every other "already closed" path returns.
     */
    @Test
    fun `delete current ticket when the distribution was already closed reports a conflict instead of throwing an NPE`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val exception = assertThrows<ConflictException> { service.deleteCurrentTicket(1L) }

        assertThat(exception.body.detail).isEqualTo("Ausgabe bereits geschlossen!")
    }

    @Test
    fun `update statistic data of distribution`() {
        val updatedEmployeeCount = 100
        val selectedShelters = listOf(testShelter1, testShelter2)
        val selectedShelterIds = selectedShelters.mapNotNull { it.id }

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            endedAt = null
        }
        testDistributionEntity.statistic = DistributionStatisticEntity(distribution = testDistributionEntity).apply {
            employeeCount = 1
        }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { distributionRepository.save(any()) } returns mockk()
        every { shelterRepository.findAllById(selectedShelterIds) } returns listOf(testShelter1, testShelter2)

        service.updateDistributionStatisticData(updatedEmployeeCount, selectedShelterIds)

        val updatedDistributionEntitySlot = slot<DistributionEntity>()
        verify(exactly = 1) { distributionRepository.save(capture(updatedDistributionEntitySlot)) }

        val updatedDistributionEntity = updatedDistributionEntitySlot.captured
        assertThat(updatedDistributionEntity.statistic!!.employeeCount).isEqualTo(updatedEmployeeCount)

        val firstShelter = updatedDistributionEntity.statistic!!.shelters.first()
        assertThat(firstShelter).isNotNull
        assertThat(firstShelter.id).isNull()
        assertThat(firstShelter.createdAt).isNotNull()
        assertThat(firstShelter.updatedAt).isNotNull()
        assertThat(firstShelter.name).isEqualTo(testShelter1.name)
        assertThat(firstShelter.addressStreet).isEqualTo(testShelter1.addressStreet)
        assertThat(firstShelter.addressHouseNumber).isEqualTo(testShelter1.addressHouseNumber)
        assertThat(firstShelter.addressStairway).isEqualTo(testShelter1.addressStairway)
        assertThat(firstShelter.addressPostalCode).isEqualTo(testShelter1.addressPostalCode)
        assertThat(firstShelter.addressDoor).isEqualTo(testShelter1.addressDoor)
        assertThat(firstShelter.addressCity).isEqualTo(testShelter1.addressCity)
        assertThat(firstShelter.personsCount).isEqualTo(testShelter1.personsCount)
        assertThat(firstShelter.sortOrder).isEqualTo(testShelter1.sortOrder)

        val secondShelter = updatedDistributionEntity.statistic!!.shelters[1]
        assertThat(secondShelter).isNotNull
        assertThat(secondShelter.sortOrder).isEqualTo(testShelter2.sortOrder)
    }

    @Test
    fun `update statistic data when the distribution was already closed reports a conflict instead of throwing an NPE`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val exception = assertThrows<ConflictException> { service.updateDistributionStatisticData(1, emptyList()) }

        assertThat(exception.body.detail).isEqualTo("Ausgabe bereits geschlossen!")
    }

    @Test
    fun `update notes data of distribution`() {
        val notes = "  test notes, easy peasy  "

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { distributionRepository.save(any()) } returns mockk()

        service.updateDistributionNoteData(notes)

        val updatedDistributionEntitySlot = slot<DistributionEntity>()
        verify(exactly = 1) { distributionRepository.save(capture(updatedDistributionEntitySlot)) }

        val updatedDistributionEntity = updatedDistributionEntitySlot.captured
        assertThat(updatedDistributionEntity.notes).isEqualTo(notes.trim())
    }

    @Test
    fun `update notes data when the distribution was already closed reports a conflict instead of throwing an NPE`() {
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns null

        val exception = assertThrows<ConflictException> { service.updateDistributionNoteData("notes") }

        assertThat(exception.body.detail).isEqualTo("Ausgabe bereits geschlossen!")
    }

    @Test
    fun `update sanitized notes data of distribution`() {
        val notes = "   "

        val testDistributionEntity = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply { endedAt = null }
        every { distributionRepository.findFirstByEndedAtIsNullOrderByStartedAtDesc() } returns testDistributionEntity
        every { distributionRepository.save(any()) } returns mockk()

        service.updateDistributionNoteData(notes)

        val updatedDistributionEntitySlot = slot<DistributionEntity>()
        verify(exactly = 1) { distributionRepository.save(capture(updatedDistributionEntitySlot)) }

        val updatedDistributionEntity = updatedDistributionEntitySlot.captured
        assertThat(updatedDistributionEntity.notes).isNull()
    }

    @Test
    fun `generate customerlist pdf - compare`() {
        val logoBytes = IOUtils.toByteArray(javaClass.getResourceAsStream("/assets/logo.png"))
        val pdfModel = HouseholdListPdfModel(
            logoContentType = MimeTypeUtils.IMAGE_PNG_VALUE,
            logoBytes = logoBytes,
            title = "Kundenliste zur Ausgabe vom 01.01.2026",
            halftimeTicketNumber = 51,
            countHouseholdsOverall = 3,
            countPersonsOverall = 4,
            households = listOf(
                HouseholdListItem(ticketNumber = 50, householdId = 100, countPersons = 2, countInfants = 1),
                HouseholdListItem(ticketNumber = 51, householdId = 200, countPersons = 1, countInfants = 0, halftime = true),
                HouseholdListItem(ticketNumber = 52, householdId = 300, countPersons = 1, countInfants = 0),
            ),
        )

        val pdfBytes = PDFService().generatePdf(pdfModel, "/pdf-templates/distribution-customerlist/customerlist.xsl")
        FileUtils.writeByteArrayToFile(File(comparisonResultDirectory, "customerlist-result.pdf"), pdfBytes)

        val document = Loader.loadPDF(pdfBytes)
        val pdfRenderer = PDFRenderer(document)

        assertThat(document.numberOfPages).isEqualTo(1)

        val expectedImage = ImageIO.read(javaClass.getResourceAsStream("$CUSTOMER_LIST_REFERENCES_PATH/customerlist-actual.png"))
        ImageIO.write(expectedImage, "png", File(comparisonResultDirectory, "customerlist-expected.png"))
        val actualImage = pdfRenderer.renderImageWithDPI(0, 300f, ImageType.RGB)
        ImageIO.write(actualImage, "png", File(comparisonResultDirectory, "customerlist-actual.png"))

        // The "Seite X von Y" footer (bottom-right, driven by fo:page-number-citation-last) renders
        // at a small font size and its anti-aliasing differs slightly by OS font rasterizer, even with
        // an embedded font - unlike the rest of the page, which renders pixel-identical across OSes.
        // It actually sits ~170-200px above the bottom edge (not right at the edge), so the excluded
        // band needs to reach further up than its own height would suggest.
        val footerExclusionArea = Rectangle(0, actualImage.height - 250, actualImage.width, actualImage.height)
        val comparisonResult = ImageComparison(expectedImage, actualImage)
            .setExcludedAreas(listOf(footerExclusionArea))
            .compareImages()
        comparisonResult.writeResultTo(File(comparisonResultDirectory, "customerlist-diff.png"))

        assertThat(comparisonResult.imageComparisonState).isEqualTo(ImageComparisonState.MATCH)

        document.close()
    }

    // A fresh entity rather than the shared `testDistributionEntity` - sendMails() only accepts an
    // already-closed distribution, and mutating the shared singleton's endedAt would leak into
    // other tests that assume it stays open.
    private fun closedDistributionForSendMails() = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
        id = 123
        endedAt = LocalDateTime.now()
    }

    @Test
    fun `send mails`() {
        val closedDistribution = closedDistributionForSendMails()
        every { distributionRepository.findByIdOrNull(closedDistribution.id!!) } returns closedDistribution

        service.sendMails(closedDistribution.id!!)

        verify { eventPublisher.publishEvent(DistributionClosedEvent(closedDistribution.id!!, resend = true)) }
    }

    @Test
    fun `send mails with invalid distribution`() {
        every { distributionRepository.findByIdOrNull(testDistributionEntity.id!!) } returns null

        val exception = assertThrows<NotFoundException> { service.sendMails(testDistributionEntity.id!!) }
        assertThat(exception.body.detail).isEqualTo("Ausgabe nicht gefunden!")
    }

    @Test
    fun `send mails for a distribution that hasn't ended yet returns a conflict`() {
        val openDistribution = DistributionEntity(startedAt = LocalDateTime.now(), startedByUser = testUserEntity).apply {
            id = 124
            endedAt = null
        }
        every { distributionRepository.findByIdOrNull(openDistribution.id!!) } returns openDistribution

        val exception = assertThrows<ConflictException> { service.sendMails(openDistribution.id!!) }
        assertThat(exception.body.detail).isEqualTo("Ausgabe ist noch nicht beendet!")
        verify(exactly = 0) { eventPublisher.publishEvent(any<DistributionClosedEvent>()) }
    }

    @Test
    fun `send mails forwards the error when publishing fails`() {
        val closedDistribution = closedDistributionForSendMails()
        every { distributionRepository.findByIdOrNull(closedDistribution.id!!) } returns closedDistribution
        every { eventPublisher.publishEvent(any<DistributionClosedEvent>()) } throws IllegalStateException("Test exception")

        val exception = assertThrows<IllegalStateException> { service.sendMails(closedDistribution.id!!) }
        assertThat(exception.message).isEqualTo("Test exception")
    }
}
