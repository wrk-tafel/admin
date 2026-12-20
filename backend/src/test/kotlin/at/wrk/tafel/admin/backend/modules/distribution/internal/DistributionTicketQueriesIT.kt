package at.wrk.tafel.admin.backend.modules.distribution.internal

import at.wrk.tafel.admin.backend.TafelBaseIntegrationTest
import at.wrk.tafel.admin.backend.common.test.TestdataGenerator.createCountry
import at.wrk.tafel.admin.backend.common.test.TestdataGenerator.createDistribution
import at.wrk.tafel.admin.backend.common.test.TestdataGenerator.createHousehold
import at.wrk.tafel.admin.backend.common.test.TestdataGenerator.createUser
import at.wrk.tafel.admin.backend.database.model.distribution.DistributionEntity
import at.wrk.tafel.admin.backend.database.model.distribution.DistributionHouseholdEntity
import at.wrk.tafel.admin.backend.database.model.distribution.DistributionHouseholdRepository
import at.wrk.tafel.admin.backend.database.model.household.HouseholdEntity
import at.wrk.tafel.admin.backend.database.model.household.HouseholdRepository
import at.wrk.tafel.admin.backend.database.model.person.PersonEntity
import at.wrk.tafel.admin.backend.database.model.staticdata.CountryEntity
import at.wrk.tafel.admin.backend.modules.dashboard.internal.DashboardService
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillRecipient
import jakarta.persistence.EntityManagerFactory
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.hibernate.SessionFactory
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager
import org.springframework.data.domain.PageRequest
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * The frequent distribution requests read one ticket or a count - against the real queries, and
 * bounded by what Hibernate actually loads, since a mocked repository can't tell a single-row read
 * from one that loads the day's whole list.
 */
@Transactional
class DistributionTicketQueriesIT : TafelBaseIntegrationTest() {

    companion object {
        private const val TICKETS_OF_THE_DAY = 6
    }

    @Autowired
    private lateinit var testEntityManager: TestEntityManager

    @Autowired
    private lateinit var entityManagerFactory: EntityManagerFactory

    @Autowired
    private lateinit var repository: DistributionHouseholdRepository

    @Autowired
    private lateinit var distributionService: DistributionService

    @Autowired
    private lateinit var dashboardService: DashboardService

    @Autowired
    private lateinit var householdRepository: HouseholdRepository

    private lateinit var distribution: DistributionEntity
    private lateinit var tickets: List<DistributionHouseholdEntity>
    private lateinit var country: CountryEntity

    private val statistics get() = entityManagerFactory.unwrap(SessionFactory::class.java).statistics

    @BeforeEach
    fun beforeEach() {
        val user = testEntityManager.persist(createUser())
        country = testEntityManager.persist(createCountry())
        distribution = testEntityManager.persist(createDistribution(user))

        tickets = (1..TICKETS_OF_THE_DAY).map { number ->
            val household = createHousehold(user, country)
            testEntityManager.persist(household)
            household.mainPerson = household.persons.first { it.isMainPerson }
            testEntityManager.persist(
                DistributionHouseholdEntity(
                    distribution = distribution,
                    household = household,
                    ticketNumber = number,
                    processed = number <= 2,
                ),
            )
        }
        testEntityManager.flush()
    }

    @AfterEach
    fun afterEach() {
        statistics.isStatisticsEnabled = false
    }

    @Test
    fun `finds one ticket by its number and by its household's business number`() {
        val ticket = tickets[3]

        assertThat(repository.findByDistributionIdAndTicketNumber(distribution.id!!, 4)?.id).isEqualTo(ticket.id)
        assertThat(repository.findByDistributionIdAndHouseholdHouseholdId(distribution.id!!, ticket.household!!.householdId)?.id).isEqualTo(ticket.id)
        assertThat(repository.findByDistributionIdAndTicketNumber(distribution.id!!, 999)).isNull()
    }

    @Test
    fun `the queue's next ticket is the lowest open one, its previous the highest processed one`() {
        assertThat(repository.findNextUnprocessed(distribution.id!!)?.ticketNumber).isEqualTo(3)
        assertThat(repository.findLastProcessed(distribution.id!!)?.ticketNumber).isEqualTo(2)
    }

