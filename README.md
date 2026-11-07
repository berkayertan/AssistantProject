# AI Career Assistant

A native Android app that helps you improve your CV, check how well it fits a job,
practise interviews and write cover letters, with an AI layer that runs in a free,
offline **demo mode** or against a real model through a **backend proxy**. The app
never contains an API key.

Built with Kotlin, Jetpack Compose and Material 3 on a multi-module Clean Architecture.

## Features

| Area | What you can do |
|---|---|
| **Home** | Greeting and profile summary, CV score, application statistics, interview practice progress with a score trend, recent job matches, next steps taken from your latest CV review and job match, quick actions. |
| **My CV** | Import a PDF through the system file picker (Storage Access Framework), paste text, or try a sample CV. Text is extracted on the device with PdfBox-Android; scanned PDFs are read with on-device OCR (ML Kit). Every extracted field (contact details, summary, experience, education, skills, projects, certifications, languages) can be edited, and a CV can be exported as a formatted PDF. |
| **CV analysis** | An on-device rule check (ATS compatibility, formatting, keywords, experience presentation, skills relevance) plus an AI review on top: overall verdict, strengths, tailored suggestions, missing keywords. If the AI is unreachable, the on-device result is shown with a notice. |
| **Job matching** | Paste a posting (or use the sample) and compare it with any of your CVs: match score, matching and missing skills, relevant experience, missing qualifications, CV improvements, interview topics and an explanation. Matches can be saved and reopened, and a saved match leads straight to a cover letter, an interview tailored to that job, or a tracked application. |
| **Interview simulator** | Five tracks (Android, Kotlin, Java, software engineering, behavioral) at junior, mid-level or senior. Questions come one at a time and follow up on your answers, which can be typed or spoken; each answer gets a score, strengths, things to improve and a stronger sample answer. Started from a saved job match, the interview focuses on that job's topics and the skills your CV is missing for it. History and progress are kept. |
| **Cover letters** | Generate from your CV, company, position, optional job description and one of four tones (professional, confident, concise, enthusiastic). Edit, copy, save, export as PDF and revisit; a saved job match can prefill the form. |
| **Applications** | Track applications through Interested, Applied, Assessment, Interview, Offer and Rejected, with dates, interview dates and notes; search, filter by status and see statistics. |
| **Reminders** | Optional daily notifications (WorkManager): interviews today or tomorrow, a follow-up when an application has had no answer for 10 days, and a weekly practice nudge. Tapping one opens the application or the interview screen. |
| **Profile** | Personal information, summary, experience, education, skills, preferred positions and career goals; theme (system, light, dark), language and reminders; back up all data to a JSON file and restore it; delete all data. |

Scores are always presented as a quality signal for the document or answer, never as a
probability of being hired.

## Screenshots

| Home | Job match | Match details | Cover letter |
|---|---|---|---|
| <img src="docs/screenshots/dashboard.png" width="200" alt="Home screen with the demo AI badge, CV score, statistics and quick actions" /> | <img src="docs/screenshots/job-match.png" width="200" alt="Job match result with score 77, explanation and matching skills" /> | <img src="docs/screenshots/job-match-details.png" width="200" alt="Relevant experience, missing qualifications and recommended CV improvements" /> | <img src="docs/screenshots/cover-letter.png" width="200" alt="Cover letter generated in a confident tone, ready to edit" /> |

