package at.wrk.tafel.admin.backend.database.model.distribution

import at.wrk.tafel.admin.backend.database.model.household.HouseholdEntity
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.time.LocalDateTime

interface DistributionHouseholdRepository : JpaRepository<DistributionHouseholdEntity, Long> {

    fun countAllByDistributionId(distributionId: Long): Int

    fun findByDistributionId(distributionId: Long): List<DistributionHouseholdEntity>

    /**
     * The single-ticket reads and counts below are what the check-in desks, the ticket screen and the
     * dashboard ask for all day. They exist so those requests don't load `DistributionEntity.households`,
     * whose cost grows with the size of the day - that list is for the closing statistics, which do
     * need all of it.
     */
    fun findByDistributionIdAndTicketNumber(distributionId: Long, ticketNumber: Int): DistributionHouseholdEntity?

    /** @param householdId the business number (`HouseholdEntity.householdId`), not the primary key. */
    fun findByDistributionIdAndHouseholdHouseholdId(distributionId: Long, householdId: Long): DistributionHouseholdEntity?

    /**
     * The ticket to call next: the lowest unprocessed ticket number, and once those are through the
     * goodwill packages (no ticket number) in the order they were handed out.
     */
    @Query(
        """
            select dh from DistributionHousehold dh
            where dh.distribution.id = :distributionId and dh.processed = false
            order by dh.ticketNumber asc nulls last, dh.id asc
            limit 1
        """,
    )
    fun findNextUnprocessed(@Param("distributionId") distributionId: Long): DistributionHouseholdEntity?

    /** The reverse of [findNextUnprocessed] over the processed tickets - what "Ticket zurück" reopens. */
    @Query(
        """
            select dh from DistributionHousehold dh
            where dh.distribution.id = :distributionId and dh.processed = true
            order by dh.ticketNumber desc nulls first, dh.id desc
            limit 1
        """,
    )
    fun findLastProcessed(@Param("distributionId") distributionId: Long): DistributionHouseholdEntity?

    /** @param id the row's primary key - a goodwill package has no ticket number to find it by. */
    fun findByIdAndDistributionId(id: Long, distributionId: Long): DistributionHouseholdEntity?

    fun countByDistributionIdAndProcessedTrue(distributionId: Long): Int

    fun existsByDistributionIdAndProcessedFalse(distributionId: Long): Boolean

    /**
     * The persons of the distribution's households other than their main persons, leaving out the ones
     * excluded from their household - with one per household for the main person, that is the formula
     * `DistributionStatisticService` and the customer-list PDF use for "persons".
     */
    @Query(
        """
            select count(p) from DistributionHousehold dh
            join Person p on p.household = dh.household
            where dh.distribution.id = :distributionId and p.isMainPerson = false and p.excludeFromHousehold = false
        """,
    )
    fun countAdditionalPersons(@Param("distributionId") distributionId: Long): Long

    /**
     * The persons of the distribution's goodwill packages beyond one per package - the counterpart of
     * [countAdditionalPersons] for tickets without a household, so "one per ticket plus these" stays the
     * person count.
     */
    @Query(
        """
            select coalesce(sum(dh.goodwillPersonCount - 1), 0) from DistributionHousehold dh
            where dh.distribution.id = :distributionId and dh.goodwill = true
        """,
    )
    fun countGoodwillAdditionalPersons(@Param("distributionId") distributionId: Long): Long

    /**
     * @param householdEntityIds `households.id` (entity primary keys) - never the business
     * `householdId`. Used by `HouseholdMergeService` to gather every distribution-attendance row of
     * the target and its merge sources in one query, so same-distribution collisions (see
     * `uq_distributions_households`) can be resolved across the whole merge set before any
     * re-pointing happens.
     */
    @Query("select dh from DistributionHousehold dh join fetch dh.distribution where dh.household.id in :householdEntityIds")
    fun findAllByHouseholdEntityIds(@Param("householdEntityIds") householdEntityIds: Collection<Long>): List<DistributionHouseholdEntity>

    /**
     * Re-parents surviving (non-collided) distribution-attendance rows onto [targetHousehold] as
     * part of a household merge. Like `HouseholdNoteRepository.reassignToHousehold`, this entity has
     * no `mappedBy` back-reference on `HouseholdEntity`, so it's invisible to JPA cascade and would
     * otherwise be lost to the DB's `on delete cascade` when the source household is deleted. Callers
     * must have already resolved any `uq_distributions_households` collisions (see
     * `HouseholdMergeService`) - re-pointing a row into a distribution the target already has an
     * entry for would violate that constraint.
     *
     * @param ids `distributions_households.id` values to move.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update DistributionHousehold dh set dh.household = :targetHousehold where dh.id in :ids")
    fun reassignToHousehold(
        @Param("targetHousehold") targetHousehold: HouseholdEntity,
        @Param("ids") ids: Collection<Long>,
    ): Int

    /**
     * Deletes the ticket [id] if it is still unprocessed and reports whether it did, for
     * `DistributionService.deleteCurrentTicket`. A bulk delete rather than `delete(entity)` because
     * two requests deleting the same ticket at once both read the row: Postgres makes the second
     * one wait for the first to commit and then deletes nothing, which this reports as `0`, while
     * an entity delete would only find out at flush time and fail the whole transaction.
     */
    @Modifying
    @Query("delete from DistributionHousehold dh where dh.id = :id and dh.processed = false")
    fun deleteUnprocessed(@Param("id") id: Long): Int

