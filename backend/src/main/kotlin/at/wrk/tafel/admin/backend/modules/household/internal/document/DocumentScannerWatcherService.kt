package at.wrk.tafel.admin.backend.modules.household.internal.document

import at.wrk.tafel.admin.backend.database.common.sseoutbox.SseOutboxService
import net.javacrumbs.shedlock.core.LockConfiguration
import net.javacrumbs.shedlock.core.LockingTaskExecutor
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.io.IOException
import java.io.UncheckedIOException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Keeps the frontend's scanner-folder file picker in sync with the actual folder contents.
 *
 * A real filesystem watcher (`java.nio.file.WatchService`) is unreliable over the NFS/SMB network
 * mounts this folder is expected to be (a NAS share a physical scanner writes to), so this polls
 * the folder on a short, fixed delay instead and only publishes to the SSE outbox
 * ([SseOutboxService]) when the listing actually changed - still genuine server push to the
 * frontend, just polling-based change detection rather than OS-level file events.
 */
@Service
class DocumentScannerWatcherService(
    private val scannerFileService: ScannerFileService,
    private val sseOutboxService: SseOutboxService,
    private val lockingTaskExecutor: LockingTaskExecutor,
) {

    @Volatile
    private var lastPublished: ScannerFileListResponse = ScannerFileListResponse(emptyList())

    @Volatile
    private var folderUnreachable = false

    /**
     * Skipped entirely while the feature is switched off (see `ScannerFileService.isEnabled`), so a
     * deployment without a scanner folder doesn't run a once-per-second no-op forever.
     *
     * One instance at a time walks the share, which is what the lock is for: the listing crosses a
     * network mount, and doing it once per second per instance is the cost worth avoiding. The lock
     * is taken here rather than with `@SchedulerLock` precisely so the feature check comes first -
     * the annotation's advice runs before the method body, so a deployment with no scanner folder
     * would otherwise pay a database round trip every second to lock a job that immediately returns.
     *
     * Taken and released once per tick, which is a constant trickle of writes to one `shedlock` row
     * while the feature is on - deliberately traded for not listing a NAS share N times a second.
     * A follower's attempt matches no row and writes nothing.
     *
     * The lock only ever covers this poll, never [publishIfChanged]'s other caller: an import has
     * just changed the folder and its own UI is waiting to see it, so it publishes whether or not
     * another instance happens to hold the poll.
     *
     * The share is a network mount the application cannot repair, and the next tick tries again on
     * its own, so a listing that fails is logged once as a WARN when the folder becomes unreachable
     * and once at INFO when it is back - not as an ERROR with a stack trace per tick, which is what
     * the scheduler's own error handler would make of it. The frontend is told once that the folder
     * is not available (rather than shown an empty folder that makes the scans look gone), and gets
     * the listing again as soon as the folder can be read.
     */
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
    fun pollForChanges() {
        if (!scannerFileService.isEnabled()) {
            return
        }
        lockingTaskExecutor.executeWithLock(Runnable { pollOnce() }, pollLockConfiguration())
    }

    private fun pollOnce() {
        try {
            publishIfChanged()
        } catch (e: IOException) {
            reportUnreachable(e)
            return
        } catch (e: UncheckedIOException) {
            reportUnreachable(e.cause ?: e)
            return
        }
        if (folderUnreachable) {
            folderUnreachable = false
            logger.info("Scanner folder is reachable again")
        }
    }

    private fun reportUnreachable(e: Exception) {
        if (!folderUnreachable) {
            folderUnreachable = true
            logger.warn("Scanner folder is unreachable, retrying every second: {}", e.toString())
        }
        publish(ScannerFileListResponse(items = emptyList(), available = false))
    }

    /**
     * `lockAtMostFor` is the backstop for an instance that dies mid-poll, or whose listing hangs on
     * an unresponsive mount: a minute later the folder is somebody else's to watch. Nothing is held
     * between ticks - a poll that finishes releases immediately, so the next second's is contested
     * again and the watch moves on its own once an instance stops taking part.
     */
    private fun pollLockConfiguration() = LockConfiguration(
        Instant.now(),
        POLL_LOCK_NAME,
        Duration.ofMinutes(1),
        Duration.ZERO,
    )

    /**
     * Also called right after a scanner file is imported into a household ([HouseholdDocumentService]),
     * so the importer's own UI (and anyone else watching) sees the file disappear immediately
     * instead of waiting for the next poll tick.
     *
     * Synchronized because that second caller is what makes two threads run this at once, and
     * listing the folder has to be inside the same critical section as the comparison: a poll that
     * read the folder just before an import deleted a file from it would otherwise publish that
     * stale listing *after* the import published the current one, putting the imported file back on
     * everyone's screen until the next tick corrected it. Both callers therefore compare a listing
     * no one could have invalidated in between. The scheduler lock in [pollForChanges] is a
     * different lock for a different job - it keeps two *instances* off the share, and deliberately
     * doesn't cover the import.
     */
    @Synchronized
    fun publishIfChanged() {
        publish(ScannerFileListResponse(scannerFileService.listFiles()))
    }

    /**
     * The listing for a client that asks for it, published like a poll's when it is news. The next
     * poll compares against [lastPublished], so a state only this client was told about - the folder
     * gone for less than a poll interval - would otherwise never be corrected on its screen.
     */
    @Synchronized
    fun currentListing(): ScannerFileListResponse = scannerFileService.listing().also { publish(it) }

    @Synchronized
    private fun publish(current: ScannerFileListResponse) {
        if (current != lastPublished) {
            lastPublished = current
            sseOutboxService.saveOutboxEntry(NOTIFICATION_NAME, current)
        }
    }

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(DocumentScannerWatcherService::class.java)

        const val NOTIFICATION_NAME = "document_scanner_files"
        private const val POLL_LOCK_NAME = "documentScannerWatcherPoll"
    }
}
