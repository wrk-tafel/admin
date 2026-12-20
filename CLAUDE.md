# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a food bank (Tafel) administration system built with a Spring Boot/Kotlin backend and Angular frontend. The system manages customer registrations, food distributions, logistics operations, and generates various reports and statistics. It supports German locale (de-DE) with Euro currency.

## Build and Development Commands

**The Gradle wrapper (`gradlew`/`gradlew.bat`) lives at the repo root, not in `backend/`.** Always
invoke it as `./gradlew :backend:...` from the repo root (or with an explicit path to the root
wrapper) — there is no wrapper inside `backend/`, so running it from that directory fails with
"not recognized"/"No such file or directory".

### Full Application Build
Backend and frontend build independently - there's no Gradle cross-dependency between them.
```bash
# Backend
./gradlew :backend:build

# Frontend (from frontend/src/main/webapp)
npm run build-prod
```

### Backend Development
```bash
# Run backend with local profile (from root)
./gradlew :backend:bootRun --args='--spring.profiles.active=local'

# Run all tests
./gradlew :backend:test

# Run specific test class
./gradlew :backend:test --tests "at.wrk.tafel.admin.backend.modules.household.internal.HouseholdServiceTest"

# Run specific test class (wildcard, useful since test method names use backtick display names)
./gradlew :backend:test --tests "*HouseholdServiceTest"

# Run integration tests with timeout
timeout 90 ./gradlew :backend:test --tests "*AdvisoryLockServiceIT"

# Run with testdata
./gradlew :backend:bootRun --args='--spring.profiles.active=local,testdata'

# Run with e2e profile
./gradlew :backend:bootRun --args='--spring.profiles.active=e2e'

# Compile only (useful for quick validation)
./gradlew :backend:compileKotlin

# Lint / format check (ktlint)
./gradlew :backend:ktlintCheck
./gradlew :backend:ktlintFormat
```

### Frontend Development

**Prerequisites:**
- Node.js and npm (see `frontend/src/main/webapp/package.json`'s `engines` field for the exact
  minimum versions — kept there, not here, since they change often)

```bash
# Navigate to frontend webapp directory
cd frontend/src/main/webapp

# Install dependencies
npm install

# Start development server (proxies to backend at localhost:8080)
npm run dev

# Build for local testing
npm run build-local

# Build for production (builds, then checks the eager bundle - see below)
npm run build-prod

# Run unit tests
npm test

# Run unit tests in CI mode (headless)
npm run test-ci

# Run unit tests for specific file
npm test -- --include="src/app/common/sse/sse.service.spec.ts"

# Lint code
npm run lint

# Type-check without emitting (app + spec + cypress configs)
npm run typecheck

# Rate the shell's page performance the way the pipeline does (after a build-prod; needs no backend)
npx --yes @lhci/cli@0.15.1 autorun --config=lighthouserc.cjs

# Sweep application routes the way the pipeline does (needs a running backend and a session)
LHCI_URLS=/uebersicht,/kunden/suchen LHCI_FORM_FACTOR=mobile LHCI_SESSION=<tafel-admin-session cookie> \
  CHROME_PATH=$(command -v google-chrome) \
  npx --yes --package @lhci/cli@0.15.1 --package puppeteer-core@25.5.0 \
  lhci autorun --config=lighthouserc.pages.cjs

# Run E2E tests (requires backend running on port 8080)
npm run cy:run-ci

# Open Cypress UI for E2E tests
npm run cy:open-local
```

**Eager bundle check:** `build-prod` runs `check-eager-bundle.cjs` after the build and fails on the
JavaScript a first visit downloads before anything renders — everything statically imported by
`main.js`. `angular.json`'s `initial` budget cannot cover that: the builder's chunk optimizer drops
the entry point's transitively imported chunks from its "initial" set, so it bounds `main.js` plus
the stylesheet and calls the rest "lazy". Read `initial` as exactly that, not as first-load cost.
Only the login page and the two error screens are eager; everything behind the login is lazy-loaded
via `shell.routes.ts`, which is also where Material defaults that can be provided per route live.
See [ADR-0037](docs/architecture/adr/0037-eager-bundle-bounded-by-its-own-build-check.md).

### Dependency Verification

Gradle dependency verification is configured via `gradle/verification-metadata.xml`. When updating dependencies, always regenerate this file with `--refresh-dependencies` to avoid missing checksums:

```bash
./gradlew --write-verification-metadata sha256 --refresh-dependencies
```

Without `--refresh-dependencies`, Gradle uses locally cached artifacts and skips re-downloading them, so new checksums (e.g., `.module` files) may not be recorded. This causes CI failures where artifacts are downloaded fresh and cannot be verified.

Renovate runs this command (with `help`) itself on every Gradle update, as a post-upgrade task in `.github/renovate.json5` (ADR-0079). It has to stay identical to the command `allowedCommands` in wrk-infrastructure's `.github/renovate-global.json` allows, or Renovate skips it.

## Architecture

### Backend Architecture

The backend uses **Spring Modulith** architecture with 13 core feature modules (plus `base` for shared utilities), each with explicit boundaries enforced via `package-info.java` annotations:

- **audit**: read access to the audit trail — "who changed or accessed what, and what a change
  looked like before". Only reads: the listener that fills `audit_log` lives in
  `database/common/audit/` because it has to see every module's writes. See ADR-0039 and the module
  README
