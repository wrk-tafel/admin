package at.wrk.tafel.admin.backend.modules.distribution.internal

import at.wrk.tafel.admin.backend.common.api.PagedResponse
import at.wrk.tafel.admin.backend.common.api.PaginationDefaults
import at.wrk.tafel.admin.backend.common.auth.model.TafelAuthentication
import at.wrk.tafel.admin.backend.common.pdf.PDFService
import at.wrk.tafel.admin.backend.common.sanitizeForLog
import at.wrk.tafel.admin.backend.database.common.audit.AuditLogWriter
import at.wrk.tafel.admin.backend.database.common.audit.AuditOperation
import at.wrk.tafel.admin.backend.database.common.audit.AuditScope
import at.wrk.tafel.admin.backend.database.common.lock.AdvisoryLockKey
import at.wrk.tafel.admin.backend.database.common.lock.AdvisoryLockService
import at.wrk.tafel.admin.backend.database.model.auth.UserRepository
import at.wrk.tafel.admin.backend.database.model.distribution.*
import at.wrk.tafel.admin.backend.database.model.household.HouseholdRepository
import at.wrk.tafel.admin.backend.database.model.logistics.RouteEntity
import at.wrk.tafel.admin.backend.database.model.logistics.RouteRepository
import at.wrk.tafel.admin.backend.database.model.logistics.ShelterRepository
import at.wrk.tafel.admin.backend.modules.base.exception.BusinessRuleException
import at.wrk.tafel.admin.backend.modules.base.exception.ConflictException
import at.wrk.tafel.admin.backend.modules.base.exception.NotFoundException
import at.wrk.tafel.admin.backend.modules.distribution.events.AllTicketsProcessedEvent
import at.wrk.tafel.admin.backend.modules.distribution.events.CheckinStartedEvent
import at.wrk.tafel.admin.backend.modules.distribution.events.DistributionClosedEvent
import at.wrk.tafel.admin.backend.modules.distribution.events.DistributionStartedEvent
import at.wrk.tafel.admin.backend.modules.distribution.events.FoodHandoutStartedEvent
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.DistributionCloseResponse
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.DistributionItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.DistributionUpdateResponse
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillCustomerMatchItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillPackageItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillPackageListItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillPackageMatch
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillRecipient
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillRecipientHistoryResponse
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.HouseholdListItem
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.HouseholdListPdfModel
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.HouseholdListPdfResult
import at.wrk.tafel.admin.backend.modules.distribution.internal.ticket.TicketScreenTicketResponse
import org.apache.commons.io.IOUtils
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.util.MimeTypeUtils
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.format.DateTimeFormatter