    @Test
    fun `goodwill packages come after every numbered ticket, in the order they were handed out`() {
        val first = distributionService.assignGoodwillTicket(personCount = 3, infantCount = 0, recipient = GoodwillRecipient("Max", "Muster", LocalDate.of(1990, 5, 1)))
        val second = distributionService.assignGoodwillTicket(personCount = 1, infantCount = 0, recipient = GoodwillRecipient("Erika", "Muster", LocalDate.of(1985, 1, 2)))
        testEntityManager.flush()

        tickets.forEach { it.processed = true }
        testEntityManager.flush()
        testEntityManager.clear()
        assertThat(repository.findNextUnprocessed(distribution.id!!)?.id).isEqualTo(first)
        assertThat(repository.findLastProcessed(distribution.id!!)?.ticketNumber).isEqualTo(TICKETS_OF_THE_DAY)

        repository.findById(first).orElseThrow().processed = true
        testEntityManager.flush()
        testEntityManager.clear()
        assertThat(repository.findNextUnprocessed(distribution.id!!)?.id).isEqualTo(second)
        assertThat(repository.findLastProcessed(distribution.id!!)?.id).isEqualTo(first)
    }

    @Test
    fun `counts processed tickets and sees whether any ticket is open`() {
        assertThat(repository.countByDistributionIdAndProcessedTrue(distribution.id!!)).isEqualTo(2)
        assertThat(repository.existsByDistributionIdAndProcessedFalse(distribution.id!!)).isTrue()

        tickets.forEach { it.processed = true }
        testEntityManager.flush()

        assertThat(repository.existsByDistributionIdAndProcessedFalse(distribution.id!!)).isFalse()
    }

    @Test
    fun `counts additional persons without main persons and without the ones excluded from their household`() {
        addPerson(tickets[0].household!!, excludeFromHousehold = false)
        addPerson(tickets[0].household!!, excludeFromHousehold = true)
        addPerson(tickets[1].household!!, excludeFromHousehold = false)
        testEntityManager.flush()
        val expected = countAdditionalPersonsThroughTheEntities()

        assertThat(repository.countAdditionalPersons(distribution.id!!)).isEqualTo(expected)
    }

    @Test
    fun `a check-in reads the rows it checks, not the day's list`() {
        val newHousehold = tickets[5].household!!.householdId

        val loaded = ticketsLoadedBy { distributionService.assignHouseholdToDistribution(newHousehold, 100) }

        assertThat(loaded).isLessThanOrEqualTo(1)
    }

    @Test
    fun `the ticket screen reads the current ticket and counts, not the day's list`() {
        val loaded = ticketsLoadedBy {
            val ticket = distributionService.getCurrentTicketScreenTicket()
            assertThat(ticket.ticketNumber).isEqualTo(3)
            assertThat(ticket.processedTicketsCount).isEqualTo(2)
            assertThat(ticket.totalTicketsCount).isEqualTo(TICKETS_OF_THE_DAY)
        }

        assertThat(loaded).isLessThanOrEqualTo(1)
    }

    @Test
    fun `the dashboard counts tickets and persons without loading them`() {
        val loaded = ticketsLoadedBy {
            val data = dashboardService.getData()
            assertThat(data.tickets!!.countProcessedTickets).isEqualTo(2)
            assertThat(data.tickets.countTotalTickets).isEqualTo(TICKETS_OF_THE_DAY)
        }

        assertThat(loaded).isZero()
    }

    private fun ticketsLoadedBy(block: () -> Unit): Long {
        testEntityManager.clear()
        statistics.isStatisticsEnabled = true
        statistics.clear()
        block()
        testEntityManager.flush()
        return statistics.getEntityStatistics(DistributionHouseholdEntity::class.java.name).loadCount
    }

    @Test
    fun `a goodwill package is stored without a household and counts its further persons`() {
        val id = distributionService.assignGoodwillTicket(personCount = 3, infantCount = 1, recipient = GoodwillRecipient("Max", "Muster", LocalDate.of(1990, 5, 1)))
        distributionService.assignGoodwillTicket(personCount = 1, infantCount = 0, recipient = GoodwillRecipient("Erika", "Muster", LocalDate.of(1985, 1, 2)))
        testEntityManager.flush()
        testEntityManager.clear()

        val stored = repository.findByIdAndDistributionId(id, distribution.id!!)!!
        assertThat(stored.ticketNumber).isNull()
        assertThat(stored.household).isNull()
        assertThat(stored.goodwill).isTrue()
        assertThat(stored.goodwillPersonCount).isEqualTo(3)
        assertThat(stored.goodwillInfantCount).isEqualTo(1)
        assertThat(repository.countGoodwillAdditionalPersons(distribution.id!!)).isEqualTo(2)
        assertThat(repository.countAdditionalPersons(distribution.id!!)).isEqualTo(countAdditionalPersonsThroughTheEntities())
    }

    @Test
    fun `the database refuses a goodwill package that belongs to a household`() {
        val household = tickets[0].household!!

        assertThatThrownBy {
            testEntityManager.persist(
                DistributionHouseholdEntity(
                    distribution = distribution,
                    household = household,
                    ticketNumber = null,
                    goodwill = true,
                    goodwillPersonCount = 1,
                    goodwillInfantCount = 0,
                ),
            )
            testEntityManager.flush()
        }.hasStackTraceContaining("ck_distributions_households_goodwill")
    }

