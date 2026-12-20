package at.wrk.tafel.admin.backend.database.model.distribution

import at.wrk.tafel.admin.backend.common.ExcludeFromTestCoverage
import at.wrk.tafel.admin.backend.database.model.base.BaseChangeTrackingEntity
import at.wrk.tafel.admin.backend.database.model.household.HouseholdEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDate

/**
 * One ticket of a distribution. Usually it belongs to a [household]; a goodwill package
 * ("Kulanzpaket", [goodwill]) belongs to none and records the persons it is for and who received it
 * (`ck_distributions_households_goodwill` enforces exactly one of the two shapes). A goodwill package
 * has no [ticketNumber]: it is called after every numbered ticket, in the order of its [id]
 * (`ck_distributions_households_ticket_number`). The recipient's
 * name is cleared by `GoodwillRecipientRetentionService` once the distribution is old enough, so it is
 * nullable even on a goodwill package.
 */
@Entity(name = "DistributionHousehold")
@Table(name = "distributions_households")
@ExcludeFromTestCoverage
class DistributionHouseholdEntity(
    @ManyToOne
    @JoinColumn(name = "distribution_id", nullable = false)
    var distribution: DistributionEntity,
    @ManyToOne
    @JoinColumn(name = "household_id")
    var household: HouseholdEntity?,
    /** `null` exactly for a goodwill package. */
    @Column(name = "ticket_number")
    var ticketNumber: Int?,
    @Column(name = "processed")
    var processed: Boolean = false,
    @Column(name = "cost_contribution_paid")
    var costContributionPaid: Boolean = true,
    /**
     * What the household paid when it could only pay part of the cost contribution. Only set while
     * [costContributionPaid] is false (null there = nothing paid); closing the distribution then
     * charges only the shortfall, see
     * [at.wrk.tafel.admin.backend.modules.distribution.internal.statistic.MissingCostContributionService].
     */
    @Column(name = "cost_contribution_paid_amount")
    var costContributionPaidAmount: BigDecimal? = null,
    /** Closed without being served - the household wasn't there. Only meaningful while [processed]. */
    @Column(name = "skipped")
    var skipped: Boolean = false,
    @Column(name = "goodwill")
    var goodwill: Boolean = false,
    @Column(name = "goodwill_person_count")
    var goodwillPersonCount: Int? = null,
    @Column(name = "goodwill_infant_count")
    var goodwillInfantCount: Int? = null,
    @Column(name = "goodwill_firstname")
    var goodwillFirstname: String? = null,
    @Column(name = "goodwill_lastname")
    var goodwillLastname: String? = null,
    @Column(name = "goodwill_birth_date")
    var goodwillBirthDate: LocalDate? = null,
) : BaseChangeTrackingEntity()