@Service
class DistributionService(
    private val distributionRepository: DistributionRepository,
    private val userRepository: UserRepository,
    private val distributionHouseholdRepository: DistributionHouseholdRepository,
    private val householdRepository: HouseholdRepository,
    private val pdfService: PDFService,
    private val transactionTemplate: TransactionTemplate,
    private val shelterRepository: ShelterRepository,
    private val routeRepository: RouteRepository,
    private val advisoryLockService: AdvisoryLockService,
    private val eventPublisher: ApplicationEventPublisher,
    private val auditLogWriter: AuditLogWriter,
) {
    companion object {
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy")
        private val logger = LoggerFactory.getLogger(DistributionService::class.java)
        private const val ALREADY_CLOSED_MESSAGE = "Ausgabe bereits geschlossen!"
    }

    fun getDistributions(): List<DistributionEntity> = distributionRepository.getDistributionEntityByEndedAtIsNotNullOrderByStartedAtDesc()

    fun getDistributionItems(): List<DistributionItem> = getDistributions().map { mapDistribution(it) }

    fun createNewDistribution(): DistributionEntity {
        var result: DistributionEntity? = null

        val acquired = advisoryLockService.tryWithLock(AdvisoryLockKey.CREATE_DISTRIBUTION) {
            val currentDistribution = distributionRepository.getCurrentDistribution()
            if (currentDistribution != null) {
                throw ConflictException("Ausgabe bereits gestartet!")
            }

            val authenticatedUser = SecurityContextHolder.getContext().authentication as TafelAuthentication

            // REQUIRES_NEW to ensure the new distribution is committed before DistributionStartedEvent
            // listeners react to it - same reasoning as closeDistribution's use of REQUIRES_NEW below.
            val requiresNewTemplate = TransactionTemplate(transactionTemplate.transactionManager!!).apply {
                propagationBehavior = Propagation.REQUIRES_NEW.value()
            }

            val newDistribution = requiresNewTemplate.execute {
                val startedByUser = checkNotNull(userRepository.findByUsername(authenticatedUser.username!!)) {
                    "Angemeldeter Benutzer '${authenticatedUser.username}' nicht vorhanden!"
                }

                val newDistribution = DistributionEntity(
                    startedAt = LocalDateTime.now(),
                    startedByUser = startedByUser,
                )

                val statisticEntity = DistributionStatisticEntity(distribution = newDistribution)
                newDistribution.statistic = statisticEntity

                distributionRepository.save(newDistribution).also {
                    logger.info("Started distribution: ID ${it.id} (started by: ${sanitizeForLog(startedByUser.username)}, at: ${it.startedAt})")
                }
            }

            result = newDistribution
        }

        if (!acquired) {
            throw ConflictException("Eine neue Ausgabe wird gerade gestartet. Bitte kurz warten und im Anschluss die Seite neu laden.")
        }

        val createdDistribution = checkNotNull(result) { "Ausgabe konnte nicht gestartet werden!" }

        // Published outside the locked block on purpose: the lock is transaction-level, so anything
        // running inside that block extends the lock, its transaction and its pooled connection for as
        // long as it takes. Listeners are free to do slow work (the push fan-out in `push` does blocking
        // HTTPS sends per device), and none of it needs the CREATE_DISTRIBUTION lock - that lock only
        // guards the "no distribution running yet" check plus the insert above.
        try {
            eventPublisher.publishEvent(DistributionStartedEvent(createdDistribution.id!!))
        } catch (e: Exception) {
            logger.error("Publishing DistributionStartedEvent failed", e)
            throw e
        }

        return createdDistribution
    }

    fun createNewDistributionItem(): DistributionItem = mapDistribution(createNewDistribution())

    @Transactional(readOnly = true)
    fun getCurrentDistribution(): DistributionEntity? = distributionRepository.getCurrentDistribution()

    /** The open distribution together with its registered-household count, as the header shows it. */
    @Transactional(readOnly = true)
    fun getCurrentDistributionUpdate(): DistributionUpdateResponse {
        val distribution = getCurrentDistribution() ?: return DistributionUpdateResponse(distribution = null)
        return DistributionUpdateResponse(
            distribution = mapDistribution(distribution),
            registeredCustomers = distributionHouseholdRepository.countAllByDistributionId(distribution.id!!),
        )
    }

    fun hasCurrentDistribution(): Boolean = getCurrentDistribution() != null

    /**
     * When the most recently ended distribution ended - the ticket-screen SSE stream uses it as
     * the lower bound for replaying what the monitor last showed (see
     * [at.wrk.tafel.admin.backend.modules.distribution.internal.ticket.TicketScreenSseTopic]),
     * so state from a past distribution day never resurfaces on a freshly opened monitor.
     */
    fun getLastEndedDistributionTime(): LocalDateTime? = distributionRepository.findFirstByEndedAtIsNotNullOrderByStartedAtDesc()?.endedAt

    /**
     * Wrapped in [AdvisoryLockKey.ASSIGN_HOUSEHOLD_TO_DISTRIBUTION] because the checks below are a
     * check-then-act against two `UNIQUE` constraints (`uc_distributionid_ticketnumber` and
     * `uq_distributions_households_distribution_household`): two check-in desks submitting the same
     * ticket number, or the same household, within the same window would otherwise both pass the
     * check and the loser would get a duplicate-key 500 instead of the intended
     * [ConflictException].
     *
     * Also takes [AdvisoryLockKey.CLOSE_DISTRIBUTION] (blocking, before the inner lock) so this
     * can't straddle an in-flight [closeDistribution]: without it, the interceptor's
     * `@TafelActiveDistributionRequired` check could pass just before a concurrent close commits,
     * turning `getCurrentDistribution()!!` into an NPE instead of the [ConflictException] below - or
     * this insert could commit *after* [DistributionEndedEventListener] already read
     * `distribution.households` for the closing distribution, silently excluding the household from
     * that day's statistics and cost-contribution tracking (issue #3602).
     *
     * Every desk waits on these locks, so the section reads the two rows it checks rather than the
     * day's whole list of households.
     */
    @Transactional
    fun assignHouseholdToDistribution(
        householdId: Long,
        ticketNumber: Int,
    ) {
        advisoryLockService.acquireLock(AdvisoryLockKey.CLOSE_DISTRIBUTION)
        advisoryLockService.withLock(AdvisoryLockKey.ASSIGN_HOUSEHOLD_TO_DISTRIBUTION) {
            val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

            val household = householdRepository.findByHouseholdId(householdId)
                ?: throw NotFoundException("Kunde Nr. $householdId nicht vorhanden!")
            val existingHousehold = distributionHouseholdRepository.findByDistributionIdAndHouseholdHouseholdId(distribution.id!!, householdId)

            val existingTicket = distributionHouseholdRepository.findByDistributionIdAndTicketNumber(distribution.id!!, ticketNumber)

            // Can't assign to another household if already assigned but ok if it's the same household (update costContributionPaid flag)
            if (existingTicket != null && existingTicket.household?.householdId != householdId) {
                throw ConflictException("Ticketnummer $ticketNumber bereits vergeben!")
            }

            // The lock is enforced here rather than only by the screens: a screen that loaded the
            // household before a colleague locked it still offers the ticket. Re-submitting the
            // ticket the household already holds stays possible - it changes nothing about who
            // gets food today. An expired validity is deliberately no refusal, only the lock is.
            val resubmitsOwnTicket = existingHousehold?.ticketNumber == ticketNumber
            if (household.locked && !resubmitsOwnTicket) {
                throw BusinessRuleException("Kunde Nr. $householdId ist gesperrt und kann kein Ticket erhalten!")
            }

            val entry = existingHousehold ?: DistributionHouseholdEntity(
                distribution = distribution,
                household = household,
                ticketNumber = ticketNumber,
            )
            entry.distribution = distribution
            entry.household = household
            entry.ticketNumber = ticketNumber
            entry.processed = false

            distributionHouseholdRepository.save(entry)

            markCheckinStarted(distribution)
        }
    }

    /**
     * Hands out a goodwill package ("Kulanzpaket"): a ticket for someone who is not a registered
     * household, e.g. a newcomer who didn't bring the documents for the registration yet. It is called
     * on the ticket monitor and listed on the Kundenliste like any other ticket, but belongs to no
     * household - so there is no lock to check and no cost contribution to charge. Same locks as
     * [assignHouseholdToDistribution], for the same reasons.
     *
     * The [recipient] is recorded so a later check-in can see they already got one (see
     * [getGoodwillRecipientHistory]); it is never printed or shown on the ticket monitor, and is
     * cleared again by `GoodwillRecipientRetentionService`.
     */
    @Transactional
    fun assignGoodwillTicket(
        ticketNumber: Int,
        personCount: Int,
        infantCount: Int,
        recipient: GoodwillRecipient,
    ) {
        if (infantCount > personCount) {
            throw BusinessRuleException("Es können nicht mehr Kinder unter 3 Jahren als Personen angegeben werden!")
        }
        val firstname = recipient.firstname.trim()
        val lastname = recipient.lastname.trim()
        if (firstname.isEmpty() || lastname.isEmpty()) {
            throw BusinessRuleException("Vor- und Nachname sind für ein Kulanzpaket erforderlich!")
        }

        advisoryLockService.acquireLock(AdvisoryLockKey.CLOSE_DISTRIBUTION)
        advisoryLockService.withLock(AdvisoryLockKey.ASSIGN_HOUSEHOLD_TO_DISTRIBUTION) {
            val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

            if (distributionHouseholdRepository.findByDistributionIdAndTicketNumber(distribution.id!!, ticketNumber) != null) {
                throw ConflictException("Ticketnummer $ticketNumber bereits vergeben!")
            }

            distributionHouseholdRepository.save(
                DistributionHouseholdEntity(
                    distribution = distribution,
                    household = null,
                    ticketNumber = ticketNumber,
                    goodwill = true,
                    goodwillPersonCount = personCount,
                    goodwillInfantCount = infantCount,
                    goodwillFirstname = firstname,
                    goodwillLastname = lastname,
                    goodwillBirthDate = recipient.birthDate,
                ),
            )
            logger.info("Goodwill package: ticket $ticketNumber for $personCount person(s) (distribution: ID ${distribution.id})")

            markCheckinStarted(distribution)
        }
    }

    /**
     * Every earlier goodwill package of [recipient] still on record (the retention job forgets them
     * after a year), newest first - including one handed out in the running distribution - and the
     * registered persons who may be the same person, so someone who already is a customer gets a
     * normal check-in instead. Matching is described at
     * [DistributionHouseholdRepository.findGoodwillPackagesOfRecipient] and
     * [HouseholdRepository.findPersonsMatchingGoodwillRecipient].
     *
     * Not read-only: every lookup is recorded in `audit_log`
     * ([AuditScope.GOODWILL_RECIPIENT_HISTORY_ENTITY_TYPE], keyed by the number of matches and the
     * customer numbers found, never the name), and [AuditLogWriter.record] only takes effect in a
     * read-write transaction. A package or customer found by the name alone comes without a birth date.
     */
    @Transactional
    fun getGoodwillRecipientHistory(recipient: GoodwillRecipient): GoodwillRecipientHistoryResponse {
        val items = distributionHouseholdRepository.findGoodwillPackagesOfRecipient(
            firstname = recipient.firstname.trim(),
            lastname = recipient.lastname.trim(),
            birthDate = recipient.birthDate,
        ).map {
            val match = goodwillMatchOf(exactName = it.exactName, sameBirthDate = it.sameBirthDate)
            GoodwillPackageItem(
                distributionDate = it.distributionStartedAt.toLocalDate(),
                ticketNumber = it.ticketNumber,
                firstname = it.firstname,
                lastname = it.lastname,
                // found by the name alone: the caller didn't know this birth date, so it isn't handed out
                birthDate = it.birthDate.takeUnless { match == GoodwillPackageMatch.OTHER_BIRTH_DATE },
                personCount = it.personCount ?: 1,
                match = match,
            )
        }
        val customers = householdRepository.findPersonsMatchingGoodwillRecipient(
            firstname = recipient.firstname.trim(),
            lastname = recipient.lastname.trim(),
            birthDate = recipient.birthDate,
        ).map {
            val match = goodwillMatchOf(exactName = it.exactName, sameBirthDate = it.sameBirthDate)
            GoodwillCustomerMatchItem(
                customerId = it.householdId,
                firstname = it.firstname,
                lastname = it.lastname,
                // Found by the name alone: the caller didn't know this birth date, so it isn't handed
                // out - the customer number is enough to look the customer up at check-in.
                birthDate = it.birthDate.takeUnless { match == GoodwillPackageMatch.OTHER_BIRTH_DATE },
                mainPerson = it.mainPerson,
                validUntil = it.validUntil,
                locked = it.locked,
                match = match,
            )
        }
        auditLogWriter.record(
            AuditLogWriter.PendingEntry(
                entityType = AuditScope.GOODWILL_RECIPIENT_HISTORY_ENTITY_TYPE,
                entityId = null,
                // the customer numbers make a lookup traceable without keeping the name it was made with
                businessKey = listOfNotNull(
                    "${items.size} Treffer",
                    customers.takeIf { it.isNotEmpty() }?.joinToString(", ", prefix = "Kunden: ") { it.customerId.toString() },
                ).joinToString(", "),
                operation = AuditOperation.READ,
                changedFields = emptyMap(),
            ),
        )
        return GoodwillRecipientHistoryResponse(items = items, customers = customers)
    }

    private fun goodwillMatchOf(exactName: Boolean, sameBirthDate: Boolean?): GoodwillPackageMatch = when {
        sameBirthDate != true -> GoodwillPackageMatch.OTHER_BIRTH_DATE
        exactName -> GoodwillPackageMatch.SAME
        else -> GoodwillPackageMatch.SIMILAR_NAME
    }

    /**
     * The "Kulanzpakete" list under "Auswertungen", newest distribution first, optionally narrowed to
     * a recipient's name (see [DistributionHouseholdRepository.findGoodwillPackages]). Every call is
     * recorded in `audit_log` as a read of [AuditScope.GOODWILL_PACKAGE_LIST_ENTITY_TYPE], without
     * the search term - which is why this isn't read-only either.
     */
    @Transactional
    fun searchGoodwillPackages(searchInput: String?, page: Int?, pageSize: Int?): PagedResponse<GoodwillPackageListItem> {
        val term = searchInput?.trim()?.takeIf { it.isNotEmpty() }
        val pageRequest = PageRequest.of(PaginationDefaults.resolvePageIndex(page), PaginationDefaults.resolvePageSize(pageSize))
        val result = distributionHouseholdRepository.findGoodwillPackages(term, pageRequest)

        auditLogWriter.record(
            AuditLogWriter.PendingEntry(
                entityType = AuditScope.GOODWILL_PACKAGE_LIST_ENTITY_TYPE,
                entityId = null,
                businessKey = listOfNotNull("Suche".takeIf { term != null }, "${result.totalElements} Treffer").joinToString(", "),
                operation = AuditOperation.READ,
                changedFields = emptyMap(),
            ),
        )

        return PagedResponse(
            items = result.content.map {
                GoodwillPackageListItem(
                    distributionDate = it.distributionStartedAt.toLocalDate(),
                    ticketNumber = it.ticketNumber,
                    firstname = it.firstname,
                    lastname = it.lastname,
                    birthDate = it.birthDate,
                    personCount = it.personCount ?: 1,
                    infantCount = it.infantCount ?: 0,
                )
            },
            totalCount = result.totalElements,
            currentPage = pageRequest.pageNumber + 1,
            totalPages = result.totalPages,
            pageSize = pageRequest.pageSize,
        )
    }

    /**
     * Takes back a goodwill package that hasn't been called yet - the check-in screen's "Rückgängig".
     * Idempotent like [deleteCurrentTicket]: a ticket that is gone already is no error.
     */
    @Transactional
    fun deleteGoodwillTicket(ticketNumber: Int) {
        val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        val entry = distributionHouseholdRepository.findByDistributionIdAndTicketNumber(distribution.id!!, ticketNumber)
            ?: return
        if (!entry.goodwill) {
            throw BusinessRuleException("Ticket $ticketNumber ist kein Kulanzpaket!")
        }
        if (entry.processed) {
            throw ConflictException("Ticket $ticketNumber wurde bereits aufgerufen!")
        }

        if (distributionHouseholdRepository.deleteUnprocessed(entry.id!!) == 1) {
            logger.info("Deleted goodwill ticket $ticketNumber (distribution: ID ${distribution.id})")
            markTicketsCompletedIfNoneLeft(distribution)
        }
    }

    // The first check-in of the day is the moment the desk opens - see DistributionPhaseEvents.
    private fun markCheckinStarted(distribution: DistributionEntity) {
        if (distributionRepository.markCheckinStarted(distribution.id!!, LocalDateTime.now()) == 1) {
            eventPublisher.publishEvent(CheckinStartedEvent(distribution.id!!))
        }
    }

    // Deleting the last unprocessed ticket reaches the same "everyone served" state as processing it
    // (see closeCurrentTicketAndGetNext), but without going through that method - so it has to mark
    // completion here too, or AllTicketsProcessedEvent never fires for this distribution.
    private fun markTicketsCompletedIfNoneLeft(distribution: DistributionEntity) {
        if (!distributionHouseholdRepository.existsByDistributionIdAndProcessedFalse(distribution.id!!) &&
            distributionRepository.markTicketsCompleted(distribution.id!!, LocalDateTime.now()) == 1
        ) {
            eventPublisher.publishEvent(
                AllTicketsProcessedEvent(
                    distributionId = distribution.id!!,
                    ticketCount = distributionHouseholdRepository.countAllByDistributionId(distribution.id!!),
                ),
            )
        }
    }

    /** What a log line names as the ticket's holder - the household number, or that it is a goodwill package. */
    private fun ticketHolderForLog(entry: DistributionHouseholdEntity): String = entry.household?.householdId?.let { "household: $it" } ?: "goodwill package"

    /**
     * Not read-only: the Kundenliste export is one of the sensitive-handful reads recorded in
     * `audit_log` (see issue #3180), and [AuditLogWriter.record]'s write only takes effect for a
     * transaction that actually commits as one - see [AuditLogWriter]'s `beforeCommit`.
     */
    @Transactional
    fun generateHouseholdListPdf(): HouseholdListPdfResult? {
        val currentDistribution = distributionRepository.getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        val formattedDate = DATE_FORMATTER.format(currentDistribution.startedAt)

        auditLogWriter.record(
            AuditLogWriter.PendingEntry(
                entityType = AuditScope.DISTRIBUTION_HOUSEHOLD_LIST_ENTITY_TYPE,
                entityId = currentDistribution.id,
                businessKey = formattedDate,
                operation = AuditOperation.READ,
                changedFields = emptyMap(),
            ),
        )
        val sortedHouseholds = distributionHouseholdRepository.findByDistributionId(currentDistribution.id!!)
            .sortedBy { it.ticketNumber }
        val countHouseholds = sortedHouseholds.size

        val halftimeIndex = BigDecimal(countHouseholds - 1).divide(BigDecimal("2"), RoundingMode.FLOOR).toInt()
        val halftimeTicketNumber = if (countHouseholds > 1) sortedHouseholds[halftimeIndex].ticketNumber else null
        // one per ticket below, plus every further person of a household or a goodwill package
        val countAddPersons = sortedHouseholds
            .mapNotNull { it.household }
            .flatMap {
                it.additionalPersons().filterNot { addPerson -> addPerson.excludeFromHousehold }
            }
            .count() +
            sortedHouseholds.filter { it.goodwill }.sumOf { (it.goodwillPersonCount ?: 1) - 1 }

        val logoBytes = IOUtils.toByteArray(javaClass.getResourceAsStream("/assets/logo.png"))
        val data = HouseholdListPdfModel(
            logoContentType = MimeTypeUtils.IMAGE_PNG_VALUE,
            logoBytes = logoBytes,
            title = "Kundenliste zur Ausgabe vom $formattedDate",
            halftimeTicketNumber = halftimeTicketNumber,
            countHouseholdsOverall = countHouseholds,
            countPersonsOverall = countAddPersons + countHouseholds,
            households = mapHouseholdsForPdf(sortedHouseholds, currentDistribution.startedAt.toLocalDate()),
        )

        val bytes = pdfService.generatePdf(data, "/pdf-templates/distribution-customerlist/customerlist.xsl")
        val filename = "kundenliste-ausgabe-$formattedDate.pdf"
        return HouseholdListPdfResult(filename = filename, bytes = bytes)
    }

    @Transactional(readOnly = true)
    fun getCurrentTicketNumber(householdId: Long? = null): DistributionHouseholdEntity? {
        val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        return getFirstUnprocessedDistributionHouseholdEntity(distribution, householdId)
    }

    @Transactional(readOnly = true)
    fun getCurrentTicketNumberValue(householdId: Long? = null): Int? = getCurrentTicketNumber(householdId)?.ticketNumber

    /**
     * Same "current ticket" lookup as [getCurrentTicketNumber], but mapped to a DTO so that
     * [DistributionTicketScreenController] (which also needs the household id and its pending
     * debt, not just the ticket number) never has to touch [DistributionHouseholdEntity] itself -
     * controllers are architecturally forbidden from depending on `database.model` entities
     * directly, see `ProjectSpecificRulesTest`.
     */
    @Transactional(readOnly = true)
    fun getCurrentTicketScreenTicket(): TicketScreenTicketResponse {
        val distribution = getCurrentDistribution() ?: return mapToTicketScreenTicket(null, null)
        return mapToTicketScreenTicket(getCurrentTicketNumber(), distribution)
    }

    @Transactional
    fun reopenAndGetPreviousTicket(): TicketScreenTicketResponse {
        val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        val distributionHouseholdEntity = getLastProcessedDistributionHouseholdEntity(distribution)

        if (distributionHouseholdEntity != null) {
            distributionHouseholdEntity.processed = false
            distributionHouseholdRepository.save(distributionHouseholdEntity)
            logger.info(
                "Reopened ticket ${distributionHouseholdEntity.ticketNumber} " +
                    "(${ticketHolderForLog(distributionHouseholdEntity)}, distribution: ID ${distribution.id})",
            )
        }

        return mapToTicketScreenTicket(getCurrentTicketNumber(), distribution)
    }

    /**
     * [costContributionPaidAmount] records a partial payment: what the household paid when it could
     * only pay part of the cost contribution. It is only valid together with
     * `costContributionPaid = false`, since the ticket still counts as unpaid - only the shortfall is
     * charged when the distribution closes.
     */
    @Transactional
    fun closeCurrentTicketAndGetNext(
        costContributionPaid: Boolean?,
        costContributionPaidAmount: BigDecimal? = null,
    ): TicketScreenTicketResponse {
        if (costContributionPaidAmount != null && costContributionPaid != false) {
            throw BusinessRuleException("Ein Teilbetrag kann nur bei einem nicht (vollständig) bezahlten Unkostenbeitrag erfasst werden!")
        }
        val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        val distributionHouseholdEntity = getFirstUnprocessedDistributionHouseholdEntity(distribution)

        if (distributionHouseholdEntity != null) {
            // null = no new paid/unpaid decision - a ticket reopened via reopenAndGetPreviousTicket
            // keeps the decision recorded when it was originally processed.
            if (costContributionPaid != null) {
                // A goodwill package owes no cost contribution and has no household a shortfall could
                // be charged to, so it is never recorded as (partly) unpaid.
                val owesNothing = distributionHouseholdEntity.goodwill
                distributionHouseholdEntity.costContributionPaid = owesNothing || costContributionPaid
                distributionHouseholdEntity.costContributionPaidAmount = if (owesNothing) null else costContributionPaidAmount
                distributionHouseholdEntity.skipped = false
            }
            distributionHouseholdEntity.processed = true
            distributionHouseholdRepository.save(distributionHouseholdEntity)

            val nextTicket = getCurrentTicketNumber()
            logger.info(
                "Processed ticket ${distributionHouseholdEntity.ticketNumber} " +
                    "(${ticketHolderForLog(distributionHouseholdEntity)}, distribution: ID ${distribution.id}), " +
                    "next one: ${nextTicket?.ticketNumber}",
            )

            // A ticket having been *processed* is the first point at which food has demonstrably
            // been handed to someone. Deliberately not "a ticket was shown on the screen": the
            // current ticket can be (re-)shown - possibly hours early, with the monitor still
            // switched off - without any food having changed hands. See DistributionPhaseEvents.
            if (distributionRepository.markFoodHandoutStarted(distribution.id!!, LocalDateTime.now()) == 1) {
                eventPublisher.publishEvent(FoodHandoutStartedEvent(distribution.id!!))
            }

            // Nothing left to call means every household that checked in has been served - see
            // DistributionPhaseEvents.
            if (nextTicket == null &&
                distributionRepository.markTicketsCompleted(distribution.id!!, LocalDateTime.now()) == 1
            ) {
                eventPublisher.publishEvent(
                    AllTicketsProcessedEvent(
                        distributionId = distribution.id!!,
                        ticketCount = distributionHouseholdRepository.countAllByDistributionId(distribution.id!!),
                    ),
                )
            }

            return mapToTicketScreenTicket(nextTicket, distribution)
        }
        return mapToTicketScreenTicket(null, distribution)
    }

    /**
     * Closes the current ticket without serving it - its household wasn't there. Like
     * [closeCurrentTicketAndGetNext], but without a paid/unpaid decision: the ticket is recorded as
     * paid, so [at.wrk.tafel.admin.backend.modules.distribution.internal.statistic.MissingCostContributionService]
     * charges nothing for it. "Ticket zurück" ([reopenAndGetPreviousTicket]) reopens it like any other.
     */
    @Transactional
    fun skipCurrentTicketAndGetNext(): TicketScreenTicketResponse {
        val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        val distributionHouseholdEntity = getFirstUnprocessedDistributionHouseholdEntity(distribution)
            ?: return mapToTicketScreenTicket(null, distribution)

        distributionHouseholdEntity.skipped = true
        distributionHouseholdEntity.costContributionPaid = true
        distributionHouseholdEntity.costContributionPaidAmount = null
        // Through the same path as a served ticket, so the phase events and the queue counts treat a
        // skipped ticket exactly like one that was processed.
        return closeCurrentTicketAndGetNext(costContributionPaid = null)
    }

    /**
     * The household holding [ticketNumber] in the current distribution - for a customer who shows up
     * with nothing but their ticket. `null` when the ticket is a goodwill package, which has no
     * household to show.
     */
    @Transactional(readOnly = true)
    fun getHouseholdIdForTicketNumber(ticketNumber: Int): Long? {
        val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        val entry = distributionHouseholdRepository.findByDistributionIdAndTicketNumber(distribution.id!!, ticketNumber)
            ?: throw NotFoundException("Ticket $ticketNumber wurde in der laufenden Ausgabe nicht vergeben!")
        return entry.household?.householdId
    }

    /**
     * [distribution] is passed in separately (rather than read off [distributionHouseholdEntity])
     * because the queue counts below must still be available when nothing is currently being
     * called - e.g. every household already served, or the "no active distribution" case where
     * both are null.
     */
    private fun mapToTicketScreenTicket(
        distributionHouseholdEntity: DistributionHouseholdEntity?,
        distribution: DistributionEntity?,
    ) = TicketScreenTicketResponse(
        ticketNumber = distributionHouseholdEntity?.ticketNumber,
        householdId = distributionHouseholdEntity?.household?.householdId,
        householdName = distributionHouseholdEntity?.household?.mainPerson?.let { "${it.firstname} ${it.lastname}" },
        pendingCostContribution = distributionHouseholdEntity?.household?.pendingCostContribution,
        goodwill = distributionHouseholdEntity?.goodwill == true,
        goodwillPersonCount = distributionHouseholdEntity?.goodwillPersonCount,
        processedTicketsCount = distribution?.let { distributionHouseholdRepository.countByDistributionIdAndProcessedTrue(it.id!!) },
        totalTicketsCount = distribution?.let { distributionHouseholdRepository.countAllByDistributionId(it.id!!) },
    )

    /**
     * Idempotent: a household without an unprocessed ticket is already in the state the caller asks
     * for, so that is no error. That covers a repeated request, too - a double click or a held Enter
     * key on the check-in screen sends several at once, and only the one whose delete matched the
     * row does anything below.
     */
    @Transactional
    fun deleteCurrentTicket(householdId: Long) {
        val distribution = getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        val distributionHouseholdEntity = getFirstUnprocessedDistributionHouseholdEntity(distribution, householdId)

        distributionHouseholdEntity?.takeIf { distributionHouseholdRepository.deleteUnprocessed(it.id!!) == 1 }?.let {
            logger.info(
                "Deleted ticket ${it.ticketNumber} " +
                    "(${ticketHolderForLog(it)}, distribution: ID ${distribution.id})",
            )

            markTicketsCompletedIfNoneLeft(distribution)
        }
    }

    @Transactional(readOnly = true)
    fun validateClose(): DistributionCloseResponse {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val currentDistribution = distributionRepository.getCurrentDistribution()
        if (currentDistribution == null) {
            errors.add("Ausgabe nicht gestartet!")
        } else {
            if (currentDistribution.statistic == null || currentDistribution.statistic?.isEmpty() == true) {
                errors.add("Statistik-Daten fehlen!")
            }

            val incompleteRoutes = currentDistribution.foodCollections.filter {
                it.driver == null || it.coDriver == null || it.car == null || it.kmStart == null || it.kmEnd == null || it.items == null || it.items!!.isEmpty()
            }
            if (incompleteRoutes.isNotEmpty()) {
                errors.add("Die Route(n) ${incompleteRoutes.joinToString(", ") { it.route.name }} sind unvollständig!")
            }

            return if (errors.isNotEmpty()) {
                DistributionCloseResponse(
                    errors = errors,
                    warnings = emptyList(),
                )
            } else {
                // Warnings
                // a disabled route isn't driven anymore, so not recording it is not a problem
                val routes: List<RouteEntity> = routeRepository.findByEnabledIsTrue()
                val recordedRouteIds = currentDistribution.foodCollections.map { it.route.id }
                val missingRoutes = routes.filterNot { recordedRouteIds.contains(it.id) }
                if (missingRoutes.isNotEmpty()) {
                    warnings.add("Die Route(n) ${missingRoutes.joinToString(", ") { it.name }} wurden nicht erfasst!")
                }

                DistributionCloseResponse(
                    errors = emptyList(),
                    warnings = warnings,
                )
            }
        }

        return DistributionCloseResponse(
            errors = errors,
            warnings = warnings,
        )
    }

    fun closeDistribution(): DistributionEntity {
        var result: DistributionEntity? = null

        val acquired = advisoryLockService.tryWithLock(AdvisoryLockKey.CLOSE_DISTRIBUTION) {
            val authenticatedUser = SecurityContextHolder.getContext().authentication as? TafelAuthentication

            // Use REQUIRES_NEW to ensure endedAt is committed before async post-processor runs
            val requiresNewTemplate = TransactionTemplate(transactionTemplate.transactionManager!!).apply {
                propagationBehavior = Propagation.REQUIRES_NEW.value()
            }

            val currentDistribution = requiresNewTemplate.execute {
                // The interceptor's @TafelActiveDistributionRequired check runs before this lock is
                // acquired, so a second close request can still reach here after a first one already
                // committed - getCurrentDistribution() is then null. A ConflictException here surfaces
                // as 409 instead of the NPE an unguarded `!!` would produce.
                val currentDistribution = distributionRepository.getCurrentDistribution()
                    ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)
                currentDistribution.endedAt = LocalDateTime.now()
                currentDistribution.endedByUser =
                    authenticatedUser?.let { userRepository.findByUsername(authenticatedUser.username!!) }
                        ?: currentDistribution.startedByUser

                distributionRepository.save(currentDistribution)
            }

            val startDateFormatted = currentDistribution.startedAt.format(DateTimeFormatter.ISO_DATE_TIME)
            val endDateFormatted = currentDistribution.endedAt?.format(DateTimeFormatter.ISO_DATE_TIME)
            logger.info(
                "Closed distribution: ID ${currentDistribution.id} (started at: $startDateFormatted, ended at: $endDateFormatted)",
            )

            try {
                eventPublisher.publishEvent(DistributionEndedEvent(currentDistribution.id!!))
            } catch (e: Exception) {
                logger.error("Publishing DistributionEndedEvent failed", e)
                throw e
            }
            result = currentDistribution
        }

        if (!acquired) {
            throw ConflictException("Die Ausgabe wird gerade geschlossen. Bitte kurz warten und im Anschluss die Seite neu laden.")
        }

        return result!!
    }

    private fun mapDistribution(distribution: DistributionEntity): DistributionItem = DistributionItem(
        id = distribution.id!!,
        startedAt = distribution.startedAt,
        endedAt = distribution.endedAt,
    )

    private fun getLastProcessedDistributionHouseholdEntity(distribution: DistributionEntity): DistributionHouseholdEntity? = distributionHouseholdRepository.findFirstByDistributionIdAndProcessedTrueOrderByTicketNumberDesc(distribution.id!!)

    private fun getFirstUnprocessedDistributionHouseholdEntity(
        distribution: DistributionEntity,
        householdId: Long? = null,
    ): DistributionHouseholdEntity? = if (householdId == null) {
        distributionHouseholdRepository.findFirstByDistributionIdAndProcessedFalseOrderByTicketNumberAsc(distribution.id!!)
    } else {
        distributionHouseholdRepository.findByDistributionIdAndHouseholdHouseholdId(distribution.id!!, householdId)?.takeUnless { it.processed }
    }

    /**
     * [referenceDate] is the distribution's own day rather than today, so a list regenerated for a
     * past distribution still counts the infants it had on the day.
     */
    private fun mapHouseholdsForPdf(
        households: List<DistributionHouseholdEntity>,
        referenceDate: LocalDate,
    ): List<HouseholdListItem> = households.map { distributionHouseholdEntity ->
        val household = distributionHouseholdEntity.household
            ?: return@map HouseholdListItem(
                ticketNumber = distributionHouseholdEntity.ticketNumber,
                householdId = null,
                goodwill = true,
                countPersons = distributionHouseholdEntity.goodwillPersonCount ?: 1,
                countInfants = distributionHouseholdEntity.goodwillInfantCount ?: 0,
            )
        val countPersons = household.additionalPersons()
            .filterNot { it.excludeFromHousehold }
            .size + 1
        val countInfants = household.additionalPersons()
            .filterNot { it.excludeFromHousehold }
            .count { it.birthDate != null && Period.between(it.birthDate, referenceDate).years < 3 }

        HouseholdListItem(
            ticketNumber = distributionHouseholdEntity.ticketNumber,
            householdId = household.householdId,
            countPersons = countPersons,
            countInfants = countInfants,
        )
    }

    @Transactional
    fun updateDistributionStatisticData(
        employeeCount: Int,
        selectedShelterIds: List<Long>,
    ) {
        val currentDistribution = distributionRepository.getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        val currentStatistic = currentDistribution.statistic
        if (currentStatistic == null) {
            throw BusinessRuleException("Statistik-Daten nicht vorhanden!")
        } else {
            currentStatistic.employeeCount = employeeCount

            val selectedShelters = shelterRepository.findAllById(selectedShelterIds).toList()
            // Mutate the existing collection in place - reassigning `shelters` to a brand-new list
            // detaches Hibernate's live PersistentBag from the field, and orphanRemoval = true then
            // fails the flush with "collection ... was no longer referenced", surfacing to the
            // caller as an UnexpectedRollbackException once this whole method runs inside one
            // transaction/session (issue #3602's @Transactional addition exposed this).
            currentStatistic.shelters.clear()
            currentStatistic.shelters.addAll(
                selectedShelters.map {
                    DistributionStatisticShelterEntity(
                        statistic = currentStatistic,
                        name = it.name,
                        addressStreet = it.addressStreet,
                        addressHouseNumber = it.addressHouseNumber,
                        addressPostalCode = it.addressPostalCode,
                        addressCity = it.addressCity,
                        personsCount = it.personsCount,
                        sortOrder = it.sortOrder,
                    ).apply {
                        createdAt = LocalDateTime.now()
                        updatedAt = LocalDateTime.now()
                        addressStairway = it.addressStairway
                        addressDoor = it.addressDoor
                    }
                },
            )

            distributionRepository.save(currentDistribution)
        }
    }

    @Transactional
    fun updateDistributionNoteData(notes: String) {
        val currentDistribution = distributionRepository.getCurrentDistribution() ?: throw ConflictException(ALREADY_CLOSED_MESSAGE)

        currentDistribution.notes = notes.trim().ifBlank { null }

        distributionRepository.save(currentDistribution)
    }

    /**
     * Deliberately *not* `@Transactional`: `reporting`'s listener runs synchronously on this thread and
     * opens a read-write transaction per mail to queue it (see `DistributionClosedEventListener`). A
     * transaction here would be the one those participate in - and a read-only one, as this method only
     * reads its own data, would make every mail fail on `mail_outbox`'s sequence. Nothing here needs a
     * transaction of its own anyway: `endedAt` is a plain column on the entity just fetched, not a lazy
     * association. Same shape as the automatic path, where `DistributionEndedEventListener` publishes
     * the event after its transaction has committed.
     */
    fun sendMails(distributionId: Long) {
        val distribution = distributionRepository.findByIdOrNull(distributionId)
            ?: throw NotFoundException("Ausgabe nicht gefunden!")

        if (distribution.endedAt == null) {
            throw ConflictException("Ausgabe ist noch nicht beendet!")
        }

        try {
            eventPublisher.publishEvent(DistributionClosedEvent(distributionId, resend = true))
        } catch (e: Exception) {
            logger.error("Publishing DistributionClosedEvent failed", e)
            throw e
        }
    }
}
