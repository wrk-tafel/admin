package at.wrk.tafel.admin.backend.modules.distribution.internal.ticket

import at.wrk.tafel.admin.backend.common.ExcludeFromTestCoverage
import at.wrk.tafel.admin.backend.common.api.TafelActiveDistributionRequired
import at.wrk.tafel.admin.backend.database.common.sseoutbox.SseOutboxService
import at.wrk.tafel.admin.backend.modules.distribution.internal.DistributionService
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.math.BigDecimal

@RestController
@RequestMapping("/api/distributions/ticket-screen")
class DistributionTicketScreenController(
    private val service: DistributionService,
    private val sseOutboxService: SseOutboxService,
) {

    companion object {
        const val TICKET_SCREEN_SHOW_VALUE_NOTIFICATION_NAME = "ticket_screen_show_value"
        const val TICKET_SCREEN_TITLE = "Ticket"

        /** What the monitor shows for a goodwill package, which has no ticket number to call. */
        const val TICKET_SCREEN_GOODWILL_VALUE = "Kulanzpaket"

        fun monitorValue(ticketNumber: Int?, goodwill: Boolean): String? = if (goodwill) TICKET_SCREEN_GOODWILL_VALUE else ticketNumber?.toString()
    }

    @PostMapping("/show-text")
    @PreAuthorize("hasAuthority('CHECKIN')")
    fun showText(@Valid @RequestBody request: TicketScreenShowTextRequest) {
        saveToOutbox(text = request.text, value = request.value)
    }

    /**
     * Read-only counterpart of [showCurrentTicket]: the current ticket and queue counts without
     * putting anything on the monitor - the control screen loads its panels with this, so merely
     * (re)opening that page never overwrites what the monitor is showing (e.g. a start time).
     */
    @GetMapping("/current")
    @PreAuthorize("hasAuthority('CHECKIN')")
    fun getCurrentTicket(): TicketScreenTicketResponse = service.getCurrentTicketScreenTicket()

    @PostMapping("/show-current")
    @PreAuthorize("hasAuthority('CHECKIN')")
    fun showCurrentTicket(): TicketScreenTicketResponse {
        val response = service.getCurrentTicketScreenTicket()

        saveToOutbox(text = TICKET_SCREEN_TITLE, value = monitorValue(response.ticketNumber, response.goodwill))
        return response
    }

    @PostMapping("/show-previous")
    @TafelActiveDistributionRequired
    @PreAuthorize("hasAuthority('CHECKIN')")
    fun showPreviousTicket(): TicketScreenTicketResponse {
        val response = service.reopenAndGetPreviousTicket()

        saveToOutbox(text = TICKET_SCREEN_TITLE, value = monitorValue(response.ticketNumber, response.goodwill))
        return response
    }

    @PostMapping("/show-next")
    @TafelActiveDistributionRequired
    @PreAuthorize("hasAuthority('CHECKIN')")
    fun showNextTicket(@Valid @RequestBody request: TicketScreenShowNextTicketRequest): TicketScreenTicketResponse {
        val response = service.closeCurrentTicketAndGetNext(request.costContributionPaid, request.costContributionPaidAmount)

        saveToOutbox(text = TICKET_SCREEN_TITLE, value = monitorValue(response.ticketNumber, response.goodwill))
        return response
    }

    /** Closes the current ticket without serving it - see [DistributionService.skipCurrentTicketAndGetNext]. */
    @PostMapping("/skip")
    @TafelActiveDistributionRequired
    @PreAuthorize("hasAuthority('CHECKIN')")
    fun skipTicket(): TicketScreenTicketResponse {
        val response = service.skipCurrentTicketAndGetNext()

        saveToOutbox(text = TICKET_SCREEN_TITLE, value = monitorValue(response.ticketNumber, response.goodwill))
        return response
    }

    private fun saveToOutbox(text: String, value: String?) {
        sseOutboxService.saveOutboxEntry(
            TICKET_SCREEN_SHOW_VALUE_NOTIFICATION_NAME,
            TicketScreenShowTextRequest(
                text = text,
                value = value,
            ),
        )
    }
}

@ExcludeFromTestCoverage
data class TicketScreenShowTextRequest(
    @field:NotBlank
    val text: String,
    val value: String?,
)

@ExcludeFromTestCoverage
data class TicketScreenShowNextTicketRequest(
    /**
     * The operator's paid/unpaid decision for the ticket being closed. `null` means "keep whatever
     * is already recorded" - used by the forward arrow to re-close a ticket that was reopened via
     * show-previous without overwriting the decision made when it was originally processed.
     */
    val costContributionPaid: Boolean?,
    /**
     * The amount actually paid when the household could only pay part of the cost contribution -
     * only together with `costContributionPaid = false`. Null for a fully paid or fully unpaid ticket.
     */
    @field:Positive
    val costContributionPaidAmount: BigDecimal? = null,
)

@ExcludeFromTestCoverage
data class TicketScreenTicketResponse(
    /** `null` when nothing is left to call - or for a goodwill package, see [goodwill]. */
    val ticketNumber: Int?,
    val householdId: Long?,
    val pendingCostContribution: BigDecimal?,
    val householdName: String? = null,
    val processedTicketsCount: Int? = null,
    val totalTicketsCount: Int? = null,
    /** A goodwill package ("Kulanzpaket") - no household and no ticket number behind it, so [householdId] and [ticketNumber] are `null`. */
    val goodwill: Boolean = false,
    val goodwillPersonCount: Int? = null,
)
