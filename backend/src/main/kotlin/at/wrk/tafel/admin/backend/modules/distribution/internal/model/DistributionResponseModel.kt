package at.wrk.tafel.admin.backend.modules.distribution.internal.model

import at.wrk.tafel.admin.backend.common.ExcludeFromTestCoverage
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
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
 * A goodwill package ("Kulanzpaket") - a ticket for persons who are not a registered household. It gets
 * no ticket number: goodwill packages are called after every numbered ticket. The recipient's name and birth date are recorded so a later check-in can tell whether they
 * already got one.
 */
@ExcludeFromTestCoverage
data class GoodwillTicketRequest(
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
    @field:NotNull
    @field:PastOrPresent
    val birthDate: LocalDate?,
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
    @field:NotNull
    @field:PastOrPresent
    val birthDate: LocalDate?,
)

@ExcludeFromTestCoverage
data class GoodwillRecipientHistoryResponse(
    /** Newest first. */
    val items: List<GoodwillPackageItem>,
    /** Registered persons who may be the same person - they should get a normal check-in instead. */
    val customers: List<GoodwillCustomerMatchItem> = emptyList(),
)

/** A registered person who may be the recipient of a goodwill package. */
@ExcludeFromTestCoverage
data class GoodwillCustomerMatchItem(
    /** The customer number (business household number) to check in with. */
    val customerId: Long,
    val firstname: String?,
    val lastname: String?,
    val birthDate: LocalDate?,
    /** Whether the person is the household's main person, rather than a further member of it. */
    val mainPerson: Boolean,
    val validUntil: LocalDate,
    val locked: Boolean,
    val match: GoodwillPackageMatch,
)

@ExcludeFromTestCoverage
data class GoodwillPackageItem(
    /** The day the distribution was started. */
    val distributionDate: LocalDate,
    val firstname: String?,
    val lastname: String?,
    val birthDate: LocalDate?,
    val personCount: Int,
    /** How it matched - see `DistributionHouseholdRepository.findGoodwillPackagesOfRecipient`. */
    val match: GoodwillPackageMatch,
)

enum class GoodwillPackageMatch {
    /** Same name and birth date. */
    SAME,

    /** Same birth date, similar name - a typo, another spelling, or first and last name swapped. */
    SIMILAR_NAME,

    /** Same name, another birth date - perhaps a typo in the date. */
    OTHER_BIRTH_DATE,
}

@ExcludeFromTestCoverage
data class TicketNumberResponse(
    val ticketNumber: Int?,
)

@ExcludeFromTestCoverage
data class TicketHouseholdResponse(
    val ticketNumber: Int,
    val householdId: Long,
)

/** A goodwill package just handed out - its [id] is what takes it back again, since it has no ticket number. */
@ExcludeFromTestCoverage
data class GoodwillTicketResponse(
    val id: Long,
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

/** The "Kulanzpakete" list: an optional name to search for, and the page. */
@ExcludeFromTestCoverage
data class GoodwillPackageSearchRequest(
    @field:Size(max = 200)
    val searchInput: String? = null,
    val page: Int? = null,
    val pageSize: Int? = null,
)

/** One goodwill package in the "Kulanzpakete" list. */
@ExcludeFromTestCoverage
data class GoodwillPackageListItem(
    /** The day the distribution was started. */
    val distributionDate: LocalDate,
    /** `null` once the retention job cleared the recipient - likewise [lastname] and [birthDate]. */
    val firstname: String?,
    val lastname: String?,
    val birthDate: LocalDate?,
    val personCount: Int,
    val infantCount: Int,
)
