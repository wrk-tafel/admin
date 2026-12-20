# Distribution Module

This module manages **food distribution events** ("Ausgaben") — the day-to-day process of opening a
distribution, calling customers up by ticket number, recording statistics, and closing the event out
(which triggers PDF/CSV report generation and emails).

## Core Concept: "the current distribution"

There is no `active` boolean column. A distribution is "current"/"active" purely by data shape:

```kotlin
// database/model/distribution/DistributionRepository.kt
fun DistributionRepository.getCurrentDistribution(): DistributionEntity? =
    findFirstByEndedAtIsNullOrderByStartedAtDesc()
```

The still-open row with the latest `started_at` is the current one. This means **only one distribution
can ever be open at a time**, and distributions are implicitly ordered by their start time, not by an
explicit status column. `createNewDistribution()` refuses to create a new one while an unfinished one
exists (`"Ausgabe bereits gestartet!"`).

Deliberately not the row with the highest `id`: `distributions_seq` increments by 50
(`R__00070_migrate_id_sequences.sql`), so each application instance holds its own id block and two
instances interleave - picking by id can surface an already-ended distribution from one instance's
block over the actually-open one from another's.

## Components

### Entities (`database/model/distribution/`)
- **DistributionEntity** (table `distributions`) — one row per distribution event: `startedAt`,
  `endedAt`, free-text `notes`, the user who started/ended it, its 1:1 `statistic`, and its
  `households`/`foodCollections` associations.
