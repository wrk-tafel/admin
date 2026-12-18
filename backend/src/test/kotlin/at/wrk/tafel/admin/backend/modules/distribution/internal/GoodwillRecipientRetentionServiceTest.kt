package at.wrk.tafel.admin.backend.modules.distribution.internal

import at.wrk.tafel.admin.backend.common.retention.RetentionRunAlertEvent
import at.wrk.tafel.admin.backend.common.retention.RetentionRunAlertReason
import at.wrk.tafel.admin.backend.config.properties.TafelAdminProperties
import at.wrk.tafel.admin.backend.database.model.distribution.DistributionHouseholdRepository
import io.mockk.every
import io.mockk.impl.annotations.RelaxedMockK
import io.mockk.junit5.MockKExtension
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.context.ApplicationEventPublisher
import java.time.Clock
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.time.ZonedDateTime

@ExtendWith(MockKExtension::class)
class GoodwillRecipientRetentionServiceTest {

    @RelaxedMockK
    private lateinit var distributionHouseholdRepository: DistributionHouseholdRepository

    @RelaxedMockK
    private lateinit var eventPublisher: ApplicationEventPublisher

    private lateinit var properties: TafelAdminProperties
    private lateinit var service: GoodwillRecipientRetentionService

    private val clock = Clock.fixed(
        ZonedDateTime.of(2026, 12, 17, 6, 45, 0, 0, ZoneId.systemDefault()).toInstant(),
        ZoneId.systemDefault(),
    )

    @BeforeEach
    fun beforeEach() {
        properties = TafelAdminProperties()
        service = GoodwillRecipientRetentionService(distributionHouseholdRepository, properties, clock, eventPublisher)
    }

    /** The default is a DSGVO decision rather than a tuning knob - worth failing a test if it changes by accident. */
    @Test
    fun `keeps a recipient for one year by default`() {
        service.clearExpiredRecipients()

        val cutoff = slot<LocalDateTime>()
        verify { distributionHouseholdRepository.clearGoodwillRecipientsOfDistributionsStartedBefore(capture(cutoff)) }
        assertThat(cutoff.captured).isEqualTo(LocalDateTime.of(2025, 12, 17, 6, 45))
    }

    @Test
    fun `uses the configured retention window`() {
        properties.goodwillDeletion.retentionTime = Period.ofMonths(6)

        service.clearExpiredRecipients()

        val cutoff = slot<LocalDateTime>()
        verify { distributionHouseholdRepository.clearGoodwillRecipientsOfDistributionsStartedBefore(capture(cutoff)) }
        assertThat(cutoff.captured).isEqualTo(LocalDateTime.of(2026, 6, 17, 6, 45))
    }

    @Test
    fun `does nothing while disabled`() {
        properties.goodwillDeletion.enabled = false

        service.clearExpiredRecipients()

        verify(exactly = 0) { distributionHouseholdRepository.clearGoodwillRecipientsOfDistributionsStartedBefore(any()) }
    }

    @Test
    fun `keeps every name with a zero retention window`() {
        properties.goodwillDeletion.retentionTime = Period.ZERO

        service.clearExpiredRecipients()

        verify(exactly = 0) { distributionHouseholdRepository.clearGoodwillRecipientsOfDistributionsStartedBefore(any()) }
    }

    @Test
    fun `alerts and rethrows when the run fails`() {
        every { distributionHouseholdRepository.clearGoodwillRecipientsOfDistributionsStartedBefore(any()) } throws IllegalStateException("boom")

        assertThrows<IllegalStateException> { service.clearExpiredRecipients() }

        verify {
            eventPublisher.publishEvent(
                RetentionRunAlertEvent(
                    jobName = "Kulanzpaket-Bereinigung",
                    reason = RetentionRunAlertReason.FAILED,
                    detail = "IllegalStateException: boom",
                ),
            )
        }
    }
}