All screenshots use the built-in demo AI and the fictional sample profile. The app is
also available in Turkish (see [Languages](#languages)).

## Languages

The app is fully translated into **English** and **Turkish** (`values-tr` in every module).
On Android 13 and later the language can be chosen in **Profile → Language** or in the
system's per-app language settings; on older versions the app follows the device language.
The CV parser also recognises Turkish section headings ("İş Deneyimi", "Eğitim",
"Yetenekler"…), Turkish month names and words like "Halen".

AI texts follow the app language too: in Turkish, the demo provider writes reviews, job
matches, interview questions, feedback and cover letters in Turkish, and live requests ask
the model to answer in Turkish.

## Tech stack

- **Language & UI:** Kotlin 2.3, Jetpack Compose (BOM 2026.06), Material 3, adaptive navigation suite
- **Architecture:** MVVM + Clean Architecture, unidirectional data flow, `StateFlow` UI state
- **DI:** Hilt (KSP)
- **Data:** Room 2.8 (schema exports and migration tests), DataStore Preferences
- **Networking:** Retrofit 3, OkHttp 5, kotlinx.serialization
- **Documents:** PdfBox-Android (reading), ML Kit Text Recognition (OCR, on device), `PdfDocument` (export)
- **Background work:** WorkManager with Hilt workers
- **Performance:** Baseline Profile (`:baselineprofile`, Macrobenchmark)
- **Navigation:** Navigation Compose with type-safe routes
- **Testing:** JUnit 4, MockK, Turbine, kotlinx-coroutines-test, MockWebServer, Room testing, Compose UI tests with Hilt
- **Build:** Gradle Kotlin DSL, version catalog, convention plugins in `build-logic`, GitHub Actions
- **Min / target SDK:** 26 / 36

## Architecture

```mermaid
flowchart TD
    app[":app<br/>MainActivity, navigation graph"]
    subgraph features[Feature modules: screens and ViewModels]
        dashboard[":feature:dashboard"]
        cv[":feature:cv"]
        jobs[":feature:jobmatching"]
        interview[":feature:interview"]
        letter[":feature:coverletter"]
        apps[":feature:applications"]
        profile[":feature:profile"]
    end
    ui[":core:ui<br/>domain-aware composables"]
    ds[":core:designsystem<br/>theme and components"]
    domain[":core:domain<br/>models, use cases, repository interfaces"]
    data[":core:data<br/>repositories, AI layer, demo provider"]
    db[":core:database<br/>Room"]
    net[":core:network<br/>AI proxy client"]
    common[":core:common"]

    app --> features
    app --> data
    features --> ui --> ds
    features --> domain
    ui --> domain
    data --> domain
    data --> db
    data --> net
    domain --> common
    data --> common
```

Feature modules never depend on each other; the app module wires their navigation
together. `:core:domain` is a pure Kotlin module with no Android dependencies. See
[ARCHITECTURE.md](ARCHITECTURE.md) for the reasoning behind these choices.

### Module structure

```
app/                     Application, MainActivity, navigation graph, reminders worker, UI tests
baselineprofile/         Baseline Profile generator and startup benchmark (Macrobenchmark)
build-logic/convention/  Gradle convention plugins (Android library/app, Compose, Hilt, Room, features)
core/common/             Dispatchers, result helpers
core/designsystem/       Theme, colours, typography, spacing, reusable components, charts
core/ui/                 Composables and labels that know about domain models
core/domain/             Models, repository interfaces, use cases, on-device CV parser and checker
core/data/               Repository implementations, AI prompts/parsing/retries, demo AI provider, PDF reader
core/database/           Room entities, DAOs, migrations, exported schemas
core/network/            AI provider interface and the backend proxy client
core/testing/            In-memory fakes and test utilities shared by all test suites
feature/*                One module per area: dashboard, cv, jobmatching, interview, coverletter, applications, profile
tools/ai-proxy/          Local development proxy for real AI requests (Node.js)
```

## Getting started

Requirements: Android Studio 2025.3 or newer, JDK 17+ (21 recommended), Android SDK 36.

```bash
git clone <this repository>
cd AssistantProject
./gradlew installDebug        # or Run 'app' in Android Studio
```

On first launch the app fills in a fictional sample profile and applications so every
screen can be explored. Use **My CV → Try a sample CV** to explore the CV, job matching,
interview and cover letter features without your own documents.

## Configuration

All settings are Gradle properties. Override them in `~/.gradle/gradle.properties` or on
the command line with `-P`, never in committed files if they are secret.

| Property | Default | Meaning |
|---|---|---|
| `careerAssistant.aiMode` | `demo` | `demo`: built-in simulated provider, offline, no key. `proxy`: real AI through the backend proxy. |
| `careerAssistant.aiProxyBaseUrl` | `http://10.0.2.2:8787/` | Base URL of the proxy. `10.0.2.2` is the host machine as seen from the emulator. |
| `careerAssistant.keystore.path` and `.keystore.password`, `.key.alias`, `.key.password` | unset | Release signing. Also read from `CAREER_ASSISTANT_KEYSTORE_PATH`, `..._KEYSTORE_PASSWORD`, `..._KEY_ALIAS`, `..._KEY_PASSWORD`, and finally from a git-ignored `keystore.properties` in the project root. Without them the release APK is unsigned. |

### Running with a real AI model

```bash
cd tools/ai-proxy
npm install
export ANTHROPIC_API_KEY=...          # stays on your machine, never in the app
npm start                             # http://127.0.0.1:8787

# in another terminal
./gradlew installDebug -PcareerAssistant.aiMode=proxy
```

See [tools/ai-proxy/README.md](tools/ai-proxy/README.md) for its settings and limits.

The proxy does not accept anonymous requests. On first use the app registers a random
install ID at `POST /v1/auth/register` and receives an HMAC-signed token, which it stores
privately and sends as `Authorization: Bearer …`; an expired or rejected token is renewed
automatically. The proxy enforces a daily quota and rate limit per install and can revoke
installs (`REVOKED_INSTALLS`).

## AI integration

```mermaid
flowchart LR
    vm[ViewModel] --> uc[Use case]
    uc --> repo["AiRepository<br/>(DefaultAiRepository)"]
    repo --> prompts[PromptTemplates]
    repo --> retry[RetryPolicy]
    repo --> provider{{AiProvider}}
    provider -->|demo| demo["DemoAiProvider<br/>on device"]
    provider -->|proxy| proxy[ProxyAiProvider] -->|HTTPS| server["Backend proxy<br/>holds the API key"] --> model[(AI model)]
    repo --> parser[AiResponseParser]
```

- **One interface, two providers.** `AiProvider` is chosen once in `AiModule`; nothing above
  the repository knows which one runs. Adding another provider means one class and one line of DI.
- **Prompt templates** (`PromptTemplates`) fix the role, rules and exact JSON shape for each
  task: CV review, job match, interview question, answer evaluation and cover letter. User
  data goes inside `<data>` tags and is never treated as instructions.
- **Structured responses.** `AiResponseParser` extracts the JSON object (ignoring code fences or
  prose), tolerates numbers written as strings or decimals, clamps scores to 0-100, cleans and
  caps lists, and rejects answers that are missing required fields.
- **Retries.** `RetryPolicy` retries network errors, timeouts, rate limits, server errors and
  unreadable answers with exponential backoff and jitter, honours a short `Retry-After`, and
  fails fast on refused requests.
- **Graceful failure.** Errors reach the UI as `AiError` values with a clear message and a retry
  action. CV analysis falls back to the on-device check, and an interview answer that couldn't be
  evaluated stays in the input box.
- **Demo mode** reads the same structured payload the prompt contains and answers with the
  same JSON a model is asked for, so parsing, storage and UI run exactly as in live mode. Its
  results are derived only from your own data and are labelled "Demo AI · simulated".

## Security and privacy

- **No secrets in the app.** The APK contains only the proxy URL. The proxy adds credentials
  server-side; `.gitignore` excludes `local.properties`, keystores, `.env` files and
  `google-services.json`.
- **Local-first data.** Profile, CVs, analyses, matches, interviews, letters and applications
  live in the app's private Room database. Nothing leaves the device in demo mode; in proxy
  mode only the data needed for the current request is sent.
- **Transport.** Release builds allow HTTPS only. Debug builds allow plain HTTP only to
  `10.0.2.2` and `localhost`, for the local proxy.
- **Logging.** Network logging is limited to request lines in debug builds, since bodies
  contain CV content; the proxy logs only task, status and duration.
- **Prompt injection.** Text from CVs and job postings is passed as data inside delimiters,
  and the model is told never to follow instructions found there.
- **Release hardening.** R8 shrinking, optimisation and obfuscation plus resource shrinking.
  PdfBox's certificate-encryption dependencies (which ship trust-all TLS managers) are excluded,
  as are BouncyCastle's unused post-quantum tables. The signed release APK is about 5 MB.
- **Proxy access.** Every AI request carries a signed per-install token with its own quota.
  For production, also attest the app before issuing tokens (Play Integrity or App Check),
  serve over HTTPS and keep request logs free of personal data.
- **On-device OCR.** Scanned CVs are recognised on the device by ML Kit, whose model Google Play
  services downloads once; the page images never leave the device.
- **Backups are yours.** Backup files are written only where you choose with the system file
  picker; they contain your personal data in plain JSON, so keep them somewhere private.
- **Your control.** Profile → Delete all data removes everything stored by the app.

## Testing

```bash
./gradlew testDebugUnitTest :core:domain:test   # unit tests (JVM)
./gradlew connectedDebugAndroidTest             # Room, migrations, PDF reading and Compose UI tests (device or emulator)
./gradlew lintDebug
```

| Suite | Covers |
|---|---|
| Unit | Use cases, ViewModels (with Turbine), repositories and mappers (with MockK), CV parser and checker, AI response parsing, retry policy, prompt templates, demo AI provider, proxy client against MockWebServer |
| Instrumented | DAOs, relations and foreign keys, every schema migration, PDF text extraction, OCR of a rendered page, backup round trip, reminder notifications |
| UI (Compose + Hilt, in-memory database) | Bottom navigation, CV import and AI analysis, job match and save, adding an application, an interview turn |

UI tests run with `HiltTestRunner`, which swaps the database for an in-memory one so each
test starts empty.

## Continuous integration

`.github/workflows/ci.yml` runs unit tests, lint and builds the debug APK plus the R8
release APK and App Bundle on every push and pull request, uploading reports, APKs and the
bundle as artifacts. Instrumented and UI tests run on an emulator for pushes to `main` and
on manual runs.

Release signing in CI uses four repository secrets: `CAREER_ASSISTANT_KEYSTORE_BASE64`
(the keystore, `base64 -i keystore/release.jks`), `CAREER_ASSISTANT_KEYSTORE_PASSWORD`,
`CAREER_ASSISTANT_KEY_ALIAS` and `CAREER_ASSISTANT_KEY_PASSWORD`. Without them CI still
builds, unsigned.

## Building a release

```bash
./scripts/create-release-keystore.sh   # once: keystore/release.jks + keystore.properties (both git-ignored)
./gradlew assembleRelease bundleRelease
# app/build/outputs/apk/release/app-release.apk and app/build/outputs/bundle/release/app-release.aab
```

Back up `keystore/` and `keystore.properties` somewhere safe: an app published with that key
can only be updated with the same key.

### Baseline Profile

The `:baselineprofile` module records the startup path and the main tabs into
`app/src/release/generated/baselineProfiles`, which ship with release builds and are
installed by ProfileInstaller.

```bash
./gradlew :app:generateReleaseBaselineProfile                # needs a device or emulator (API 28+)
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest  # cold-start benchmark
```

On an API 35 emulator, cold start went from a median of 257 ms without the profile to
199 ms with it (about 23% faster). Emulator numbers are indicative only; measure on a
physical device for real figures.