- **DistributionHouseholdEntity** (table `distributions_households`) — a household's ticket within a
  distribution: `ticketNumber`, `processed` (has this ticket already been called/served?),
  `costContributionPaid`, `skipped` (closed without being served - the household wasn't there).
  A ticket can also be a **goodwill package** ("Kulanzpaket", `goodwill`): handed to persons who are
  not a registered household, so `household` is `null` and the row records
  `goodwillPersonCount`/`goodwillInfantCount` plus the recipient's `goodwillFirstname`/
  `goodwillLastname` and `goodwillBirthDate` (required on hand-out, nullable once retention cleared it) (`ck_distributions_households_goodwill` allows
  exactly one of the two shapes). The recipient is there only so check-in can see earlier packages
  of the same person (`getGoodwillRecipientHistory`, matched like the household duplicate check: same birth date and a similar name by `soundex`/Levenshtein on `household_duplicate_name_key`, or the same name with another birth date - and, by the same rule, the registered persons it may be, `HouseholdRepository.findPersonsMatchingGoodwillRecipient`, so an existing customer gets a normal check-in instead; a match found by the name alone comes without its stored birth date, and the lookup is audited as `GoodwillRecipientHistory` with the matched customer numbers); it is never printed or shown on the ticket monitor, and `GoodwillRecipientRetentionService`
  clears it once the distribution is older than `tafeladmin.goodwillDeletion.retentionTime` (1 year). It has no `ticketNumber`
  (`ck_distributions_households_ticket_number`): the queue (`findNextUnprocessed`/`findLastProcessed`) calls goodwill packages
  after every numbered ticket, in the order of their `id`, the ticket monitor shows "Kulanzpaket" for one, and the
  Kundenliste lists them last; it is taken back by its `id`. It is called and listed like any ticket otherwise, but
  owes no cost contribution and has no demographics: the closing statistics count it separately
  (`countGoodwillPackages`/`countGoodwillPersons`) rather than as a household. Anything reading
  `ticket.household` has to expect `null`.
- **DistributionStatisticEntity** / **DistributionStatisticShelterEntity** (tables
  `distributions_statistics`, and a shelter snapshot list) — the statistics snapshot for a
  *closed* distribution. `isEmpty()` is used to validate that a distribution isn't closed without
  statistics ever having been entered.

### DistributionService (`internal/DistributionService.kt`)
The core service. Notable methods: `createNewDistribution()`, `assignHouseholdToDistribution()`,
`assignGoodwillTicket()` / `deleteGoodwillTicket()` / `getGoodwillRecipientHistory()` / `searchGoodwillPackages()` (goodwill packages, see above),
`getCurrentTicketNumber()` / `closeCurrentTicketAndGetNext()` / `skipCurrentTicketAndGetNext()` /
`reopenAndGetPreviousTicket()` / `deleteCurrentTicket()` (the ticket queue workflow),
`getHouseholdIdForTicketNumber()`, `validateClose()` / `closeDistribution()`,
`generateHouseholdListPdf()`, `updateDistributionStatisticData()` / `updateDistributionNoteData()`,
and `sendMails()` (manual re-send, see below).

### Controllers
- **DistributionController** — `/api/distributions*`: list, create, close, notes, statistics,
  goodwill packages (`POST /goodwill-tickets`, answering with the package's `id`, `DELETE /goodwill-tickets/{id}`, `POST /goodwill-tickets/recipient-history`, `POST /goodwill-tickets/search` for the "Kulanzpakete" list, `GET /goodwill-tickets/privacy-notice` for the Art. 13 notice PDF to hand out, `GoodwillPrivacyNoticeService`), household-list PDF, manual mail re-send, and the `distribution` SSE topic (`DistributionSseTopic`) that pushes
  `DistributionUpdateResponse` whenever the current distribution starts/ends. The response also
  carries `registeredCustomers` (the header's live count): the stream re-sends it whenever the
  count changes, driven by the `dashboard_update` notification, so the header needs no stream of its own.
- **DistributionTicketController** (`internal/ticket/`) — `/api/households/{householdId}/ticket`:
  get/delete the ticket assigned to a household. The delete is idempotent: a household without an
  unprocessed ticket answers `204`, and of several deletes of the same ticket arriving at once only
  one removes it (`DistributionHouseholdRepository.deleteUnprocessed`) while the others find nothing
  left to do.
- **DistributionTicketLookupController** (`internal/ticket/`) — `/api/distributions/tickets/{ticketNumber}`:
  the household holding a ticket number of the running distribution (customer search's ticket field).
- **DistributionTicketScreenController** (`internal/ticket/`) — `/api/distributions/ticket-screen/*`
  (`show-text`, `show-current`, `show-previous`, `show-next`, `skip`) plus
  the `ticket-screen` SSE topic (`TicketScreenSseTopic`): drives the fullscreen "now serving" ticket display.

### DistributionEndedEventListener (`internal/DistributionEndedEventListener.kt`)
An `@Async` `@EventListener` reacting to `DistributionEndedEvent` (published by
`DistributionService.closeDistribution()` right after `endedAt` commits - a purely internal event, never
crossing a module boundary). It re-fetches the distribution, then calls two collaborators directly in the
same transaction - `DistributionStatisticService.saveStatistic()` and
`MissingCostContributionService.addMissingCostContributions()` - with **no** try/catch around either: if
either throws, the transaction rolls back atomically (no half-done result, e.g. a saved statistic with no
cost contributions applied) and `DistributionClosedEvent` is never published, rather than silently
degrading. Only once that transaction commits does it publish `DistributionClosedEvent` for other
modules to react to — see "Why `distribution` no longer depends on `reporting`" below. Being `@Async` on
an `@EventListener` works without any self-invocation caveat here, since `DistributionService` (the
publisher) and `DistributionEndedEventListener` (the listener) are different beans - Spring's proxy for
this bean intercepts the call and dispatches it to the async executor, returning immediately.

There used to be a generic `DistributionPostProcessor` interface here with a `List<DistributionPostProcessor>`
Spring auto-collected, back when there were four implementations (two mail post-processors, the
return-boxes mail, and cost contributions). Once the mail ones moved to `reporting` (see below) only one
implementation was left, so the interface/list indirection was removed in favor of calling
`MissingCostContributionService` directly - the content stayed, the generic construct didn't.

### `internal/statistic/` — `DistributionStatisticService` and `MissingCostContributionService`
- **DistributionStatisticService** — builds the `DistributionStatisticEntity` snapshot at close time:
  household/person/infant counts (new, prolonged, updated), average persons per household, and logistics
  numbers (shops visited, food weight collected, route km). Only called from
  `DistributionEndedEventListener`, never on-demand. Every number in the snapshot is reproducible from
  the distribution alone: infants are counted against `distribution.startedAt`, not against the clock,
  and the food weight is summed from the weights stored on the collected items.
- **MissingCostContributionService** — for every household whose `costContributionPaid == false` (and not `skipped`) on this
  distribution, adds the current cost-contribution amount to `household.pendingCostContribution` so it
  can be collected next time. Doesn't touch `reporting`. Deliberately not called by
  `DistributionService.sendMails()` (the manual mail re-send), since re-running it would double-count
  pending contributions for households that already had them added when the distribution originally
  closed - that's exactly why `sendMails()` publishes `DistributionClosedEvent` directly instead of
  `DistributionEndedEvent`, which is what triggers this service in the first place.

## Why `distribution` no longer depends on `reporting`

`package-info.java` declares:
```java
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = {"base::exception"}
)
```
The two post-processors that used to reach into `reporting` directly (`DailyReportMailPostProcessor` →
`DailyReportService.generateDailyReportPdf()`, `StatisticMailPostProcessor` →
`StatisticExportService.exportStatisticFiles()`) were removed, and `ReturnBoxesMailPostProcessor` (which
never depended on `reporting`) moved there too. Instead, `distribution` publishes a
`DistributionClosedEvent(distributionId)` — from `DistributionEndedEventListener.onDistributionEnded()` after
close, and from `DistributionService.sendMails()` on a manual resend — and `reporting`'s
`internal.DistributionClosedEventListener` (a plain synchronous `@EventListener`, not
`@ApplicationModuleListener`) reacts to it, re-fetching the distribution by id and generating/emailing
the daily report PDF, statistic CSV exports, and return-boxes summary itself. `reporting` is therefore
now the one with an allowed dependency on `distribution` (only for the event type), the reverse of before.

A plain `@EventListener` was chosen over `@ApplicationModuleListener` deliberately: the latter runs
async after the publishing transaction commits, which would make `sendMails()` (the manual resend,
used specifically when a mail failed to deliver) return success before actually knowing whether the
resend worked. A synchronous listener keeps `sendMails()`'s existing behavior — it still runs inline
and still throws back to the controller if mail generation/sending fails.

Within `DistributionClosedEventListener`, all three mails are isolated from each other, each composed in
a transaction of its own - one failing never blocks another from being attempted, mirroring the
independence they used to have as separate `DistributionPostProcessor` beans (the return-boxes mail
specifically didn't gain anything module-dependency-wise from the move - it's here purely to share this
isolation handling with the other two). If any fail, the first failure is rethrown once all three have
been attempted (with the others attached as suppressed exceptions), so `sendMails()` still surfaces a
real error to the caller; the automatic post-close flow just logs it via `DistributionEndedEventListener`'s
own try/catch and moves on.

`sendMails()` is deliberately **not** `@Transactional`: the listener runs synchronously on its thread and
opens the read-write transaction per mail that queuing one needs, so a transaction here would be the one
those participate in - and a read-only one would make every mail fail on `mail_outbox`'s sequence.

The household-list PDF (`generateHouseholdListPdf()`) uses the generic `common.pdf.PDFService` instead,
not `reporting`.

Note that `database.model.*` (entities/repositories for `household`, `logistics`, `auth`, etc.) is
**not** subject to the Spring Modulith `allowedDependencies` check — only the `modules.*` package tree
is. `DistributionService` and `MissingCostContributionPostProcessor` freely use `HouseholdRepository`,
`ShelterRepository`, and `RouteRepository` from `database.model.*` even though `household` and
`logistics` are not listed as allowed dependencies.

## `@TafelActiveDistributionRequired` — how it actually works

This is **not** the annotation name used in top-level docs (`@ActiveDistributionRequired`) — the real
class is `at.wrk.tafel.admin.backend.common.api.TafelActiveDistributionRequired`, and it's **not** an
AOP aspect. It's a plain marker annotation (`@Target(CLASS, FUNCTION)`), enforced by a Spring MVC
`HandlerInterceptor`:

```kotlin
// common/api/TafelActiveDistributionRequiredInterceptor.kt
override fun preHandle(request: ..., response: ..., handler: Any): Boolean {
    if (handler is HandlerMethod) {
        val methodAnnotation = handler.method.getAnnotation(TafelActiveDistributionRequired::class.java)
        val classAnnotation = handler.beanType.getAnnotation(TafelActiveDistributionRequired::class.java)
        if ((methodAnnotation != null || classAnnotation != null) && distributionRepository.getCurrentDistribution() == null) {
            throw BusinessRuleException("Ausgabe nicht gestartet!")
        }
    }
    return true
}
```

It's registered globally in `config/WebMvcConfig.kt` for *every* controller in the app (it's also used
outside this module, e.g. `logistics/FoodCollectionsController`), not just `distribution`'s own
controllers.

**Gotcha:** this check only runs for requests dispatched through Spring MVC, so several
`DistributionService` methods (`getCurrentTicketNumber`, `reopenAndGetPreviousTicket`,
`closeCurrentTicketAndGetNext`, `deleteCurrentTicket`, `assignHouseholdToDistribution`,
`generateHouseholdListPdf`, `updateDistributionStatisticData`, `updateDistributionNoteData`) can still
be reached with no active distribution - by a caller that bypasses the controller layer (another
service, a `@Scheduled` job, a test calling the service directly), or by the interceptor's check
passing just before a concurrent `closeDistribution()` commits. Each of these methods reads
`getCurrentDistribution() ?: throw ConflictException("Ausgabe bereits geschlossen!")` rather than
force-unwrapping with `!!`, so that window surfaces as the same 409 every other "already closed" path
returns, not an unguarded `NPE` (issue #3602).

## Advisory locks: `CREATE_DISTRIBUTION` / `CLOSE_DISTRIBUTION` / `ASSIGN_HOUSEHOLD_TO_DISTRIBUTION`

(always read `database/common/lock/AdvisoryLockKey.kt` itself for the current, full list of keys —
the lock module's own README has previously drifted out of sync with the enum.)

Both `createNewDistribution()` and `closeDistribution()` use `advisoryLockService.tryWithLock(...)` —
the **non-blocking** variant (`pg_try_advisory_xact_lock`). If the lock is already held, the operation
doesn't wait; it fails immediately with a user-facing message ("Eine neue Ausgabe wird gerade
gestartet...", "Die Ausgabe wird gerade geschlossen...") telling the user to reload. This is a
deliberate UX choice: two admins double-clicking "start"/"close" at the same time should get a clear
error, not a hung request.

`assignHouseholdToDistribution()` additionally takes `CLOSE_DISTRIBUTION` itself - the **blocking**
variant (`acquireLock`), before its own `ASSIGN_HOUSEHOLD_TO_DISTRIBUTION` lock. Without it, a
check-in could commit its `distributions_households` insert *after* `DistributionEndedEventListener`
already read the closing distribution's households, silently excluding that household from the day's
statistics and cost-contribution tracking (issue #3602). A check-in racing an in-flight close simply
waits for the close's transaction (and its synchronous event-listener chain) to finish, rather than
getting the try-lock's immediate failure - a check-in has no "reload and retry" affordance the way the
start/close buttons do.

`closeDistribution()` also has a subtlety around transactions: inside the lock, it commits `endedAt` in
its own `REQUIRES_NEW` transaction *before* publishing `DistributionEndedEvent` (which triggers the
`@Async` post-processing chain). The code comments this explicitly:
```kotlin
// Use REQUIRES_NEW to ensure endedAt is committed before async post-processor runs
```
This matters because the post-processor runs on a different thread/connection — if `endedAt` were only
visible in the (still-open, lock-holding) outer transaction, the async thread's own transaction might not
see it yet.

Both locks are **transaction-level** (`pg_try_advisory_xact_lock`), so everything that runs inside the
locked block adds its own runtime to the lock, its transaction and its pooled connection. Two rules
follow, and both are what keeps "Ausgabe starten" from spuriously reporting a concurrent start:

- `createNewDistribution()` publishes `DistributionStartedEvent` **after** the locked block returns. The
  lock only guards the "no distribution running yet" check plus the insert; nothing a listener does
  belongs inside it.
- Listeners that do slow work do it off the publishing thread. `push`'s `DistributionStartedPushListener`
  is `@Async` for exactly that reason — its fan-out does one blocking HTTPS send per subscribed device
  (up to 40s each on an unreachable push service) and a synchronous listener would hold the caller's
  request open for the sum of them. The close path is the same shape, via the `@Async`
  `DistributionEndedEventListener`.

## Ticket numbering — correction vs. common assumption

Contributors sometimes assume the backend computes/generates the next ticket number. **It doesn't.**
`AssignHouseholdRequest(householdId, ticketNumber)` carries a ticket number chosen by the *caller*
(the check-in/scanner flow); `DistributionService.assignHouseholdToDistribution()` only validates it:

```kotlin
val existingTicket = distributionHouseholdRepository.findByDistributionIdAndTicketNumber(distribution.id!!, ticketNumber)
// Can't assign to another household if already assigned but ok if it's the same household
if (existingTicket != null && existingHousehold?.household?.id != householdId) {
    throw ConflictException("Ticketnummer $ticketNumber bereits vergeben!")
}
```
There is no server-side range check for the 1–999 range mentioned in top-level docs — that range is a
paper-ticket-booklet/UI convention, not something enforced in this module. The backend's only
invariant is *uniqueness of ticket number per distribution*, and it explicitly allows re-submitting the
same `(householdId, ticketNumber)` pair (used to flip `costContributionPaid` without erroring).

A **locked** household gets no ticket: `assignHouseholdToDistribution()` refuses it with a
`BusinessRuleException` (400), and this service - not the check-in or customer-detail screen - is
what enforces the lock, since a screen that loaded the household before a colleague locked it still
offers the ticket (both screens reload the household after a 400, so the user sees the lock). Two
things stay allowed for a locked household: re-submitting the ticket it already holds, and deleting
its ticket. An expired validity (`validUntil` in the past) is no refusal at all - only the lock is.

The check above plus the insert that follows it is a check-then-act against two `UNIQUE`
constraints (`uc_distributionid_ticketnumber` and
`uq_distributions_households_distribution_household`), so the whole method body is wrapped in
`advisoryLockService.withLock(AdvisoryLockKey.ASSIGN_HOUSEHOLD_TO_DISTRIBUTION)` — the **blocking**
variant, unlike `createNewDistribution()`/`closeDistribution()` above. Two check-in desks
submitting the same ticket number (or the same household) within the same window now serialize
instead of both passing the check: the loser sees the up-to-date state and gets the intended
`ConflictException` rather than a duplicate-key 500.

Once assigned, the "queue" is walked in `ticketNumber` order using the `processed` flag:
- `getFirstUnprocessedDistributionHouseholdEntity()` → who's currently being called
- `closeCurrentTicketAndGetNext()` marks the current one `processed = true` and returns the next
- `skipCurrentTicketAndGetNext()` does the same without a paid/unpaid decision and flags it `skipped`, so
  no cost contribution is charged for it; it then counts as processed (queue counts, phase events)
- `reopenAndGetPreviousTicket()` finds the *last processed* ticket and flips it back to unprocessed (for
  "oops, go back one")

## Real-time updates: outbox pattern, not raw pub/sub

Both the distribution-state stream and the ticket-screen stream go through
`database.common.sseoutbox.SseOutboxService` rather than pushing directly to open `SseEmitter`s:

1. A mutation (e.g. `closeAndNotify()` in `DistributionController`, or `saveToOutbox()` in
   `DistributionTicketScreenController`) calls `sseOutboxService.saveOutboxEntry(notificationName, payload)`,
   which persists a row to the `sse_outbox` table and fires `pg_notify` (via a DB trigger/outbox flush —
   see the sseoutbox module) on the `sse_outbox` channel.
2. `SseOutboxListenerService` holds one dedicated JDBC connection with `LISTEN sse_outbox;` and
   dispatches incoming Postgres notifications to any registered callback for that `notificationName`.
   It reconnects if that connection is lost and replays the outbox rows written in the meantime, so a
   callback may occasionally be invoked twice for the same event and must tolerate that. Both streams
   here carry a full snapshot of the current state, which is exactly what makes that safe — a stream
   whose events *do* something rather than describe something has to opt out of the replay instead
   (`replayable = false`, as `checkin`'s scanner-results stream does).
3. Each open `SseEmitter` (one per browser tab / ticket-screen display) registers a callback via
   `sseOutboxService.forwardNotificationEventsToSse(...)`, optionally filtered (e.g. the scanner-results
   stream in `checkin` filters by `scannerId`).

This means the "current" distribution/ticket state is only ever pushed on write — a newly-connecting SSE
client is fed an out-of-band "initial state" event first (`sseOutboxService.sendEvent(...)` called
directly before `forwardNotificationEventsToSse`), because the outbox mechanism only forwards *future*
notifications, not backlog.

**Note on auth:** `TicketScreenSseTopic` (the SSE topic for the
fullscreen ticket display) intentionally has no `requiredAuthorities`, only the stream's `isAuthenticated()`, per the
class-level comment: the physical ticket-screen monitor authenticates as a low-privilege display
account with no other permissions, so the read-only SSE stream (number-only, no household data) is
left open to any authenticated user while the state-changing/household-carrying endpoints on
`DistributionTicketScreenController` (`current`/`show-current`/`show-previous`/`show-next`/`show-text`)
require `CHECKIN` - `SCANNER` is a device-level permission for the kiosk scanner and has no business
seeing a household's name or outstanding cost contribution.

## Manually re-sending mails

`POST /api/distributions/{distributionId}/send-mails` (`DistributionService.sendMails()`) re-sends all
three mails (daily report, statistic, return boxes) by publishing `DistributionClosedEvent`, handled
synchronously by `reporting`'s `DistributionClosedEventListener`, for an already-closed distribution —
useful if a mail failed to deliver. Rejected with a 409 (`ConflictException`) for a distribution whose
`endedAt` is still null - resending mails for one that hasn't closed would mail a daily report built
from the still-empty placeholder statistic. It deliberately does **not** re-run
`MissingCostContributionService`, since re-running that would double-count pending cost contributions for
households that already had them added when the distribution originally closed - which is exactly why
that service is only triggered by `DistributionEndedEvent` (published once, from `closeDistribution()`),
never by `sendMails()`, which publishes `DistributionClosedEvent` directly instead.

The event it publishes carries `resend = true`, which `push`'s `DistributionClosedPushListener` checks
and ignores - otherwise resending a past distribution's mails would re-broadcast the "Ausgabe beendet"
push notification to every device as if it had just closed. See that listener's KDoc.
