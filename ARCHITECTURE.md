# Architecture decisions

This document explains the main technical decisions in AI Career Assistant and the
trade-offs behind them. For an overview of features, setup and the module graph, see
the [README](README.md).

## 1. Multi-module Clean Architecture

**Decision.** The app is split into `app`, `core:*` and `feature:*` modules. Features depend
on `core:domain`, `core:ui` and `core:designsystem`, never on each other or on `core:data`.
The app module wires navigation between features and is the only place that sees every module.

**Why.** Enforced boundaries keep business logic out of the UI and make features independent;
Gradle builds and caches modules separately, so incremental builds stay fast.

**Trade-offs.** More build configuration, kept manageable by convention plugins in
`build-logic` (`careerassistant.android.feature`, `.library`, `.hilt`, `.room`). Cross-feature
navigation goes through callbacks that the app module supplies, e.g. a saved job match opens
the cover letter editor through `onWriteCoverLetter`.

## 2. A pure Kotlin domain layer

**Decision.** `core:domain` is a JVM module: immutable models, repository interfaces and use
cases. It also holds logic that must be identical everywhere: the CV text parser, the on-device
CV checker, merging the AI review into that check, recommendation planning and validation rules.

**Why.** Business rules are testable without Android and can't accidentally depend on framework
types. Use cases are small classes with one operation, injected into ViewModels.

**Trade-offs.** Some thin pass-through use cases exist (`ObserveJobMatchesUseCase`). We keep
them so ViewModels depend on one layer consistently.

## 3. UI state: one immutable state per screen

**Decision.** Each ViewModel exposes a single `StateFlow` of an immutable UI state (often a sealed
interface for Loading / NotFound / Success) and receives user actions as a sealed `Action`.
Composables are split into a stateful screen (gets the ViewModel) and a stateless content function
that takes state and an `onAction` lambda, which is what previews and UI tests use.

**Why.** Unidirectional data flow makes screens predictable. Screens observe Room through
`Flow`, so they update when data changes anywhere: saving a job match updates the Jobs tab
and the home screen.

**Details.** `stateIn(WhileSubscribed(5_000))` keeps upstream flows alive across configuration
changes but stops them in the background. One-off outcomes, such as "saved, navigate to the new
match", are fields in the state that the screen consumes, rather than a separate event channel.

## 4. Local-first persistence with Room

**Decision.** Everything the user creates is stored in Room: profile, CVs (with structured entries
and raw text), CV analyses, job postings and matches, interview sessions and messages, cover
letters and applications. Preferences live in DataStore.

**Why.** The app works offline and stays responsive, and nothing leaves the device unless an AI
request needs it.

**Migrations.** The schema is exported to `core/database/schemas`. Additive changes use Room
`AutoMigration` (v1→2 added CV analyses, v2→3 added AI fields); `MigrationTest` checks that
every version migrates to the current schema and that data survives. There is deliberately no
destructive fallback: losing a user's applications on update is worse than a crash caught in testing.

**Foreign keys.** Deleting a CV deletes its analyses but keeps job matches (their link is set
to null); deleting a job posting deletes its match. `TransactionRunner` makes multi-table writes
atomic without exposing Room to the data layer's callers.

## 5. The AI layer

**Decision.** Three layers with clear responsibilities:

1. **`AiProvider`** (`core:network`): turns a completion request into raw text. Implementations:
   `ProxyAiProvider` (Retrofit, HTTP errors mapped to failure kinds) and `DemoAiProvider` (`core:data`).
2. **`DefaultAiRepository`** (`core:data`): builds the prompt, calls the provider under a
   `RetryPolicy`, and parses the answer with `AiResponseParser` into domain models.