- **household**: Household/person management (business package still called `household`, DB tables `households`/`persons`) with income validation, duplicate detection, PDF generation (ID cards, master data). A household is the case record (business number, address, contact, validity/lock/cost-contribution state); it has one or more persons, exactly one of which is flagged as the main person. Note: the frontend module is still named `customer` and its DTOs still use the old flat "customer + additionalPersons" shape on purpose (see Frontend Architecture and API Structure below) — only `customer-api.service.ts` knows about the household/person split.
- **distribution**: Food distribution events with ticket management and statistics; publishes `DistributionClosedEvent` on close for other modules (e.g. `reporting`) to react to
- **logistics**: Routes, food collections, shelters, shops, cars, and food category management
- **checkin**: Scanner registration and customer check-in via QR codes
- **dashboard**: Overview page with real-time updates, registered customers, and distribution state
- **reporting**: Statistics exports (CSV), daily reports (PDF), age/country/household distributions
- **settings**: Application configuration and mail recipient management
- **support**: In-app support contact form that mails the request — plus the technical context of
  the report (reporter, version, page, browser, the session's last errors) and a screenshot of the
  page, attached as `screenshot.jpg` — to `tafeladmin.support.recipients`. See ADR-0044. Also logs a
  client-side error to `app.log` the moment it happens, without waiting for a user to notice it and
  write a support request. See ADR-0053
- **push**: Web Push (VAPID) device subscriptions and per-user notification preferences; broadcasts
  on distribution started/closed events, plus the scheduled reminders (`HouseholdLockReviewReminderService`
  weekly for household locks without an end date that are due for review, issue #3763)
- **notification**: the bell in the header — each user's inbox plus the announcements administrators
  publish for everybody. `push` writes into it (`NotificationPublisher`) for every enabled user a
  broadcast is *for*, subscribed or not, so someone without push sees it at the next login; the
  dependency points from `push` to `notification`, never back. Entries are read per user
  (`notifications.read_at`, `announcement_reads`), the bell reloads on a content-free event of the `notifications` topic (no polling;
  `NotificationChangeSignal` files it in the SSE outbox), a newly created announcement is also pushed (`AnnouncementPublishedEvent` →
  `push`'s `AnnouncementPushListener`, type `ANNOUNCEMENT`, per-user opt-out like any type), and `NotificationCleanupService` drops history after `tafeladmin.notification.retention` (30 days by default)
- **config**: `GET /api/config` — the deployment-wide facts the frontend needs before it can render
  itself: the running release version, the image build time, and the flags for optional features
  this environment has switched on (currently `scannerFolderEnabled`). Read only by the frontend.
  Operator-managed configuration only — anything a *user* can change at runtime belongs in
  `settings`. `GET /api/config/public` serves the environment label on its own to anonymous callers,
  for the login page, and the `config` topic of `GET /api/sse/events` pushes the config again whenever an operator's edit
  changes it (see Config Hot-Reload below)
- **datasubjectrequest**: the central "Datenauskunft" screen — one search box across households,
  user accounts and employees, so a GDPR data-subject request doesn't mean guessing
  which of the three a person falls into. Export and delete both trigger the existing
  household/user/employee flow per selected match through a thin cross-module facade
  (`HouseholdDataSubjectFacade`, `EmployeeDataSubjectFacade`) rather than a new pipeline; export
  always returns one combined ZIP, delete reports an outcome per match. Behind
  `DATA_SUBJECT_REQUESTS`, additive to each area's own permission — see the module's GDPR
  compliance doc entry (G15) for why
- **base**: Shared utilities (countries, employees, exception handling). Its entities live in
  `database/model/base/`, but each utility is also its own `@NamedInterface` submodule under
  `modules/base/{country,employee,exception}/` for other modules to depend on. `base` is only for
  concerns another *backend* module consumes through a named interface — something with no backend
  consumer belongs in its own top-level module (that's why `config` is one)

**Layering Pattern:**
- Controllers: REST endpoints with `@PreAuthorize` method-level security
- Services: Business logic with `@Transactional` boundaries
- Repositories: Spring Data JPA with custom specifications for complex queries
- Entities: Located in `database/model/` with Flyway migrations in `resources/db-migration/`

**Module boundaries vs. the entity layer:** Spring Modulith's `allowedDependencies` check governs
`modules.*`-to-`modules.*` traffic only. `database/model/*` sits outside `modules/` and is
deliberately an ambiently shared lower layer: **any** module may inject **any** entity/repository
from it without declaring a dependency, and named interfaces gate only the service/DTO surface, not
the JPA entity graph. So two modules legitimately reach the same entity by two different paths —
e.g. `logistics` gets employees through `base::employee`'s `EmployeeService`/`EmployeeResponse`,
while `household` stamps `HouseholdEntity.issuer` with a `UserEntity` it reads directly — and that is
an accepted pattern, not a bypass to be tidied up. The one hard rule is direction: `database/model/*`
must never depend on `modules/*`, enforced by an ArchUnit rule in `architecture/ProjectSpecificRulesTest`.
Don't read a module's `allowedDependencies` as the full list of what it touches at the DB level.

**Spring Modulith is a build-time concern here.** Only `spring-modulith-api` — the
`@ApplicationModule`/`@NamedInterface` annotations — is on the production classpath; the Modulith
runtime and the ArchUnit classpath scan it performs at startup are `testImplementation` only, via
`spring-modulith-starter-test`. `ModularityTest` is what verifies the module structure. So nothing
reads the module metadata while the application runs: the Modulith actuator endpoint isn't exposed,
and `@ApplicationModuleListener` is not available — plain `@EventListener` is what cross-module
events use (see the `distribution`/`reporting` module READMEs for why that's also the preferred
choice on its own merits).

**Key Technologies:**
- Java with Kotlin (coroutines support) — see `backend/build.gradle.kts`'s toolchain block and
  `gradle/libs.versions.toml` for exact versions
- Spring Boot with Spring Modulith for modular monolith architecture
- PostgreSQL with Flyway for database migrations (60+ R__ repeatable scripts)
- Server-side login sessions in PostgreSQL (Spring Session JDBC) with Argon2 password hashing
- Server-Sent Events (SSE) via outbox pattern for real-time notifications
- Apache FOP for PDF generation from XSL templates
- Spring Security with role-based access control
- Testcontainers for integration testing

**Notable Patterns:**
- Outbox pattern for reliable SSE event publishing (`sse_outbox` table)
- Outbox pattern for mails too (`mail_outbox` table, ADR-0041): `MailSenderService` only *composes*
  a mail and queues the finished MIME message inside the caller's transaction; `MailOutboxService`
  polls and sends it, retries on failure and parks it as `FAILED` with the error after 5 attempts —
  publishing `MailDeliveryFailedEvent`, which `push` turns into a notification to administrators, so
  a mail that was given up on is not just a row nobody reads. `cleanupOldMails` empties the queue of
  both endings — `sentRetention` (14d) after a mail was sent, `failedRetention` (30d) after a parked
  one was queued, since the row holds the whole message and nothing else would ever delete that copy
  (ADR-0046). So a mail is never sent from a
  transaction that rolls back, and never lost when SMTP is down. `MailOutboxService` is the only
  class that holds a `JavaMailSender` — it is what "is a mail server configured?" means, which is
  why `enqueue` is also where a mail is dropped when none is (nothing to deliver to, so a queued row
  would only pile up). `MailSenderService` composes either way and needs no sender: a `Session` is
  just what a `MimeMessage` hangs off, and the outbox re-reads the stored bytes with the configured
  session when it sends.
  **Queuing a mail is a write**, which is what joining the caller's transaction costs: a caller whose
  transaction is `readOnly = true` cannot send mail, and `enqueue` rejects it with a message saying
  so rather than letting Postgres refuse `mail_outbox_seq`'s `nextval()` several frames deeper. Don't
  reach for `REQUIRES_NEW` to dodge that — committing the row independently is exactly the "a mail
  about work that did not happen" failure ADR-0041 exists to prevent. Note a *unit* test with a
  mocked repository cannot see any of this, and neither can a `@Transactional` integration test: the
  test's own read-write transaction is what the code under test would join, and the rows it queues
  are rolled back before the poller could ever see them (see `DistributionSendMailsIT`).
  **A poll takes one mail at a time with `SELECT ... FOR UPDATE SKIP LOCKED` and sends it inside
  that transaction** (ADR-0045), so a second application instance polling the same table skips the
  row being sent instead of delivering it again. The transaction spanning SMTP is why the scope is
  one mail: a poller killed mid-send rolls back exactly that mail — which the next poll picks up
  seconds later, and which is what makes delivery at-least-once — while the ones already sent keep
  their outcome
- **Scheduled jobs coordinate on their own rows first, and only take a scheduler lock when there are
  none** (ADR-0047; `docs/scheduled-jobs.md` lists every job with its schedule and
  which mechanism it uses). A job that works through rows claims them with `FOR UPDATE SKIP LOCKED` — the
  five retention cleanups (`sse_outbox`, `mail_outbox`, `login_attempts`, `scanner_registrations`,
  `audit_log`) and the mail poller all do — so two instances share the work out instead of one
  standing idle. Note this is why those deletes are native `@Modifying` queries rather than derived
  `deleteAllBy...` methods: a derived delete loads every matching entity and removes it one at a
  time, which is both a round trip per row and a `StaleStateException` as soon as a second instance
  is deleting the same rows. A job with nothing to claim — the still-open-distribution reminder, the
  orphaned-document cleanup, the scanner-folder poll — takes a ShedLock instead (`@SchedulerLock`,
  `config/SchedulerLockConfig.kt`, `shedlock` table). **`ConfigFileReloadService` is deliberately
  excluded from both**: every instance has to re-read its own config file. Two things to remember
  when adding a scheduled job: `lockAtLeastFor` may not exceed `lockAtMostFor` (ShedLock throws at
  runtime if it does, which for a daily cron means you find out the next morning), and the daily jobs
  need `lockAtLeastFor` at all because their risk is two instances firing seconds apart, not
  overlapping. Advisory locks are *not* the tool here — see the advisory-lock README for why
- Event listener pattern for distribution close: `DistributionEndedEventListener` runs stats/cost-contribution work synchronously in-module, then publishes `DistributionClosedEvent` for `reporting` to pick up async (see distribution/reporting module READMEs for the "why" history)
- Converter pattern for entity-to-DTO mapping
- Custom validators for income limits and customer validation
- Base entities with change tracking (created/updated timestamps, user references)

### Frontend Architecture

The frontend is an Angular single-page application using Angular Material and Tailwind CSS as the UI framework.

**Feature Modules:**
- **dashboard**: Overview with distribution state, registered customers, food amounts, statistics input
- **customer**: Search, create, edit, detail views with duplicate detection. Deliberately *not* renamed to match the backend's `household`/`person` model — routes, components, and `CustomerData`/`CustomerAddPersonData` DTOs are unchanged; only `customer-api.service.ts` translates to/from the backend's household+persons wire shape (main person flattened onto the customer object, other persons as `additionalPersons`)
- **checkin**: Scanner registration, QR code reading, ticket screen for customer calls
- **logistics**: Food collection recording only (desktop/responsive layouts), one screen (`warenerfassung`). Shelter/car/food-category as well as route/shop admin CRUD screens actually live under the **settings** module below, not here — this module only ever reads routes and shops, from within the food-collection-recording flow.
- **user**: User search, create, edit (with an optional e-mail address), plus the login attempts (`anmelde-versuche`) admin screen — read + delete over failed-login lockout tracking. Also "Mein Konto" (`account.routes.ts`, at `/konto`): one child route per topic, rendered straight into the shell's outlet — own data (name and e-mail editable, username and personnel number read-only), password, two-factor authentication, sessions (the own logins, one or all others can be ended), notifications, design, privacy — reachable by every logged-in user. While a `/konto` page is open the sidebar lists the topics instead of the main menu (`accountMenuItems` in `navigation-menuItems.ts`, a sidebar area — see the settings module below), so a new topic is a child route plus an entry with an icon in that list. `AuthGuardService` recognises the routes a session that must set up a second factor may open by their path, so renaming `konto`/`zwei-faktor` means changing it there too
- **settings**: System settings and mail recipient configuration, plus admin CRUD screens for shelters (`notschlafstellen`), food categories (`lebensmittelkategorien`), and cars (`fahrzeuge`) — all three with drag-and-drop sortOrder reordering (Angular CDK) — as well as employees (`mitarbeiter`), static values/limits (`statische-werte`), shops (`filialen`) and routes (`routen`). Shops and routes are the two screens that are deliberately *not* Material tables with a mobile card fallback: they render a list of expandable cards with a search field and an Alle/Aktiv/Inaktiv filter, so the record's details (a shop's contacts, a route's stops) live in the expanded body instead of a separate details dialog — see the settings module README before restyling them back into a table Every settings screen is an entry of `settingsMenuItems` in `navigation-menuItems.ts`, which the overview page's cards, the quick-open palette and the sidebar all read: while a `/einstellungen` page is open the sidebar shows them instead of the main menu. That is a *sidebar area* (`sidebarAreas`, `DefaultLayoutComponent.sidebarArea`) — an area with many pages of its own gets one there rather than a menu inside its pages; a new settings screen is a route plus an entry with an icon and a description in that list
- **statistics**: Chart.js-powered distribution/demographic statistics panels
- **audit**: the `zugriffsprotokoll` screen — the whole audit trail, filterable. The per-household
  view of the same data is the customer detail screen's "Verlauf" tab; both render the shared
  `common/components/audit-entry-list` component

**Architecture Patterns:**
- Standalone components with lazy-loaded feature modules
- Resolver pattern for data pre-fetching before route activation
- Route guards for authentication and permission-based access control
- Every route carries a `title`, which `TafelTitleStrategy` (`common/util/`) renders as
  `<route title> - Tafel Admin`. It is what a screen reader announces after an in-app navigation
  and what the browser tab shows, so a new route needs one — a route without a `title` silently
  falls back to the bare application name
- Global state service using RxJS BehaviorSubjects
- SSE service for real-time updates from backend: one shared `EventSource` per tab, `SseService.topic(name)` per screen (ADR-0063); the stream is open only while the login is complete (`SseSessionService`), and a request whose caller treats an error status as a normal answer declares it with `expectedErrorContext(...)` so it is not logged as a client error (ADR-0064)
- Custom directives (`tafelIfPermission`, `tafelAutofocus`, `tafelIfDistributionActive`)

**Module Structure Convention:**
```
modules/<feature>/
  ├── components/       # Reusable components
  ├── views/           # Page-level components
  ├── services/        # Feature-specific services
  ├── resolver/        # Route data resolvers
  └── <feature>.routes.ts
```

**Key Technologies:**
- Angular with standalone components
- Angular Material (UI component library)
- Angular CDK (component dev kit)
- Tailwind CSS (utility-first CSS framework) — see `frontend/src/main/webapp/package.json` for
  exact Angular/Material/CDK/Tailwind versions
- RxJS for reactive programming
- @zxing/browser / @zxing/library for scanner QR decoding
- ngx-cookie-service for session management
- Chart.js for statistics visualization
- FontAwesome Angular (icon library)
- Cypress for E2E testing

**Authentication:**
- Basic HTTP authentication with session cookies
- Permission-based access control (see `UserPermissions.kt` for the current permission list,
  grouped into OPERATIONS/TRANSPORT/LEADERSHIP/ADMINISTRATION categories — this list grows with
  every new admin feature, so it's not duplicated here)
- Functional route guards checking permissions
- HTTP interceptors for API path handling and error management

## Database

The application uses PostgreSQL with Flyway for schema management. Migration files are located in `backend/src/main/resources/db-migration/` with the naming pattern `R__XXXXX_<description>.sql` (repeatable migrations).

**Key Tables:**
- `users`, `user_authorities`: User authentication and permissions
- `spring_session`, `spring_session_attributes`: login sessions (Spring Session JDBC, ADR-0070) - one row per login, its attributes strings only. Schema from Flyway, not from Spring Session; expired rows are deleted by Spring Session's own per-minute cleanup on every instance
- `user_passkeys`, `passkey_challenges`: a user's passkeys (public key only) and the challenge of a passkey ceremony that was started and not answered yet (ADR-0074)
- `employees`: drivers and co-drivers of food collections; a record of its own, with no link to `users` (a user carries its own personnel number and name, ADR-0060)
- `households`: the case record (business number, address, contact, validity/lock/cost-contribution state); `main_person_id` points at its main person. Nullable at the DB level (not `NOT NULL`) because `households`/`persons` mutually reference each other — a brand-new household is always saved in two steps (household with `main_person_id = null` → its persons → set `main_person_id`), see `HouseholdService`
- `persons`: every household member, including the main person, flagged via `is_main_person` (exactly one per household, enforced by a partial unique index)
- `household_notes`: notes attached to a household
- `distributions`: Food distribution events
- `distributions_households`: the tickets of a distribution - a household's participation, or a goodwill package ("Kulanzpaket") with `household_id` and `ticket_number` null (called after every numbered ticket, in hand-out order), a person count and the recipient's name (cleared after a year by `GoodwillRecipientRetentionService`)
- `distributions_statistics`: Statistics per distribution
- `routes`, `route_stops`, `shops`: Logistics route management
- `food_categories`, `food_collections`, `food_collection_items`: Food recording
- `shelters`, `shelter_contacts`: Shelter management
- `cars`: Vehicle management
- `audit_log`: append-only audit trail (who/what/before-and-after as a `jsonb` diff). Written only by `AuditLogWriter`, deleted only by `AuditRetentionService` — never write to it from a feature module
- `sse_outbox`: Outbox pattern for SSE events
- `mail_outbox`: outgoing mails, each stored as the finished MIME message (`bytea`) with its status, attempt count and last error. Written only by `MailSenderService`, sent and cleaned up only by `MailOutboxService`. A row parked as `FAILED` is kept longer than a sent one — it is the record of a mail nobody received — but not indefinitely
- `shedlock`: one row per scheduled job that must run once per cluster rather than once per instance (ADR-0047). Written only by ShedLock itself; the retention cleanups are *not* in here, since they coordinate on the rows they delete instead
- `mail_addresses`: Email recipient configuration

## Testing

### Backend Tests
- Unit tests: Named `*Test.kt` in `src/test/kotlin/`
- Integration tests: Named `*IT.kt` (use Testcontainers for PostgreSQL)
- Run all tests: `./gradlew :backend:test` (from root)
- Run specific test: `./gradlew :backend:test --tests "*HouseholdServiceTest"`
- Base test class: `TafelBaseIntegrationTest` sets up test environment
- Integration tests automatically start PostgreSQL via Testcontainers

### Frontend Tests
- Unit tests: Vitest (`.spec.ts` files in `src/app/`)
- Run unit tests: `npm test` (from frontend/src/main/webapp)
- Run headless: `npm run test-ci` — this is also the only run that collects coverage (`--coverage`;
  settings in `vitest-base.config.ts`), writing `coverage/ng/lcov.info` for SonarCloud. The `ng`
  segment is the Angular project name and the unit-test builder offers no way to change it, so the
  `sonar.javascript.lcov.reportPaths` property and the CI artifact both follow that path. A plain
  `npm test` deliberately collects nothing, to stay fast
- Run specific test: `npm test -- --include="src/app/common/sse/sse.service.spec.ts"`
- E2E tests: Cypress (in `frontend/src/main/webapp/cypress/e2e/`)
- Run E2E: `npm run cy:run-ci` (requires backend running on port 8080)
- Open Cypress UI: `npm run cy:open-local` (for local development)
- **Test hooks: `testid` is the DOM attribute, `testId` is the Angular input.** Native and Material
  elements carry the lowercase `testid="..."` / `[attr.testid]="..."` — that is what `cy.byTestId()`
  and the specs' `[testid="..."]` selectors match. The `tafel-*` wrapper components that render the
  attribute themselves (`tafel-dialog`, `tafel-info-tooltip`, `tafel-counter-input`,
  `tafel-reorder-handle`, plus `testIdPrefix` on `tafel-employee-search-create`) take it as a
  case-sensitive `input()` instead, so those get `testId="..."` / `[testId]="..."`. Mixing the two
  up is silent — the attribute never binds, or the hook lands under a name nothing looks for — so
  `eslint.config.js` has a `no-restricted-syntax` pair that fails `npm run lint` on either mistake
- **Any new or changed frontend user-facing behavior (a new dialog, form field, button, tab, flow)
  must come with an added/updated Cypress e2e case** covering it end-to-end, not just a Vitest unit
  spec — this is easy to forget since unit tests alone can pass while the real flow is broken (e.g.
  a required DB sequence missing only shows up when a real request round-trips through a real
  backend, which only e2e/integration tests exercise). Before calling frontend work done, check
  whether `cypress/e2e/*.cy.ts` needs a new `it(...)` for what changed.

## User Guide

There is a German-language user guide for end users at `docs/userguide/` (`README.md` plus one file
per module, with screenshots in `docs/userguide/images/`). **Any new feature or user-facing feature
change must be reflected in this user guide** — update the relevant module file (and add/replace
screenshots if the UI changed) as part of the same task, not as a follow-up. This is easy to forget
since it lives outside the code you're editing. On every update or regeneration, also observe:

- **No mouse cursor in screenshots.** The cursor position persists across page navigations within
  the same browser tab/session — it's not enough to just avoid clicking right before a screenshot.
  Park the cursor over a blank area (e.g. a `hover` action) immediately before capturing.
- **Cover error/edge states too**, not just the main feature screens (e.g. the 404/500 pages).
- **Watch for near-identical-looking screens that are actually different flows** before assuming
  one screenshot covers both — e.g. the in-app "Passwort ändern" page (user menu, any time) and the
  separate standalone forced-password-change page shown right after a login with
  `passwordChangeRequired` are two distinct components/routes, not one.
- **Screenshots are cropped to just the relevant panel/dialog/table** — sidebar and header removed
  — so that a sidebar/header/theme change doesn't invalidate the whole set at once. The dashboard
  screenshot in `README.md` (`images/dashboard.jpg`) is the one deliberate exception, kept full-page
  to show the overall app layout with sidebar and header. A handful of other screenshots
  (`benutzermenue.jpg`, `support-anfrage.jpg`, `kunden-anspruch-pruefen.jpg`) keep the header
  specifically because their subject — a dropdown or dialog anchored to a header control —
  visually extends into that region; crop
  those to the sidebar only, not the header. `konto-uebersicht.jpg` and `einstellungen-uebersicht.jpg`
  keep the sidebar but not the header: their subject is the area's menu, which the sidebar shows
  while "Mein Konto" or the settings are open. When taking a new screenshot, crop it the same way
  before adding it.
- **Verify a screenshot actually rendered before committing it** — a Chart.js canvas or a camera
  `<video>` element captured before its first frame paints shows as a large solid-black area
  instead of the real content, and is easy to miss on a quick look. Re-check any freshly taken
  screenshot (e.g. with a quick script scanning for an unexpectedly high percentage of near-black
  pixels) rather than assuming the capture succeeded because the action didn't error.
- **The dev/local machine's camera dropdown only ever offers virtual webcams** (e.g. "ManyCam
  Virtual Webcam", "Twitch Virtual Cam") — there is no physical camera to point at anything
  meaningful, so the Scanner screen's pairing-view video preview will show whatever those tools
  happen to be feeding. The pairing view's "Bereit" status is also only reachable for a single
  render frame in practice — `hasStartedScanning` flips to `true` the instant the camera stream
  starts, which simultaneously switches the layout to the scanning phase, so normal interaction
  can never catch pairing+"Bereit" together. To capture it anyway, drive the component's signals
  directly from the browser console: `const c = window.ng.getComponent(document.querySelector(
  'tafel-scanner')); await c.qrCodeReaderService.restart(c.currentCamera().deviceId);
  c.readyState.set(true); c.hasStartedScanning.set(false);` — this renders the real template with
  real (if browser-console-forced) signal values, not a mockup.
- **Environment banner**: a non-production backend (`local`/`e2e`/any deployed non-prod
  environment) shows an amber `<LABEL>-UMGEBUNG` pill centered over the header (see
  `default-header.component.html`). Since screenshots are cropped to exclude the header (see the
  cropping rule above), this normally never appears — the one deliberate exception is
  `login-umgebungskennzeichnung.jpg`, which documents that exact feature on the login page's own
  (differently styled) banner. Double-check a newly captured screenshot doesn't leak the header
  pill, especially for the handful of screenshots that intentionally keep the header.
- **Cross-chapter markdown links** (e.g. `[Kunden](kunden.md)`) must stay as plain file links in the
  source `.md` files — that's what makes them work on GitHub/in an IDE. Every chapter file's top
  carries an explicit `<a id="kapitel-<name>"></a>` anchor, and any sub-heading another chapter
  links to directly also gets one matching that link's anchor fragment. The chapter-top anchors are
  named `kapitel-<name>` (not bare `<name>`) because a bare id can collide with an unrelated
  heading's auto-generated slug elsewhere in the merged PDF and silently jump to the wrong place.
  Adding a new cross-file link or a new chapter requires adding/matching an anchor and extending the
  filename list in the `sed` rewrite rules in the `userguide-pdf` job of
  `.github/workflows/subflow_release.yml`.

## Changelog

`CHANGELOG.md` at the repo root is a concise, German-language, user-facing changelog — one short
bullet per notable change, not a commit log. **Any user-facing feature or fix must add a bullet
under `## [Unreleased]` as part of the same PR** — this is easy to forget since it lives outside
the code being changed, same as the user guide rule above. Skip it only for changes with no
user-visible effect (pure refactors, CI/build/test-only changes, internal chores).

**"CI/build/test-only" means the change has no effect on anything a user or administrator ever
reads or sees — it is not a blanket exemption for anything that happens to live in a workflow
file.** A change to `subflow_release.yml`'s `body:` template (release-notes wording/structure/language), a
PDF/mail template, an error message, or generated documentation is user-facing even though the
diff sits in CI/template code, and needs its own `CHANGELOG.md` bullet just like a feature would.
Before treating any change as changelog-exempt, ask specifically "does this alter text or behavior
a person outside the team will read or encounter" — not "does this touch application code" — and
when in doubt, add the bullet. **This check happens once per task, right before considering the
task done — not only when a diff happens to sit under `backend/` or `frontend/`.** A task that
touches `.github/workflows/`, `docs/`, or any template/resource file still needs the same check as
one that touches application code.

- Every bullet is one **single, unwrapped line** starting with `- ` — never wrap a long entry onto
  a continuation line. `subflow_release.yml`'s extraction step matches lines by that exact prefix; a
  wrapped continuation line would silently be dropped from the generated release notes.
- Versioned sections (`## [1.8.1] - 2026-08-21`, newest first) are the historical record for
  humans reading the file on GitHub. Nothing automated renames `## [Unreleased]` to the version
  that was actually released — that heading is cosmetic and kept accurate by hand. **Before adding
  a bullet under `## [Unreleased]`, always check first whether it is stale** (it usually is, since every merge to
  `main` is released): run
  `gh release list --limit 5` (or check the GitHub Releases page/`git tag`) and compare against
  the existing `## [Unreleased]` bullets — if the most recent release's date is *after* those
  bullets were added (they already shipped), rename the heading to
  `## [<released-version>] - <release-date>` (matching the release's own date) *first*, then add a
  fresh `## [Unreleased]` above it with your new bullet. Do this check every time, even when the
  task at hand has nothing to do with releasing — an unrelated task is exactly when a stale
  `## [Unreleased]` from a prior release goes unnoticed.
- `subflow_release.yml`'s `version` job extracts the delta for the GitHub release body itself, and does
  **not** rely on that heading: it diffs `CHANGELOG.md` between the previous release tag and the
  current commit and keeps only the added `- ` lines, so the extracted delta is correct even if
  `## [Unreleased]` hasn't been renamed yet, regardless of how many commits landed in between.

## Architecture Decision Records

`docs/architecture/adr/` holds the ADRs — one record per architectural decision, with the context
that forced it, its cost, and the alternatives that lost. They are the fastest way to find out *why*
something is the way it is (modular monolith, repeatable-only migrations, SSE outbox, zoneless
Angular, ...); `docs/architecture/adr/README.md` is the index.

- An accepted ADR is **not edited** when a decision changes. Write a new one, mark the old one
  `superseded by ADR-NNNN`, link both ways, and update the index.
- A change that reverses or materially narrows a recorded decision needs a new ADR as part of the
  same task — the code and the record must not disagree.
- Longer evaluations of a decision *not yet taken* are not ADRs; they sit one level up in
  `docs/architecture/` and are listed at the bottom of the ADR index.

## Handling Issues Found Outside the Current Task's Scope

If you notice a bug or problem while working on a task that is **not caused by your current
work** (pre-existing, unrelated to the change you're making):
- **Small and related to the task** (e.g. a nearby off-by-one, a stale comment, a minor layout
  glitch touched by your change): fix it inline as part of the same task.
- **Bigger or unrelated**: don't fix it inline — file a GitHub issue (`gh issue create`) so it can
  be tackled separately, and mention it to the user rather than silently expanding the task's scope.

**GitHub issues are written entirely in English — title and body both.** The application's UI,
routes and user guide are German, and some older issues carry German titles, so it is easy to
follow the wrong example: don't. Quoting German UI strings, route paths or identifiers inside an
English issue is fine and expected (e.g. the "Keine Duplikate gefunden!" empty state) — it's the
prose that stays English. The same goes for PR titles and descriptions, which additionally follow
[Commit Conventions](#commit-conventions).

## Code Conventions

**Documentation describes current state, not history:** CLAUDE.md, module `README.md` files, and
code comments should describe the codebase as it is now, not narrate how it got there. Avoid
phrasing like "moved here from X", "used to live in Y", "originally implemented as Z", or "was
X, now Y" — write the current fact plainly instead (e.g. "the `user` module's login-attempts
screen" rather than "the login-attempts screen, moved here from `settings`"). Git history/blame
and commit messages are the place for that "why did this change" context, not the docs describing
present behavior. This applies to edits made *during* a task too, not just the end state — don't
describe a rename/move you just made as a transition in the docs you're updating for it.

**Template flow-control (project convention):**
- Prefer the repository flow-control-syntax for templates instead of Angular structural directives (*ngFor, *ngIf).
- Use `@for (...) { ... }` and `@if (condition) { ... }` for iteration and conditional rendering in templates to ensure consistent parsing and tooling in this codebase.
- Avoid using `*ngFor` / `*ngIf` unless interacting with third-party examples; convert new code to the flow-control-syntax.


### Backend (Kotlin)
- Package structure: `at.wrk.tafel.admin.backend.modules.<module>.<subpackage>`
- Controllers: Suffix with `Controller`, return response models
- Services: Suffix with `Service`, mark internal services in `internal/` package
- Entities: Suffix with `Entity`, located in `database/model/`
- Repositories: Suffix with `Repository`, use Spring Data JPA
- Models: DTOs bound to a REST endpoint follow the naming convention in [API
  Structure](#rest-dto-naming-convention) below; `Model`/`ResponseModel` filenames (not type names)
  remain fine for the file a DTO group lives in (e.g. `HouseholdResponseModel.kt`)
- Use constructor injection for dependencies
- Use `@Transactional` on service methods that modify data
- Converters in `internal/converter/` package convert entities to models

### Frontend (TypeScript/Angular)
- Use standalone components (not NgModules)
- Component selectors: `tafel-<component-name>`
- Services: Suffix with `.service.ts`
- API services: Suffix with `-api.service.ts`, located in `app/api/`
- Resolvers: Suffix with `-resolver.component.ts`
- Use `inject()` function for dependency injection in components
- Use `HttpClient` for API calls, typed with interfaces
- Reactive forms for all form handling
- Custom validators in `common/validator/`
- Date and time fields are `matDatepicker` / `matTimepicker` inputs, never `<input type="date">` or
  `type="time"` — a native one is formatted by the language the browser runs in, not by the
  application's locale. `common/date/` holds the adapter (`dd.MM.yyyy`, 24-hour `HH:mm`) and three
  rules that fail silently when forgotten: import `MatDatepicker`/`MatDatepickerInput`/
  `MatDatepickerToggle` rather than `MatDatepickerModule`, give a dialog `provideTafelDateAdapter()`
  in its own `providers`, and list `ParseErrorRefreshDirective` next to a picker bound with
  `[formField]`. See [ADR-0068](docs/architecture/adr/0068-date-and-time-fields-are-material-pickers-with-an-adapter-of-their-own.md)

**Signal-Based Patterns:**
- Use `input()` / `input.required()` for component inputs (not `@Input`)
- Use `output()` for component outputs (not `@Output`)
- Use `signal()` for local component state
- Use `computed()` for derived state (not methods)
- Use `effect()` in constructor for side effects (not `ngOnInit`)
- Use `viewChild()` / `viewChildren()` for template queries (not `@ViewChild`)
- Use `toSignal()` to convert Observables to Signals
- Use `resource()` for data fetching with automatic loading/error states
- Read signals in templates with `()` - e.g., `@if (loading())`
- Application runs in **zoneless mode** - no `ngZone.run()` needed

## Commit Conventions

Commit subjects and PR titles **must** follow [Conventional Commits](https://www.conventionalcommits.org):
`<type>[optional scope][!]: <description>`, e.g. `feat: add sortOrder support to Shelters`,
`fix(customer-pdf): correct address block overflow`.

- type is one of `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`,
  `chore`, `revert`
- description doesn't start with an uppercase letter and doesn't end with a period
- full header (the whole subject line) is at most 200 characters
- use `!` after type/scope (e.g. `feat!:`) for a breaking change, not a `BREAKING CHANGE:` footer

This is not just style: `.github/workflows/subflow_release.yml`'s `version` job
(`paulhatch/semantic-version`) derives the next release's version (patch/minor/major) straight
from these commit types since the last git tag — `feat`→minor, `!`/`BREAKING CHANGE:`→major,
anything else (including `fix`/`perf`)→patch, which is that action's implicit default level.
A malformed subject means a release mis-bumps or silently falls back to a patch bump.

It's enforced three ways, all with identical rules, so nothing that passes one fails another:
a `commit-msg` hook (`.githooks/commit-msg`, active once `git config core.hooksPath .githooks`
has been run in this clone), the `commitlint` CI job on every PR (lints individual commits), and
the `pr-title-lint` CI job on every PR (lints the PR title itself — needed because this repo
squash-merges with the PR title becoming the final commit, per `squash_merge_commit_title:
PR_TITLE` in the repo settings, so the title is what the `version` job actually sees, not the PR's
individual commits).

When committing on this repo's behalf, write commit messages and PR titles in this format
without being asked. This is easy to miss in practice, so treat it as a hard checklist item:
before opening or editing a PR, and whenever a CI failure turns out to be
`pr-title-lint`/`commitlint`, check the PR title and commit subjects against these rules yourself
rather than waiting for CI to flag it.

## API Structure

**HTTP Requests Collection (`_http-calls/`):** Before inspecting controller source code, check the `_http-calls/` folder for sample HTTP calls (`.http` files) organized by feature area (customers, distributions, routes, users, etc.). These provide quick insight into request/response shapes, query parameters, and authentication patterns. Use them as a first reference, but always verify against the actual controller endpoints when needed — the `.http` files may not cover every endpoint or edge case.

The backend exposes REST APIs under `/api/` prefix. Update-by-id endpoints use `PUT`, create
endpoints return `201`, delete endpoints return `204` — this is a project-wide convention, not
just a pattern that happens to repeat. Live updates for a resource are an `SseTopic` bean next to its controller (e.g.
`DistributionController` + `DistributionSseTopic`) on the one event stream every tab holds,
`GET /api/sse/events?topics=...` ([ADR-0063](docs/architecture/adr/0063-one-event-stream-per-tab-with-topics.md)) -
not an endpoint of its own; the topic name stays stable even as the REST resource's base path changes.

### REST DTO naming convention

Every type that appears directly in a controller method's signature (a `@RequestBody` parameter,
or the return type once `ResponseEntity<T>`/`PagedResponse<T>`/`XxxListResponse` is unwrapped to
`T`) gets one of exactly three suffixes, decided by how that type is actually used across the API
— not by guessing what "feels" like a request or response:

1. **`Request`** — the type is bound to `@RequestBody` somewhere. If the identical type is *also*
   directly returned (the old "reuse the domain model for both directions" pattern), split it into
   a same-named `XxxRequest`/`XxxResponse` pair rather than reusing one bare type for both (e.g.
   `Car` → `CarRequest`/`CarResponse`, `Household` → `HouseholdRequest`/`HouseholdResponse`). This
   is deliberate churn: it decouples the write and read wire contracts so either can evolve without
   dragging the other along, even though the two classes are field-for-field identical on day one.
2. **`Response`** — the type is returned directly from an endpoint (never a request body) and is
   not merely a list element (see `Item` below). Covers both full resources with no request-body
   counterpart (`Employee` → `EmployeeResponse`) and bare action-result types (e.g.
   `StatisticsResponse`, `DistributionCloseResponse`).
3. **`Item`** — the type is *only* ever the element type of a `PagedResponse<T>` or an
   `XxxListResponse`'s `List<T>` — it never appears as a request body and is never itself returned
   as a standalone single-resource response (`Route` → `RouteItem`, `Child` → `ChildItem`). A type
   that already has a dedicated create/update response role
   (e.g. `HouseholdNoteItem`, created via `POST` and also listed via `PagedResponse`) keeps the
   `Item` suffix rather than splitting into `Request`/`Response` — the "is it ever a request body"
   test is what actually matters, not "does some endpoint return one instance of it directly."

Two established generic wrappers are exempt from all of the above and keep their existing names:
`PagedResponse<T>` (`common/api/PagedResponse.kt`) for paginated lists, and a per-resource
`XxxListResponse` for non-paginated full-list responses.

**Nested value objects** that are embedded fields inside a `Request`/`Response`/`Item` type but are
never *themselves* bound to a controller signature (not a request body, not a controller's direct
return type, not the direct element type of a list endpoint) keep their plain domain name — no
suffix. Examples of single embedded values that stay bare: `Person`, `HouseholdAddress`,
`HouseholdIssuer`. Examples of repeatable-record types that take the `Item` suffix instead:
`HouseholdNoteItem`, `ShelterContactItem`, `StaticValueItem`. Enums never take a suffix.

When a service method needs to operate on data that's structurally identical across a
`Request`/`Response` split (e.g. validating a household's persons list, which exists on both
`HouseholdRequest` and `HouseholdResponse`), prefer taking the narrower shared shape (a
`List<Person>`, not a `Household`) over adding overloads or a shared supertype — see
`HouseholdService.validate`/`mapToValidationPersons`.

A collection endpoint that supports a free-text search term is `POST .../search` with the term (and
any paging/sort/filter fields) in the request body, never `GET .../?searchInput=...` — a search term
is, in practice, a person's name, and a query string ends up in the never-rotated `access.log`, the
browser's history and support-mail context with no way to keep it out short of never putting it in a
URL at all (GDPR gap G25, issue #3506/#3703; see [ADR-0057](docs/architecture/adr/0057-search-endpoints-take-their-terms-in-a-post-body.md)).
This applies specifically to a *search* — `GET .../{id}` for a single resource and a plain,
term-less `GET` listing are unaffected.

- `/api/mfa`: the caller's own two-factor authentication, three methods usable side by side (authenticator app/TOTP, a code by e-mail, and passkeys) — `GET` status, `POST /setup` + `/enable` (app), `POST /email/setup` + `/email/enable` (e-mail), `POST /disable` (`{method, code}`), and `POST /verify` plus `POST /email/send`, the calls a session that has passed the password but still owes its code may make. `MfaPendingFilter` refuses everything else to such a session — and, when `tafeladmin.mfa.required` is on and the user has none, everything except setting one up. `DELETE /api/users/{id}/mfa` is the administrator's reset (see [ADR-0058](docs/architecture/adr/0058-two-factor-authentication-gates-the-session-not-the-page.md)). A completed session that adds a second method (`/enable`, `/email/enable`) hands in `currentCode` of one it already has, and the same rule covers the account's e-mail address while the e-mail method is on - see [ADR-0059](docs/architecture/adr/0059-second-factor-changes-need-an-existing-second-factor.md). Passkeys are the third method (`POST /passkey/setup` + `/passkey/enable`, `/passkey/{id}/disable`) and can be the only one a user has; `POST /passkey/options` + `/passkey/verify` complete a login with one (the other two calls a session that owes its second step may make). Where a change takes `currentCode`/`code`, a user proves a passkey instead with `currentCredential`/`credential`, the answer to `/passkey/options`. The site a passkey belongs to is the host the request came in on, not a setting - see [ADR-0074](docs/architecture/adr/0074-passkeys-are-a-second-factor-of-their-own.md)
- `/api/password-reset`: "Passwort vergessen?" — `POST /request` (`{identifier}`, always `202`) and `POST /confirm` (`{token, newPassword}`; `204`, `400` for a refused password, `410` for an unknown/expired/used link). Both are reached without a session (`publicEndpoints`, CSRF-exempt, rate-limited per address). The mailed link carries a hashed, single-use token in the URL fragment and is built from `tafeladmin.server.publicUrl`, never from the request; without that or without `tafeladmin.mail` the feature is off and `/api/config/public`'s `passwordResetAvailable` hides the login page's link (ADR-0072)
- `/api/email-change/confirm`: confirms a changed own e-mail address with the token from the link mailed to the previous address (`{token}`; `204`, or `410` for an unknown/expired/outdated link). Public like the password reset; `PUT /api/users/account` turns a change from one address to another into such a request (`pendingEmail` in the response) wherever links can be mailed - a first address and removing it apply at once (`EmailChangeService`, ADR-0072)
- `/api/users`: User management. Search is `POST /api/users/search`; `POST /api/users/login-attempts/search`
  is the separate login-attempts (`anmelde-versuche`) search. `GET /api/users/info` also carries the
  caller's light/dark `theme`, which `PUT /api/users/theme` changes (stored in `user_preferences`).
  `GET`/`PUT /api/users/account` is the caller's own record for the "Meine Daten" tab — the `PUT` takes
  name and e-mail only, never username, personnel number, password or permissions
- `/api/households`: Household (customer) CRUD operations — the frontend's `customer-api.service.ts` calls this and translates to/from the old flat `CustomerData` shape; every other frontend file still just sees `CustomerData`. Search is `POST /api/households/search`; `POST /api/households/{id}/lock`, `/unlock`, `/prolong` and `/deactivate` are the detail screen's quick actions, none of which takes the household record in its body (so they work on a household whose stored data is incomplete), `GET /api/households/locked` lists every locked household for the "Gesperrte Kunden" screen and `POST /api/households/{id}/lock-review` confirms that an open-ended lock stays (restarting its review interval, issue #3763)
- `/api/households/{householdId}/notes`: Household notes
- `/api/households/{householdId}/ticket`: Current ticket for a household in the active distribution
- `/api/distributions`: Distribution management (live updates via the `distribution` topic, see `/api/sse/events`)
- `/api/distributions/ticket-screen`: Ticket screen control (live via the `ticket-screen` topic)
- `/api/countries`: Country list
- `/api/employees`: Employee management. Search is `POST /api/employees/search`
- `/api/scanners`: Scanner registration (results via the `scanner-results:{scannerId}` topic)
- `/api/routes`: Route management
- `/api/food-categories`: Food category management
- `/api/food-collections`: Food collection recording (nested under `/routes/{routeId}` and `/routes/{routeId}/shops/{shopId}`)
- `/api/cars`: Car management
- `/api/shelters`: Shelter management
- `/api/audit`: Audit trail — the whole log (filterable), `/filter-options` for the filter dropdowns, and `/households/{householdId}` for one household's "Verlauf" tab. Read-only by design; behind the `AUDIT_LOG` permission
- `/api/settings`: Application settings; `GET /api/settings/pending-deletions/{users,households,employees}` list (paged, administrators only) what the retention jobs will delete soon (the target of the daily `RETENTION_EXPIRING` push reminder)
- `/api/support`: Mails an in-app support request (title, text, and the browser's `clientContext`) to the configured support addresses
- `/api/client-errors`: Logs one client-side error (message, page, user agent) to `app.log` as it happens, rate-limited per IP; behind `isAuthenticated()`, no dedicated permission
- `/api/notifications`: the caller's bell — `GET` the merged list plus unread count, `POST /{kind}/{id}/read` and `/read-all`; `isAuthenticated()`
- `/api/announcements`: CRUD for the messages shown in every user's bell; `ADMINISTRATOR` only (frontend screen `einstellungen/ankuendigungen`)
- `/api/config`: Deployment-wide frontend config — running version, build time, optional-feature flags (live via the `config` topic). `/api/config/public` serves the environment label alone and is the one config endpoint reachable without a session (the login page needs it)
- `/api/data-subject-requests`: the central "Datenauskunft" screen — `POST /search` across households, user accounts and employees; `/export` for the combined GDPR takeout ZIP and `/delete` for the erasure of one or more selected matches. Behind `DATA_SUBJECT_REQUESTS`, additive to `CUSTOMER`/`USER_MANAGEMENT`/`SETTINGS`

Authentication: Basic HTTP auth at `POST /api/login` opens a login session - a row in `spring_session` (Spring Session JDBC), its id in the `tafel-admin-session` cookie (ADR-0070). Session attributes are strings only (`TafelSessionAttributes`; never a serialized object of our own classes, which a later version might fail to read), and the `Authentication` is rebuilt from them per request (`TafelSessionAuthConverter`/`TafelSessionAuthProvider`). `UserSessionService` is what opens, changes and ends sessions: logout ends the current one, "Mein Konto" > "Sitzungen" (`GET`/`DELETE /api/users/sessions`) one or all others, `DELETE /api/users/{id}/sessions` (`USER_MANAGEMENT`) all of an account's; a new password, disabling, renaming or deleting an account end them too. A user with two-factor authentication switched on gets a session that grants nothing until the code was handed in (`TafelSessionAuthProvider`/`MfaPendingFilter`, ADR-0058); `tafeladmin.mfa.required` (operator config, hot-reloaded) makes it mandatory for everyone.

## Special Considerations

- **Every push to `main` is released to prod** (`release.yml`, ADR-0081) - there is no release branch and
  no manual release step. Two parts with a concurrency group each: `verify` (`subflow_verify.yml`:
  build, unit tests, e2e) is cancelled by a newer push, so of several merges only the last one is
  released, with the others in it; `release` (`subflow_release.yml`: version, image, GitHub release,
  deploys) runs one at a time and is never cancelled, and counts the version only once it has its turn.
  Never move the version into `verify` or let a push cancel `release`: that is what keeps one version
  number on one commit, built and deployed. The other jobs only report. To release a fix for a failed
  run, push to `main` or re-run its failed jobs; re-running an older commit is refused.
- **Prod Deploys Without Downtime**: `deploy-prod` in `.github/workflows/subflow_release.yml` runs with
  every release - there is no deploy window. The server keeps two slots for the prod
  application: a deploy starts the new version in the free one, points nginx at it once
  `/actuator/health` reports `UP`, then stops the old one, which answers what it still has in
  progress (see Graceful Shutdown below). A version that never becomes healthy is removed and prod
  keeps running the old one, so a failed deployment means "not deployed", not "down". The
  mechanics live in the infrastructure repository (`deploy_admin.sh`); dev and test are stopped and
  started. What this asks of the application: **for about half a minute per deploy two versions run
  against one database**, and the new one has already run its Flyway migrations (they run on boot).
  A migration the previous release cannot work with - a dropped or renamed column it still reads, a
  constraint it violates - breaks requests on the old version for that window. See
  [ADR-0069](docs/architecture/adr/0069-prod-is-deployed-without-downtime-and-without-a-deploy-window.md).
- **Workflow token permissions**: every workflow declares `permissions: contents: read` at the top,
  and a job that needs more lists exactly that. A reusable workflow's job can never hold more than
  the calling job grants, so a new permission in a `subflow_*.yml` needs adding to the job that
  calls it in `pull_request.yml` and `release.yml` as well (for a job in `subflow_release.yml`, also to
  the `release` job calling that). A missing grant fails the whole run at startup, and only for the
  workflow that was triggered, so a pull request's pipeline says nothing about the release. Every checkout sets `persist-credentials: false`,
  which keeps the token out of reach of build scripts; a job that has to push would opt back in.
- **The Server Pulls Its Deployments**: `subflow_deploy.yml` only moves the image tag named after the
  environment (`dev`/`test`/`prod`) to the version; the server checks the tags every minute and deploys
  a moved one (`pull_admin.sh` in the infrastructure repository). A green deploy job means
  "published", not "running" - a failure on the server shows up in its healthchecks. No other
  workflow may push these three tags, since that alone deploys. See ADR-0080.
- **Deploys run in GitHub Environments**: `subflow_deploy.yml`'s job declares
  `environment: ${{ inputs.environment }}` — one name for both the image tag the server follows and the
  GitHub environment the deployment is recorded against. `dev`/`test`/`prod` are the only three, all
  without protection rules: **every deploy is automatic**, none waits for an approval, and there is
  no supported way to deploy a chosen build to a chosen environment by hand (re-running a run's
  deploy job redeploys that run's image, which covers "put this build back"). A pull request deploys
  to dev, `main` to dev, test and prod — so dev is last-writer-wins, and
  its resting state between pull requests is what `main` holds. Each deploy job carries its
  environment's `concurrency` group (`dev-environment`/`test-environment`/`prod-environment`), so two
  runs can't deploy the same environment at once. A new deploy target needs its environment created
  in the repository settings too; an `environment` naming one that doesn't exist is auto-created
  *without* protection rather than failing. See ADR-0043.
- **Path-Aware Pipeline**: `pull_request.yml` gates every job on what the change
  actually touches. `subflow_changes.yml` classifies the changed files into backend / frontend /
  docker image (a change under `.github/workflows/` counts as all three, since only running the
  pipeline proves a pipeline change), and the pipeline skips the jobs that can say nothing about it.
  So a docs-only change — or a PR title/description edit, which re-triggers the workflow with
  unchanged commits — runs nothing but `commitlint`/`pr-title-lint`, and a run showing build, test,
  e2e and deploy as *skipped* is the intended outcome, not a broken pipeline. The backend unit test
  is gated only on a pull request (ADR-0056): the Sonar analysis consumes its jacoco report, so
  every push to `main` runs it whatever changed, and only a pull request that cannot touch the
  backend skips it — which is why `subflow_sonar.yml` tolerates that report being missing.
  `release.yml` is deliberately ungated: every push to `main` gets a new version tag, image and userguide
  PDF, and the diff of one push would miss the commits of a cancelled run before it.
  Two jobs are gated on *who* opened the pull request rather than on what it touched: `deploy-dev`
  and, with it, `build-push-image` are skipped for Renovate and Dependabot, since a pull-request
  image exists only to be deployed to dev. And `lighthouse` doesn't run on a pull request at all (ADR-0055).
- **Light and dark theme**: `ThemeService` puts `dark-theme` on `<html>`; `assets/theme-init.js` does the
  same before first paint (a separate file, since the CSP allows no inline script). `scss/_dark-theme.scss`
  is everything the dark theme does: Material's `--mat-sys-*` tokens, the Tailwind palette variables
  (neutrals and the 50-300 tints are swapped, the saturated 500-900 steps are not, so `bg-red-600
  text-white` stays a red button) and lightened *text* in those steps. So a screen needs no `dark:`
  variant, but it has to follow two rules: a surface is `var(--tafel-surface)` (or one of the other
  `--tafel-*` variables in `_theme.scss`), never `bg-white` or a literal colour, and text on a surface
  that is dark in both themes (the sidebar, the error pages) uses `text-white/NN`, not a gray step,
  since the gray steps flip. Canvas drawing (Chart.js) reads `chartColors()` instead of a stylesheet.
- **Accessibility is gated three times, and no one of them replaces another.**
  1. `eslint.config.js` extends `angular.configs.templateAccessibility` for `**/*.html`, so
     `ng lint` (the `lint-frontend` CI job, which already covers `src/**/*.html`) fails on a click
     handler that nothing can focus, an unassociated `<label>`, a missing `alt`, an invalid
     `aria-*`, and so on — at authoring time, over every template of every component. What it does
     not do is compute accessible names: an input with neither a label nor an `aria-label` is not
     an error to it.
  2. The `lighthouse` job's `pages` sweep enforces axe at score 1 against a real backend, so it
     does compute real accessible names — but only over what a route renders for the e2e fixtures
     on load: it never opens a dialog, never expands a panel, never switches a tab and never sees
     a component no route in its matrix reaches. It also runs **only on `main`**,
     not on a pull request (ADR-0055), so it is the one layer here that reports after the merge
     rather than on the change itself.
  3. `cypress/support/accessibility.ts` runs axe inside the e2e suite (`cypress-axe`), at the
     states the specs navigate to — which is the only place a control that exists solely after an
     interaction gets audited at all. `cy.checkDialogAccessibility()` /
     `cy.checkMenuAccessibility()` cover an open overlay, `cy.checkAccessibility(context)` a page
     region (`MAIN_CONTENT` for the route's own content). Scope a check to the fragment the
     interaction produced rather than the whole document — a failure then says which control it
     came from, and a defect in the initial render stays the sweep's to report. A new dialog,
     inline-edit state, non-default tab or expanded panel needs an assertion here; nothing derives
     them automatically. See ADR-0039.

  Where a rule is a genuine false positive (a clickable card whose keyboard path is a button
  nested inside it), disable it on that line with a comment saying why — never by relaxing the rule
  for the whole project. Note the disable directive's rule names must sit on one line; prose after
  them is parsed as part of the rule name unless separated by `--`.
  A heading's level is chosen for where it sits in the document outline, never for how big it
  renders — `tafel-h1`..`tafel-h6` in `_theme.scss` carry the sizes, so `<h2 class="tafel-h5">` is
  the page's second level at an `h5`'s size. Screens behind the login have no page heading of their
  own; the shell renders the route title as the one `h1`.
- **Page Performance Gate**: the `lighthouse` job (`subflow_lighthouse.yml`) runs Lighthouse CI over
  the built frontend and **fails** when a threshold is crossed. It runs from `release.yml`, on
  every push to `main` — **not on a pull request**, so a red Lighthouse
  run reports on something already merged; see
  [ADR-0055](docs/architecture/adr/0055-lighthouse-runs-after-the-merge-not-on-every-pull-request.md)
  for why, and what carries the accessibility load on a pull request instead. It is not a dependency
  of the deploy jobs. What it measures is
  [ADR-0036](docs/architecture/adr/0036-page-performance-index-in-the-pipeline.md). Two jobs, two
  questions:
  - `shell` audits the login page served straight from the `frontend-dist` artifact by lhci's own
    static server — no backend, no database. This is where the **performance score, metric ceilings
    and transfer-size budget** are enforced, on the payload every route pays before rendering
    anything. Thresholds and their measured baselines live in
    `frontend/src/main/webapp/lighthouserc.cjs`.
  - `pages` audits **every route, desktop and mobile**, against a real backend (`e2e` profile,
    Postgres service), sharded across parallel matrix jobs. **Accessibility is enforced at 100**
    here; performance is reported rather than gated, because an authenticated screen renders
    whatever the e2e fixtures hold. Route list, shards and form factors are the matrix in
    `subflow_lighthouse.yml`; assertions are in
    `frontend/src/main/webapp/lighthouserc.pages.cjs`. **A new route has to be added to that matrix**
    — nothing derives the list automatically.

    The `e2etest` session is written into the **browser's cookie jar** by `lighthouse-session.cjs`
    (lhci's `puppeteerScript` hook), not sent as a header: Chrome rebuilds every request's `Cookie`
    header from that jar, so a cookie set through Lighthouse's `extraHeaders` never arrives and the
    application would redirect every route to the login page — passing every threshold while
    grading the login page over and over. `disableStorageReset` keeps Lighthouse from clearing the
    cookie again, and the job's "Verify the sweep was authenticated" step fails when a page ends up
    at a URL other than the one it was sent to, so that failure mode cannot come back silently.

  Every job uploads its HTML/JSON reports (`lighthouse-reports-<shard>-<formFactor>`, and
  `lighthouse-reports-shell`) and writes its scores into the job summary, on failure too.
  `angular.json`'s production `budgets` are the deterministic second layer — note they bound only
  what the builder labels "initial", which is *not* the whole eager payload (see
  [#3121](https://github.com/wrk-tafel/admin/issues/3121)).
- **Initial Administrator**: a deployment against an empty database has no way in — every account is
  created by an existing administrator. `InitialAdminUserService` (an `ApplicationRunner`) closes
  that by creating one `ADMINISTRATOR` account with `passwordChangeRequired` **while the `users`
  table is completely empty**, and doing nothing otherwise; the password comes from
  `tafeladmin.setup.initialAdmin.password` or, unset, is generated per installation and logged once
  at WARN. Disabled in integration tests (`src/test/resources/application.yml`) so they don't see a
  user they didn't create. See ADR-0035 and the README's "New Installation".
- **Distribution State**: Many features require an active distribution (started but not ended). The backend enforces this via the `@TafelActiveDistributionRequired` marker annotation, checked by a global `HandlerInterceptor` (`TafelActiveDistributionRequiredInterceptor`, not an AOP aspect) registered for all controllers; the frontend uses the `tafelIfDistributionActive` directive.
- **Customer Duplicates**: The system detects potential duplicates based on lastname, firstname, and birthdate. Review duplicate candidates before creating customers. Merging duplicates is a real field-by-field picker plus person/note/distribution-history re-parenting (`HouseholdMergeService`, `views/customer-merge/`), not a deletion - see the household module README.
- **Fuzzy Search**: the customer, user and employee search screens each have one free-text box
  (`searchInput`) rather than per-field inputs, sent as a `POST .../search` request body rather than
  a query parameter (ADR-0057). All three match against a denormalized `search_text` column that a
  database trigger keeps in sync (`R__00088_fulltext_search.sql`, `R__00134_...`) — for a household
  that covers its number, the names, birth dates (`DD.MM.YYYY`) and employers of *all* its persons,
  address, phone and e-mail; for a user, username, personnel number, name and e-mail; for an
  employee, personnel number and name. The text is *folded* (lower-cased, diacritics stripped, `ß` →
  `ss`) by the SQL function `fold_search_text`, and the term is folded by the very same function
  through `SearchTermNormalizer` (one query per search) — never fold in Kotlin, or the two drift
  apart (ADR-0071). Two modes are OR'd: `like '%term%'` for the verbatim hit and the `pg_trgm`
  operator `term <<% search_text` for typo tolerance, both served by the GIN index (a
  `strict_word_similarity(...) >= x` call would not be, ADR-0078), with results ranked
  verbatim-first — see `SearchTextSpecs`. The driver/co-driver picker asks for verbatim matches only
  (`verbatimOnly`), since it auto-selects a single hit. The cutoff is
  `tafeladmin.search.similarityThreshold`, read per request so it can be tuned without a restart:
  `SearchTermNormalizer` sets it for the transaction, which is why it refuses to run outside of one.
  Note the trigger is the only thing maintaining `search_text`: a new searchable column on
  `households`/`persons`/`users`/`employees` has to be added to those trigger functions too, or it
  silently won't be findable.
- **Income Validation**: Customer income is validated against configurable limits. The validation
  logic is in `IncomeValidatorService`. Its limits come from `static_values`, read once per
  validation run into an `IncomeRateCard` and resolved from memory afterwards — `validateAll` shares
  one card across a whole batch, so `getHouseholdsAboveLimit` measures every household against the
  same limits and the same date. **Nothing caches those rows** (there is no cache anywhere in the
  codebase, and no `CacheManager` bean): a cache in front of this table meant an administrator's edit
  took effect on the editing instance only, with a silently wrong eligibility answer everywhere else
  — see ADR-0048 before reaching for `@Cacheable` here.
- **PDF Generation**: Uses XSL-FO templates in `backend/src/main/resources/pdf-templates/`. PDFs are
  generated via Apache FOP. `PDFService` holds two things per process, because building either is
  expensive and their input is immutable: the `FopFactory` (extracting the bundled fonts to disk),
  and one compiled `Templates` per stylesheet (parsing its whole `xsl:include` tree). The
  per-call parts are the `Transformer` created from those `Templates` and the `Fop` itself — neither
  is thread-safe, and the shared FOP configuration a `Fop` is built from is a DOM tree that caches
  its own traversal state, so that construction happens under a lock while the rendering does not.
  Note this is memoization of classpath resources, which cannot change while the application runs —
  it needs no eviction, no TTL and nothing that reaches a second instance. It is not a precedent for
  holding on to anything a user or operator can edit; that is what ADR-0048 rules out for
  `static_values` above. `PdfWarmup` (an `ApplicationRunner`) fills both at startup —
  compiling every `/pdf-templates/*/*.xsl` and rendering `warmup/warmup-document.xsl` once — so the
  first user's PDF doesn't pay several seconds for it (issue #3945); a failure there is only logged.
- **Mail Templates**: Thymeleaf templates in `backend/src/main/resources/mail-templates/`. Golden
  reference files in `src/test/resources/mail-references/` are compared byte-for-byte by
  `MailTemplateRenderingTest`, so a new/changed template needs its reference regenerated — and keep
  data with newlines out of those comparisons, git's line-ending normalization rewrites them.
- **Ticket System**: Customers receive ticket numbers during distributions for organized food collection.
- **Scanner Integration**: Supports handheld scanners for customer check-in via QR codes.
- **Scanner Folder**: Optional per deployment — a NAS share a physical document scanner writes to,
  offered as a second document source on a customer's documents tab. Switched on by
  `tafeladmin.storage.scannerPath` plus the `tafeladmin.features.scannerFolderEnabled` kill switch;
  `TafelAdminStorageProperties.scannerFolderAvailable` is the single rule both sides go by, enforced
  server-side by `ScannerFileService` and reported to the frontend as `/api/config`'s
  `scannerFolderEnabled` so the UI can hide a source the backend would refuse to serve. Both
  settings can be flipped on a running deployment — see Config Hot-Reload below. A file nobody
  imports or deletes doesn't stay there forever: `ScannerFileCleanupService` deletes it after
  `tafeladmin.storage.scannerFileRetention` (7 days by default, GDPR gap G18), and `push`'s
  `ScannerFileExpiryReminderService` warns `CUSTOMER_DOCUMENTS` holders before that happens.
- **Config Hot-Reload**: the **whole** configuration is re-read while the application runs — not just
  `tafeladmin.*`. Production's settings come from an operator-managed `config.yml` bind-mounted into
  the container (`-Dspring.config.additional-location`, see `_build/Dockerfile`), and
  `ConfigFileReloadService` polls the config files the app was started with; on a change it runs
  Spring Cloud's `ContextRefresher` (`spring-cloud-context` — the *only* Spring Cloud artifact here:
  no config server, no config client, no bus), which re-reads them through Spring Boot's own
  config-data pipeline and re-binds every `@ConfigurationProperties` bean **in place**, Spring's own
  included. What limits the effect is not the property's prefix but whether anything already
  consumed it — see the first two points below. Things to keep in mind when touching this area:
  - `TafelAdminProperties` and its nested classes are mutable JavaBeans with no-arg constructors on
    purpose. A Kotlin primary constructor with parameters makes Spring Boot deduce value-object
    binding, which silently turns rebinding into a no-op — don't "clean them up" into data classes.
  - Consumers must read the properties **per use**, not copy a value into a field at construction.
    A value that has already been baked into another bean keeps what it was built with and still
    needs a restart — that's why `spring.datasource.url`, the Tomcat connector settings, the
    security filter chain and `tafeladmin.push.vapid*` don't change on a reload, while
    `tafeladmin.features.scannerFolderEnabled` does. A value can also be *half* live:
    `tafeladmin.storage.maxDocumentSize` is re-read per upload, but the servlet container's
    multipart ceiling derived from it (`MultipartConfig`) is fixed at startup, so lowering the limit
    takes effect at once and raising it past that ceiling does not.
  - `@Value` is **not** refreshed — it is resolved once when the bean is constructed. The one place
    that uses it (`FlywayImportTestdataCallback`'s `tafeladmin.testdata.enabled`) is a startup-only
    concern and correct as it is, but don't reach for `@Value` for anything meant to be reloadable;
    use `@ConfigurationProperties`.
  - `ApplicationProperties` (`security.*`) is intentionally *not* reloadable — it stays a
    constructor-bound data class, so a session lifetime or lockout policy never changes under logins
    already in flight. `LoginAttemptService` and `UserSessionService` read it per call, which looks
    live but isn't; see its KDoc.
  - Nothing is `@RefreshScope`d and `spring.cloud.refresh.extra-refreshable` is unset, so a refresh
    destroys no beans: the Hikari pool and `SseOutboxListenerService`'s dedicated `LISTEN sse_outbox`
    connection survive it untouched. `ConfigRefreshSideEffectsIT` locks that down — re-creating that
    listener would close the connection under its blocked reader (issue #2985) and silently kill
    every open SSE stream. That connection closes itself and nothing else ever closes it, which is
    also why `SseOutboxListenerService.cleanup()` only cancels the job instead of waiting for it.
  - `tafeladmin.configReload.enabled: false` switches the whole mechanism off; it is read at startup
    only. `tafeladmin.configReload.cron` (default `*/5 * * * * *`) is the poll schedule. It is a cron
    rather than an interval on purpose: this is the one scheduled job that must run on *every*
    instance, and a wall-clock boundary is what makes them pick a change up together instead of each
    on its own boot-time phase.
  - The frontend follows along: `ConfigChangePublisher` pushes the new `ConfigResponse` over
    `/api/sse/config`, and `ConfigApiService.observeConfig()` is a shared stream of the HTTP response
    plus that SSE feed — components must subscribe to it rather than reading the config once.
- **Audit Trail**: every change to a household, person, note, document, employee, user, user
  authority, passkey, static value or mail recipient is recorded in `audit_log` — who, when, and the old/new
  values as a `jsonb` diff. Written from a Hibernate flush-time listener (`database/common/audit/`) that buffers entries
  and writes them in `beforeCommit`, so a rolled-back transaction records nothing. Two things to keep
  in mind when touching this area:
  - **`AuditScope` is the whole allow-list.** Adding an entity there is all it takes to audit it —
    and adding one that is written thousands of times per distribution day (which is why
    `distributions_households` is excluded) is the mistake nothing catches.
  - **Bulk `@Modifying` queries and native SQL never reach a Hibernate event.** Those callers must
    report what they did via `AuditLogWriter.record` themselves, as `HouseholdMergeService` does for
    its re-parenting; nothing fails if a new one doesn't. This is the known cost of not using
    database triggers — see [ADR-0039](docs/architecture/adr/0039-audit-trail-as-an-append-only-log-written-by-the-application.md).

  `created_by`/`updated_by` on `BaseChangeTrackingEntity` are the separate, cheaper half: filled by
  Spring Data JPA auditing, they only ever answer "who last touched this row". `created_at`/
  `updated_at` are *not* audit infrastructure and must not be repurposed — several user-visible
  features read them as domain data (see the KDoc on `BaseChangeTrackingEntity`).
- **Real-time Updates**: Dashboard and ticket screen use SSE for live updates without polling.
- **Graceful Shutdown**: a stop takes no new requests and answers the ones in progress, for at most
  `spring.lifecycle.timeout-per-shutdown-phase` (`application.yml`; `application-local.yml` stops
  immediately). An open event stream counts as a request in progress and would hold every stop for
  that whole time, so `SseOutboxService.completeOpenStreams` ends all of them on
  `ContextClosedEvent`; the browsers reconnect. `GracefulShutdownIT` covers both halves against a
  real Tomcat. Anything else that keeps a request open for long needs the same treatment, and the
  container's stop grace period has to stay above the timeout.

## Profiles and Configuration

### Backend Profiles

**Default profiles** (in `backend/src/main/resources/application-<profile>.yml`):
- `local`: Development with local PostgreSQL (connection settings required in application-local.yml) and Mailpit for email (SMTP on port 1025, web UI on port 8025)
- `e2e`: E2E testing configuration with test user credentials
- `testdata`: Loads test data via Flyway callback for development

**Local development setup** (via `docker-compose.yml`):
```bash
# Start infrastructure (PostgreSQL, pgAdmin, Mailpit)
docker compose up -d
```

This starts:
- **PostgreSQL** on port 5432
- **pgAdmin** on port 5050
- **Mailpit** (SMTP on port 1025, web UI on port 8025)

**Important:** For local development, you need:
1. Docker infrastructure running (or PostgreSQL locally)
2. Database connection configured in `backend/src/main/resources/application-local.yml`
3. Backend running on port 8080 for frontend proxy to work

Frontend proxy configuration: `frontend/src/main/webapp/proxy.conf.json` proxies `/api` to `http://localhost:8080` during development.

## Claude Skills

This repository includes custom skills for Claude Code in the `.claude/skills/` directory:
- **fix-e2e**: Skill for debugging and fixing E2E test failures (automated workflow)
- **process-issue**: Implements a GitHub issue end-to-end (branch, implementation, tests, PR),
  then hands off to process-pr
- **process-pr**: Reviews and fixes an already-open PR, then babysits CI/SonarCloud until green
- **process-renovate**: Handles Renovate PRs

You can invoke these using `/fix-e2e`, `/process-issue`, `/process-pr`, `/process-renovate` in conversations.

## Common Tasks

### Adding a New Feature Module (Backend)
1. Create package under `modules/<module-name>/`
2. Add `package-info.java` with `@ApplicationModule` annotation
3. Create controller, service, and repository layers
4. Add entities in `database/model/<module>/`
5. Create Flyway migration for new tables
6. Add response models

### Adding a New Feature Module (Frontend)
1. Create folder under `modules/<module-name>/`
2. Create `<module>.routes.ts` with route configuration, giving every route a `title`
3. Add views in `views/` subfolder
4. Add reusable components in `components/` subfolder
5. Create API service in `app/api/<module>-api.service.ts`
6. Add resolvers if needed in `resolver/` subfolder
7. Register the module as a `loadChildren` child in `shell.routes.ts`
   (`app.routes.ts` only holds the screens reachable without a session)

### Creating a New Database Migration
1. Create file `backend/src/main/resources/db-migration/R__XXXXX_<description>.sql`
2. Use next available number for XXXXX (check current highest number in the directory)
3. Include IF NOT EXISTS clauses for repeatability
4. Test migration with clean database
5. **A brand-new entity table needs its own `<table>_seq` sequence in the same migration** (e.g.
   `create sequence if not exists <table>_seq start with 1 increment by 50 owned by <table>.id;`).
   Hibernate's `id.db_structure_naming_strategy` is `standard` here (see
   `R__00070_migrate_id_sequences.sql`), so every `@GeneratedValue` entity requires a matching
   `<table>_seq` — without it, inserts fail at runtime with `relation "<table>_seq" does not exist`.
   A MockK-based unit test with a mocked repository will not catch this; only a real Postgres run
   (an `*IT.kt` test via `TafelBaseIntegrationTest`, or manual testing) will.
6. **Never edit a migration that is already released to production — always add a new one.** Every
   script here is a Flyway *repeatable* migration, so changing one changes its checksum and Flyway
   re-runs it against databases where it long since ran; against a schema that has moved on, those
   statements fail and the application does not boot. This holds even when the edit looks purely
   cosmetic or like a tidy-up (removing an `add column` for a column that is being dropped again,
   reformatting, fixing a comment). To undo something an old migration did, write a new
   `R__XXXXX_<description>.sql` that does the undoing (e.g.
   `R__00087_drop_persons_in_shelter_count.sql` dropping a column `R__00044` added) and leave the
   old file byte-for-byte alone. The one exception is a migration added on the current branch and
   not yet merged/released — that one is still yours to edit.

### Adding a New Permission
1. Add permission to `UserPermissions` enum in backend
2. Update `application.yml` with permission description
3. Add permission check in controller with `@PreAuthorize`
4. Update frontend permission checks in guards and directives
5. Update user creation UI to include new permission