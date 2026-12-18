package at.wrk.tafel.admin.backend.modules.distribution.internal

import at.wrk.tafel.admin.backend.common.retention.RetentionRunAlertEvent
import at.wrk.tafel.admin.backend.common.retention.RetentionRunAlertReason
import at.wrk.tafel.admin.backend.config.properties.TafelAdminProperties
import at.wrk.tafel.admin.backend.database.model.distribution.DistributionHouseholdRepository
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDateTime

/**
 * Forgets who received a goodwill package ("Kulanzpaket") once its distribution is older than
 * `tafeladmin.goodwillDeletion.retentionTime` (1 year by default). The name and birth date are only
 * kept so check-in can tell whether someone already got a package before; the package itself stays,
 * with its person counts, since the statistics are built from it.
 *
 * Runs once a night at 06:45, after `EmployeeRetentionService` (06:30). It is a single bulk update, so
 * there is nothing to claim or coordinate: a second instance at the same moment finds nothing left. A
 * run that throws publishes `RetentionRunAlertEvent` like the other retention jobs (GDPR gap G19);
 * there is no ceiling, since clearing a name loses nothing the statistics need.
 */
@Service
class GoodwillRecipientRetentionService(
    private val distributionHouseholdRepository: DistributionHouseholdRepository,
    private val properties: TafelAdminProperties,
    private val clock: Clock,
    private val eventPublisher: ApplicationEventPublisher,
) {

    companion object {
        private val logger = LoggerFactory.getLogger(GoodwillRecipientRetentionService::class.java)
        private const val JOB_NAME = "Kulanzpaket-Bereinigung"
    }

    @Scheduled(cron = "\${tafeladmin.goodwillDeletion.cleanupCron:0 45 6 * * *}")
    @Transactional
    fun clearExpiredRecipients() {
        if (!properties.goodwillDeletion.enabled) {
            logger.debug("Goodwill recipient retention is disabled - keeping every name regardless of age")
            return
        }

        val retentionTime = properties.goodwillDeletion.retentionTime
        if (retentionTime.isZero || retentionTime.isNegative) {
            logger.debug("Goodwill recipient retention is disabled (retentionTime={}) - keeping every name", retentionTime)
            return
        }

        try {
            val cutoff = LocalDateTime.now(clock).minus(retentionTime)
            val cleared = distributionHouseholdRepository.clearGoodwillRecipientsOfDistributionsStartedBefore(cutoff)
            if (cleared > 0) {
                logger.info(
                    "Cleared the recipient of {} goodwill package(s) of distributions started before {} ({} retention)",
                    cleared,
                    cutoff,
                    retentionTime,
                )
            }
        } catch (e: Exception) {
            logger.error("Goodwill recipient retention run failed", e)
            eventPublisher.publishEvent(
                RetentionRunAlertEvent(
                    jobName = JOB_NAME,
                    reason = RetentionRunAlertReason.FAILED,
                    detail = "${e.javaClass.simpleName}: ${e.message}",
                ),
            )
            throw e
        }
    }
}