3. **Use cases** (`core:domain`): combine AI results with stored data and decide what happens
   on failure (fall back, keep the user's input, or offer a retry).

**Why.** The presentation layer depends only on domain types and `AiError`. Swapping or adding a
provider touches `AiModule` and nothing else.

**Prompts and parsing.** Every request carries the same data twice: as JSON inside `<data>` tags
in the prompt, and as a structured payload. Live providers use the prompt; the demo provider
reads the payload. Answers are validated rather than trusted: required fields must be present,
scores are clamped, lists are de-duplicated and capped. An unreadable answer counts as a
recoverable failure, because asking again usually fixes it.

**Retries.** Exponential backoff with "equal jitter" (1 s, 2 s, up to 8 s, three attempts),
`Retry-After` honoured when short, and no retries for refused requests or provider bugs.

**Fallbacks instead of dead ends.** CV analysis always stores a result: if the AI fails, the
on-device check is stored and the screen explains why. An interview answer is stored only
together with its evaluation, so a failed evaluation can be resent unchanged; a failed follow-up
question can be requested again without repeating the answer.

**Demo mode.** The default build needs no network or key. The demo provider uses transparent
heuristics: rule scores plus content checks for CV reviews; skill vocabulary, years and title
overlap for job matches; a curated question bank with follow-ups and observable answer qualities
for interviews; tone templates filled with the CV's own facts for cover letters. Results are
deterministic and always labelled as simulated.

## 6. Security model

**Decision.** The app never holds provider credentials. In live mode it talks to a backend proxy
(`tools/ai-proxy` for development), which adds the key, chooses the model, validates task names
and body size, rate-limits, maps upstream errors, and never logs prompts or answers.

**Why.** Anything in an APK can be extracted. A proxy also lets you rotate keys, change models
and enforce quotas without an app update.

**Install tokens.** The proxy only serves authenticated installs. The app generates a random
install ID once, exchanges it at `/v1/auth/register` for an HMAC-signed token with an expiry,
and keeps both in private preferences. `ProxyAuthInterceptor` attaches the token and, on a 401,
registers again once and retries. Quotas, rate limits and revocation are per install, and the
token secret never leaves the server. This is not attestation: anyone can register an install,
so a production deployment should gate registration with Play Integrity or App Check.

**Also:** HTTPS-only release builds, cleartext only to local addresses in debug, request bodies
kept out of logs, user content passed to models as delimited data, R8 obfuscation, and excluding
PdfBox's unused certificate-encryption dependencies that bring trust-all TLS code.

## 7. Dependency injection

Hilt everywhere, with constructor injection. Repositories are bound with `@Binds` in internal
modules, so implementations stay `internal` to `core:data`. Dispatchers are injected with a
`@Dispatcher` qualifier; CPU-heavy work (CV parsing and checks, demo AI) runs off the main thread.
The database is provided by `DatabaseModule` and its DAOs by `DaoModule`, so UI tests replace
only the database with an in-memory one (`TestDatabaseModule`).

## 8. Background work, files and platform features

- **Reminders.** `ReminderPlanner` (pure domain logic) decides what is due: interviews today or
  tomorrow, follow-ups 10 days after applying without an answer, and a weekly practice nudge.
  A `@HiltWorker` runs it once a day around 09:00 through WorkManager and posts notifications
  whose tap target (`OpenTarget`) is routed by `MainActivity`. The schedule follows a DataStore
  preference, so it is restored on every start and cancelled when switched off. The app provides
  its own WorkManager configuration (`HiltWorkerFactory`), so the default initializer is removed.
- **OCR.** When PdfBox finds too little text, `CvTextRecognizer` renders up to five pages with
  `PdfRenderer` and reads them with ML Kit's Latin model, on the device. The model comes from Google
  Play services (requested at install time in the manifest) rather than being bundled, which keeps
  ~40 MB of native libraries out of the APK; until it is downloaded, OCR simply reports no text. The result goes
  through the same parser; it is used only if it yields enough text, and the import is flagged as
  OCR so the user knows to double-check it.
- **PDF export.** `PdfWriter` lays out simple blocks (title, headings, paragraphs, bullets) on A4
  pages with `StaticLayout` and the platform `PdfDocument`, so no extra library is needed. The file
  is written where the user picks with the Storage Access Framework, which needs no permission.
- **Voice answers.** The interview screen uses the system speech recognizer through
  `RecognizerIntent`, in the app language; the microphone button is hidden when no recognizer is
  installed, and no audio permission is requested by the app itself.
- **Backup.** Room entities are `@Serializable`; `OfflineBackupRepository` writes a versioned JSON
  file (`format`, `schema_version`) and restores it in one transaction, deleting children before
  parents and inserting parents first. Files from a newer schema are refused rather than
  half-imported.

## 9. Design system

`core:designsystem` owns the theme (light and dark colour schemes, extended colours such as success
and warning, typography, spacing tokens and shapes) and reusable components: cards, buttons, text
fields, dialogs, score rings and bars, charts, and empty, loading and error states. It knows nothing
about the domain. `core:ui` bridges the two with labels for domain enums, shared forms and
finding texts. All user-facing text is in string resources, translated into English and Turkish
(`values-tr`); the per-app language is set through the platform `LocaleManager`.

## 10. Testing strategy

- **Unit tests** for everything with logic: use cases against in-memory fakes from `core:testing`,
  ViewModels with Turbine, repositories with MockK, mappers, and the AI layer (parser edge cases,
  retry timing with virtual time, prompts, the demo provider end to end, the proxy client against
  MockWebServer).
- **Instrumented tests** where Android matters: Room DAOs, relations, migrations, PDF extraction,
  OCR, the backup round trip and reminder notifications.
- **UI tests** for the main journeys, running the real app with Hilt and an in-memory database.

Fakes are preferred to mocks for repositories, because they model behaviour (primary CV rules,
ordering) and keep tests readable.

## 11. Build and toolchain

Versions are pinned in `gradle/libs.versions.toml` to the newest releases compatible with
compileSdk 36 and AGP 9.0.x, the toolchain of the targeted Android Studio. Two settings in
`gradle.properties` are deliberate:

- `ksp.incremental=false`: incremental KSP once produced an empty Hilt output for a feature module
  while the build passed, crashing at runtime. Full KSP runs are cheap for modules this size.
- `careerAssistant.aiMode=demo`: builds work out of the box without any backend.

Release builds use R8 with resource shrinking. `app/proguard-rules.pro` only adds what libraries
don't ship themselves (PdfBox's resource lookups and an optional JPEG 2000 decoder). Signing
values come from Gradle properties, environment variables or a git-ignored `keystore.properties`,
in that order, so the same build script works locally and in CI.

A Baseline Profile generated by `:baselineprofile` (startup plus the main tabs) ships in
`app/src/release/generated/baselineProfiles`; on an emulator it cut median cold start from
257 ms to 199 ms.

## Known limitations

- Choosing the app language inside the app needs Android 13+; older versions follow the device language.
- OCR reads Latin-script text only, and a scanned CV's layout is harder to parse than a text PDF.
- ML Kit is free and runs on the device, but it is not open source and needs Google Play services;
  on devices without them, scanned CVs are explained instead of read.
- Proxy tokens identify installs, not people or genuine app builds; add attestation for production.
- Voice answers depend on the device's speech recognizer and its language support.
- Demo-mode results are heuristic and only as good as the CV and posting text they are given.
