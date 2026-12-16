package at.wrk.tafel.admin.backend.database.model.distribution

import java.time.LocalDate
import java.time.LocalDateTime

/** One earlier goodwill package found by [DistributionHouseholdRepository.findGoodwillPackagesOfRecipient]. */
interface GoodwillPackageMatchRow {
    val distributionStartedAt: LocalDateTime
    val ticketNumber: Int
    val firstname: String?
    val lastname: String?
    val birthDate: LocalDate?
    val personCount: Int?

    /** The name is the same as the one looked up (case and word order aside), not only similar. */
    val exactName: Boolean

    /** The birth date is the same as the one looked up. */
    val sameBirthDate: Boolean?
}
