package at.wrk.tafel.admin.backend.database.model.distribution

import java.time.LocalDate
import java.time.LocalDateTime

/** One goodwill package of [DistributionHouseholdRepository.findGoodwillPackages]. */
interface GoodwillPackageListRow {
    val distributionStartedAt: LocalDateTime
    val ticketNumber: Int

    /** `null` once the retention job cleared the recipient - likewise [lastname] and [birthDate]. */
    val firstname: String?
    val lastname: String?
    val birthDate: LocalDate?
    val personCount: Int?
    val infantCount: Int?
}