    /**
     * Earlier goodwill packages of one recipient, newest first - check-in asks before handing out
     * another one. A package matches when, on `household_duplicate_name_key` (first and last name,
     * lower-cased, words sorted - the key the household duplicate check uses):
     * - the birth date is the same and the name is similar - same `soundex`, Levenshtein distance
     *   below 4, the "same person" rule of `HouseholdDuplicationService` - which catches a typo or a
     *   different spelling of the name, or first and last name swapped; or
     * - the name key is the same and the birth date differs - which catches a typo in the date.
     * [GoodwillPackageMatchRow.exactName]/[GoodwillPackageMatchRow.sameBirthDate] say which one it
     * was. Only rows whose name the retention job hasn't cleared yet can match. Native, since
     * `soundex`/`levenshtein` have no JPQL equivalent; every parameter is cast, see
     * `HouseholdDuplicationService` for why.
     */
    @Query(
        value = """
            select d.started_at as distributionStartedAt,
                   dh.goodwill_firstname as firstname, dh.goodwill_lastname as lastname,
                   dh.goodwill_birth_date as birthDate, dh.goodwill_person_count as personCount,
                   household_duplicate_name_key(dh.goodwill_firstname, dh.goodwill_lastname)
                       = household_duplicate_name_key(cast(:firstname as text), cast(:lastname as text)) as exactName,
                   dh.goodwill_birth_date = cast(:birthDate as date) as sameBirthDate
            from distributions_households dh
                     join distributions d on d.id = dh.distribution_id
            where dh.goodwill = true
              and dh.goodwill_lastname is not null
              and (
                  (dh.goodwill_birth_date = cast(:birthDate as date)
                      and soundex(household_duplicate_name_key(dh.goodwill_firstname, dh.goodwill_lastname))
                          = soundex(household_duplicate_name_key(cast(:firstname as text), cast(:lastname as text)))
                      and levenshtein(
                              household_duplicate_name_key(dh.goodwill_firstname, dh.goodwill_lastname),
                              household_duplicate_name_key(cast(:firstname as text), cast(:lastname as text))
                          ) < 4)
                  or household_duplicate_name_key(dh.goodwill_firstname, dh.goodwill_lastname)
                      = household_duplicate_name_key(cast(:firstname as text), cast(:lastname as text))
              )
            order by d.started_at desc, dh.id desc
        """,
        nativeQuery = true,
    )
    fun findGoodwillPackagesOfRecipient(
        @Param("firstname") firstname: String,
        @Param("lastname") lastname: String,
        @Param("birthDate") birthDate: LocalDate,
    ): List<GoodwillPackageMatchRow>

    /**
     * Every goodwill package, newest distribution first - the "Kulanzpakete" list under
     * "Auswertungen". [searchInput] narrows it to packages whose recipient's name contains it, both
     * sides folded by `fold_search_text` like every other search (ADR-0071); `null` lists them all,
     * including the ones whose name the retention job has cleared already.
     */
    @Query(
        value = LIST_GOODWILL_PACKAGES_SELECT + LIST_GOODWILL_PACKAGES_WHERE +
            " order by d.started_at desc, dh.id asc",
        countQuery = "select count(*) from distributions_households dh join distributions d on d.id = dh.distribution_id " +
            LIST_GOODWILL_PACKAGES_WHERE,
        nativeQuery = true,
    )
    fun findGoodwillPackages(@Param("searchInput") searchInput: String?, pageable: Pageable): Page<GoodwillPackageListRow>

    /**
     * Forgets who received the goodwill packages of every distribution started before [cutoff] -
     * the packages themselves stay, with their person counts, for the statistics. Returns how many
     * were cleared. See `GoodwillRecipientRetentionService`.
     */
    @Modifying
    @Query(
        value = """
            update distributions_households dh
            set goodwill_firstname = null, goodwill_lastname = null, goodwill_birth_date = null
            from distributions d
            where d.id = dh.distribution_id
              and dh.goodwill = true
              and d.started_at < :cutoff
              and (dh.goodwill_firstname is not null or dh.goodwill_lastname is not null or dh.goodwill_birth_date is not null)
        """,
        nativeQuery = true,
    )
    fun clearGoodwillRecipientsOfDistributionsStartedBefore(@Param("cutoff") cutoff: LocalDateTime): Int

    companion object {
        const val LIST_GOODWILL_PACKAGES_SELECT = """
            select d.started_at as distributionStartedAt,
                   dh.goodwill_firstname as firstname, dh.goodwill_lastname as lastname,
                   dh.goodwill_birth_date as birthDate, dh.goodwill_person_count as personCount,
                   dh.goodwill_infant_count as infantCount
            from distributions_households dh
                     join distributions d on d.id = dh.distribution_id
        """

        const val LIST_GOODWILL_PACKAGES_WHERE = """
            where dh.goodwill = true
              and (cast(:searchInput as text) is null
                  or fold_search_text(concat(dh.goodwill_firstname, ' ', dh.goodwill_lastname))
                      like '%' || fold_search_text(cast(:searchInput as text)) || '%')
        """
    }
}