    @Test
    fun `the database refuses a goodwill package with a ticket number`() {
        assertThatThrownBy {
            testEntityManager.persist(
                DistributionHouseholdEntity(
                    distribution = distribution,
                    household = null,
                    ticketNumber = 62,
                    goodwill = true,
                    goodwillPersonCount = 1,
                    goodwillInfantCount = 0,
                ),
            )
            testEntityManager.flush()
        }.hasStackTraceContaining("ck_distributions_households_ticket_number")
    }

    @Test
    fun `the database refuses a household's ticket without a ticket number`() {
        assertThatThrownBy {
            testEntityManager.persist(DistributionHouseholdEntity(distribution = distribution, household = tickets[0].household, ticketNumber = null))
            testEntityManager.flush()
        }.hasStackTraceContaining("ck_distributions_households_ticket_number")
    }

    @Test
    fun `the database refuses a ticket with neither a household nor a goodwill package`() {
        assertThatThrownBy {
            testEntityManager.persist(DistributionHouseholdEntity(distribution = distribution, household = null, ticketNumber = 61))
            testEntityManager.flush()
        }.hasStackTraceContaining("ck_distributions_households_goodwill")
    }

    @Test
    fun `finds the earlier goodwill packages of a recipient, tolerating typos in the name or the birth date`() {
        val birthDate = LocalDate.of(1990, 5, 1)
        persistEarlierGoodwillPackage(LocalDateTime.now().minusWeeks(1), firstname = "Mohamed", lastname = "Muster", birthDate = birthDate)
        persistEarlierGoodwillPackage(LocalDateTime.now().minusWeeks(2), firstname = "Muster", lastname = "Mohammed", birthDate = birthDate)
        persistEarlierGoodwillPackage(LocalDateTime.now().minusWeeks(3), firstname = "Mohammed", lastname = "Muster", birthDate = LocalDate.of(1990, 1, 5))
        // not the same person: another name with the same birth date, and a similar name with another birth date
        persistEarlierGoodwillPackage(LocalDateTime.now().minusWeeks(4), firstname = "Anna", lastname = "Andere", birthDate = birthDate)
        persistEarlierGoodwillPackage(LocalDateTime.now().minusWeeks(5), firstname = "Mohamed", lastname = "Muster", birthDate = LocalDate.of(1970, 1, 1))
        testEntityManager.flush()
        testEntityManager.clear()

        val found = repository.findGoodwillPackagesOfRecipient("MOHAMMED", "muster", birthDate)

        assertThat(found.map { it.firstname to it.lastname }).containsExactly("Mohamed" to "Muster", "Muster" to "Mohammed", "Mohammed" to "Muster")
        assertThat(found.map { it.exactName to it.sameBirthDate }).containsExactly(false to true, true to true, true to false)
        assertThat(found.first().distributionStartedAt.toLocalDate()).isEqualTo(LocalDate.now().minusWeeks(1))
    }

    @Test
    fun `finds the registered persons a goodwill recipient may be, main or additional, despite typos`() {
        val household = tickets[0].household!!
        val main = household.persons.first { it.isMainPerson }
        val member = PersonEntity(household = household, country = country, isMainPerson = false)
        member.firstname = "Mohamed"
        member.lastname = "Beispiel"
        member.birthDate = LocalDate.of(2001, 7, 8)
        household.persons.add(member)
        testEntityManager.persist(member)
        testEntityManager.flush()
        testEntityManager.clear()

        // a typo in the first name, same birth date
        val byTypo = householdRepository.findPersonsMatchingGoodwillRecipient(main.firstname!!.dropLast(1), main.lastname!!, main.birthDate!!)
        // first and last name swapped, a different spelling, the additional person of the household
        val bySpelling = householdRepository.findPersonsMatchingGoodwillRecipient("Beispiel", "Mohammed", LocalDate.of(2001, 7, 8))
        // the exact name with another birth date
        val byName = householdRepository.findPersonsMatchingGoodwillRecipient("Mohamed", "Beispiel", LocalDate.of(2001, 8, 7))
        val nobody = householdRepository.findPersonsMatchingGoodwillRecipient("Mohamed", "Anders", LocalDate.of(2001, 7, 8))

        assertThat(byTypo.map { Triple(it.householdId, it.mainPerson, it.exactName to it.sameBirthDate) })
            .containsExactly(Triple(household.householdId, true, false to true))
        assertThat(bySpelling.map { Triple(it.householdId, it.mainPerson, it.exactName to it.sameBirthDate) })
            .containsExactly(Triple(household.householdId, false, false to true))
        assertThat(byName.map { it.exactName to it.sameBirthDate }).containsExactly(true to false)
        assertThat(byName.single().validUntil).isEqualTo(household.validUntil)
        assertThat(byName.single().locked).isFalse()
        assertThat(nobody).isEmpty()
    }

