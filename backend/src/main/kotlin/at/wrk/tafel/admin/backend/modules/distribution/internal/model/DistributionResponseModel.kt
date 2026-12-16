package at.wrk.tafel.admin.backend.modules.distribution.internal.model

import at.wrk.tafel.admin.backend.common.ExcludeFromTestCoverage
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.PastOrPresent
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.time.LocalDateTime

@ExcludeFromTestCoverage
data class DistributionListResponse(
    val items: List<DistributionItem>,
)

@ExcludeFromTestCoverage
data class DistributionUpdateResponse(
    val distribution: DistributionItem?,
    /**
     * Households registered for [distribution] so far. `null` while none is open, and on the events
     * that announce a start/close: those carry no count, the stream sends it separately as it changes.
     */
    val registeredCustomers: Int? = null,
)

@ExcludeFromTestCoverage
data class DistributionItem(
    val id: Long,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime?,
)

@ExcludeFromTestCoverage
data class AssignHouseholdRequest(
    @field:Positive
    val householdId: Long,
    @field:Positive
    val ticketNumber: Int,
)

/**
 * A goodwill package ("Kulanzpaket") - a ticket for persons who are not a registered household. The
 * recipient's name (and birth date, if known) is recorded so a later check-in can tell whether they
 * already got one.
 */
@ExcludeFromTestCoverage
data class GoodwillTicketRequest(
    @field:Positive
    val ticketNumber: Int,
    @field:Positive
    @field:Max(99)
    val personCount: Int,
    @field:PositiveOrZero
    @field:Max(99)
    val infantCount: Int,
    @field:NotBlank
    @field:Size(max = 100)
    val firstname: String,
    @field:NotBlank
    @field:Size(max = 100)
    val lastname: String,
    @field:PastOrPresent
    val birthDate: LocalDate? = null,
)

/** Who to look up earlier goodwill packages for - sent as a body so the name stays out of URLs and access logs. */
@ExcludeFromTestCoverage
data class GoodwillRecipientSearchRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val firstname: String,
    @field:NotBlank
    @field:Size(max = 100)
    val lastname: String,
    @field:PastOrPresent
    val birthDate: LocalDate? = null,
)

@ExcludeFromTestCoverage
data class GoodwillRecipientHistoryResponse(
    /** Newest first. */
    val items: List<GoodwillPackageItem>,
)

@ExcludeFromTestCoverage
data class GoodwillPackageItem(
    /** The day the distribution was started. */
    val distributionDate: LocalDate,
    val ticketNumber: Int,
    val firstname: String?,
    val lastname: String?,
    val birthDate: LocalDate?,
    val personCount: Int,
)

@ExcludeFromTestCoverage
data class TicketNumberResponse(
    val ticketNumber: Int?,
)

@ExcludeFromTestCoverage
data class TicketHouseholdResponse(
    val ticketNumber: Int,
    /** `null` for a goodwill package ("Kulanzpaket"), which belongs to no household. */
    val householdId: Long?,
    val goodwill: Boolean = false,
)

@ExcludeFromTestCoverage
data class DistributionStatisticRequest(
    @field:Positive
    val employeeCount: Int,
    val selectedShelterIds: List<Long>,
)

@ExcludeFromTestCoverage
data class DistributionNoteRequest(
    val notes: String,
)

@ExcludeFromTestCoverage
data class DistributionCloseResponse(
    val errors: List<String>,
    val warnings: List<String>,
) {
    fun isInvalid(): Boolean = errors.isNotEmpty() || warnings.isNotEmpty()
    fun hasOnlyWarnings(): Boolean = errors.isEmpty() && warnings.isNotEmpty()
}