    @Test
    fun `lists the goodwill packages newest first and searches the folded name`() {
        persistEarlierGoodwillPackage(LocalDateTime.now().minusWeeks(1), firstname = "Jürgen", lastname = "Groß", birthDate = LocalDate.of(1980, 2, 3))
        persistEarlierGoodwillPackage(LocalDateTime.now().minusWeeks(2), firstname = "Anna", lastname = "Andere", birthDate = LocalDate.of(1980, 2, 3))
        val cleared = persistEarlierGoodwillPackage(LocalDateTime.now().minusYears(2), firstname = "Alt", lastname = "Alt", birthDate = LocalDate.of(1980, 2, 3))
        testEntityManager.flush()
        repository.clearGoodwillRecipientsOfDistributionsStartedBefore(LocalDateTime.now().minusYears(1))
        testEntityManager.clear()

        val all = repository.findGoodwillPackages(null, PageRequest.of(0, 2))
        val found = repository.findGoodwillPackages("jurgen gross", PageRequest.of(0, 10))

        assertThat(all.totalElements).isEqualTo(3)
        assertThat(all.content.map { it.lastname }).containsExactly("Groß", "Andere")
        assertThat(found.content.map { it.lastname }).containsExactly("Groß")
        // the third, on the next page, is the one whose name was cleared
        val clearedRow = repository.findGoodwillPackages(null, PageRequest.of(1, 2)).content.single()
        assertThat(clearedRow.lastname).isNull()
        assertThat(clearedRow.distributionStartedAt.toLocalDate()).isEqualTo(cleared.distribution.startedAt.toLocalDate())
    }

    @Test
    fun `clearing the recipients forgets only the names of old distributions`() {
        val old = persistEarlierGoodwillPackage(LocalDateTime.now().minusYears(2), firstname = "Max", lastname = "Muster", birthDate = LocalDate.of(1990, 5, 1))
        val current = distributionService.assignGoodwillTicket(personCount = 1, infantCount = 0, recipient = GoodwillRecipient("Max", "Muster", LocalDate.of(1990, 5, 1)))
        testEntityManager.flush()

        val cleared = repository.clearGoodwillRecipientsOfDistributionsStartedBefore(LocalDateTime.now().minusYears(1))
        testEntityManager.clear()

        assertThat(cleared).isEqualTo(1)
        val oldAfter = repository.findById(old.id!!).orElseThrow()
        assertThat(oldAfter.goodwillFirstname).isNull()
        assertThat(oldAfter.goodwillLastname).isNull()
        assertThat(oldAfter.goodwillBirthDate).isNull()
        assertThat(oldAfter.goodwillPersonCount).isEqualTo(2)
        assertThat(repository.findById(current).orElseThrow().goodwillLastname).isEqualTo("Muster")
        assertThat(repository.clearGoodwillRecipientsOfDistributionsStartedBefore(LocalDateTime.now().minusYears(1))).isZero()
    }

    private fun persistEarlierGoodwillPackage(
        startedAt: LocalDateTime,
        firstname: String,
        lastname: String,
        birthDate: LocalDate,
    ): DistributionHouseholdEntity {
        val earlierDistribution = testEntityManager.persist(
            DistributionEntity(startedAt = startedAt, startedByUser = distribution.startedByUser).apply { endedAt = startedAt.plusHours(4) },
        )
        return testEntityManager.persist(
            DistributionHouseholdEntity(
                distribution = earlierDistribution,
                household = null,
                ticketNumber = null,
                processed = true,
                goodwill = true,
                goodwillPersonCount = 2,
                goodwillInfantCount = 0,
                goodwillFirstname = firstname,
                goodwillLastname = lastname,
                goodwillBirthDate = birthDate,
            ),
        )
    }

    private fun addPerson(household: HouseholdEntity, excludeFromHousehold: Boolean) {
        val person = PersonEntity(household = household, country = country, isMainPerson = false)
        person.lastname = "Additional"
        person.firstname = "Person"
        person.excludeFromHousehold = excludeFromHousehold
        household.persons.add(person)
        testEntityManager.persist(person)
    }

    private fun countAdditionalPersonsThroughTheEntities(): Long = tickets
        .flatMap { it.household!!.additionalPersons() }
        .count { !it.excludeFromHousehold }
        .toLong()
}
