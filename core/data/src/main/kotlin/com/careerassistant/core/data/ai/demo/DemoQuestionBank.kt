package com.careerassistant.core.data.ai.demo

/**
 * Questions the demo interviewer asks, with what a good answer covers and a model answer.
 * Levels: J = junior, M = mid-level, S = senior.
 */
internal object DemoQuestionBank {

    class Question(
        val track: String,
        val levels: String,
        val text: String,
        /** Terms a good answer is likely to use. */
        val keywords: List<String>,
        val sample: String,
    )

    private fun q(track: String, levels: String, text: String, keywords: List<String>, sample: String) =
        Question(track, levels, text, keywords, sample)

    val all: List<Question> = listOf(
        // ---- Android -----------------------------------------------------------------
        q(
            "android_developer", "JM",
            "Walk me through the Activity lifecycle. What happens to your screen state on a configuration change such as rotation?",
            listOf("onCreate", "onStart", "onResume", "onPause", "onStop", "onDestroy", "ViewModel", "SavedStateHandle", "recreated"),
            "The Activity goes through onCreate, onStart and onResume, and on the way out onPause, onStop and onDestroy. On rotation the Activity is destroyed and recreated, so anything held only in the Activity is lost. I keep screen state in a ViewModel, which survives configuration changes, and put small pieces of input that must survive process death into SavedStateHandle or rememberSaveable.",
        ),
        q(
            "android_developer", "MS",
            "How do you structure a screen in Jetpack Compose so that state, business logic and UI stay separate?",
            listOf("ViewModel", "StateFlow", "state hoisting", "unidirectional", "UI state", "events", "recomposition", "stateless"),
            "I hoist state out of composables: a ViewModel exposes one immutable UI state through a StateFlow and receives user actions as events, so data flows one way. Composables are stateless functions of that state, which keeps them previewable and easy to test. Business rules live in use cases below the ViewModel, so the UI only renders and forwards actions.",
        ),
        q(
            "android_developer", "MS",
            "How would you make an app work offline and sync changes when the connection returns?",
            listOf("Room", "single source of truth", "WorkManager", "conflict", "sync", "repository", "Flow", "retry"),
            "I'd make the local database, for example Room, the single source of truth: the UI observes it with Flow and the repository writes there first. Changes are queued and a WorkManager job with network constraints syncs them, retrying with backoff. For conflicts I'd pick a clear rule per entity, such as last-write-wins with server timestamps or merging fields, and surface real conflicts to the user.",
        ),
        q(
            "android_developer", "S",
            "Your app's cold start time has doubled over the last few releases. How do you investigate and fix it?",
            listOf("Macrobenchmark", "Baseline Profiles", "trace", "Perfetto", "lazy", "initialization", "App Startup", "measure"),
            "First I measure it reliably with Macrobenchmark on a real device and record a system trace in Perfetto to see what runs on the main thread before the first frame. Typical culprits are SDKs initialised eagerly in Application.onCreate, heavy dependency graphs and disk work. I'd defer or lazily initialise non-critical work, add Baseline Profiles, and add the benchmark to CI so regressions are caught before release.",
        ),
        q(
            "android_developer", "JMS",
            "What is a ViewModel for, and what should not go into it?",
            listOf("configuration change", "lifecycle", "UI state", "Context", "Activity", "leak", "viewModelScope"),
            "A ViewModel holds and prepares UI state for a screen and survives configuration changes; viewModelScope cancels its work when the screen is gone for good. It should not hold references to an Activity, Fragment, View or Context, because that leaks them. I also keep it free of Android framework details where possible, so it is easy to unit test.",
        ),
        q(
            "android_developer", "S",
            "How would you split a large Android app into modules, and what trade-offs come with it?",
            listOf("feature modules", "core", "build time", "dependency", "API", "boundaries", "convention plugins", "navigation"),
            "I'd split by feature and by layer: feature modules for screens, and core modules for data, domain, design system and shared UI, with features never depending on each other. That gives faster incremental builds, clear ownership and enforced boundaries. The costs are more build configuration, which convention plugins help with, and cross-feature navigation, which the app module wires together.",
        ),
        // ---- Kotlin ------------------------------------------------------------------
        q(
            "kotlin_developer", "JM",
            "How does Kotlin's null safety work, and when would you use !!?",
            listOf("nullable", "?.", "?:", "let", "smart cast", "NullPointerException", "platform types"),
            "Types are non-null by default, and nullable types need a ?, so the compiler forces you to handle null with safe calls, the Elvis operator, let or smart casts after a check. I almost never use !!, because it just turns a compile-time guarantee into a possible NullPointerException; at most in tests. Platform types from Java are the main place nulls can still slip in, so I annotate or check them at the boundary.",
        ),
        q(
            "kotlin_developer", "MS",
            "Explain structured concurrency in Kotlin coroutines. How do cancellation and errors propagate?",
            listOf("scope", "Job", "cancellation", "SupervisorJob", "CancellationException", "coroutineScope", "launch", "async"),
            "Every coroutine runs in a scope, and child coroutines are tied to their parent's Job, so a scope can't finish until its children do and cancelling it cancels them all. A failing child cancels its parent and siblings unless a SupervisorJob or supervisorScope isolates them. Cancellation is cooperative and uses CancellationException, so I never swallow that exception in a catch block.",
        ),
        q(
            "kotlin_developer", "MS",
            "What is the difference between a cold Flow, a StateFlow and a SharedFlow? When do you use each?",
            listOf("cold", "hot", "collector", "replay", "conflated", "stateIn", "events", "state"),
            "A regular Flow is cold: it runs again for each collector. StateFlow is hot, always has a value and conflates updates, so it's ideal for UI state. SharedFlow is hot too but has configurable replay and no initial value, which fits one-off events or broadcasting. I often turn a cold repository Flow into a StateFlow with stateIn in the ViewModel.",
        ),
        q(
            "kotlin_developer", "JM",
            "When would you choose a sealed class over an enum?",
            listOf("sealed", "exhaustive", "when", "state", "data", "subclasses", "enum"),
            "An enum fits a fixed set of constants that share the same shape. A sealed class or interface fits a fixed set of types that carry different data, such as Loading, Success with data and Error with a reason. Both make when expressions exhaustive, so the compiler tells me when I forget a case.",
        ),
        q(
            "kotlin_developer", "S",
            "How do you design a public Kotlin API for a library so it stays easy to evolve?",
            listOf("binary compatibility", "internal", "default arguments", "explicit API", "interfaces", "versioning", "deprecation"),
            "I keep the surface small with explicit API mode and internal by default, prefer interfaces and factory functions over exposing implementation classes, and avoid data classes in public API because their generated methods break compatibility when fields change. Changes go through deprecation cycles, and a binary compatibility validator in CI catches accidental breaks.",
        ),
        // ---- Java --------------------------------------------------------------------
        q(
            "java_developer", "JM",
            "What is the contract between equals and hashCode, and what goes wrong if you break it?",
            listOf("equals", "hashCode", "HashMap", "HashSet", "consistent", "immutable", "bucket"),
            "If two objects are equal according to equals, they must return the same hashCode. If that's broken, hash-based collections like HashMap and HashSet put equal objects in different buckets, so lookups fail and duplicates appear. I base both on the same immutable fields, or use records, which generate them correctly.",
        ),
        q(
            "java_developer", "MS",
            "How do you make code thread-safe in Java? Compare synchronized, volatile and the java.util.concurrent tools.",
            listOf("synchronized", "volatile", "visibility", "atomic", "ConcurrentHashMap", "lock", "immutable", "ExecutorService"),
            "volatile only guarantees visibility of a single variable, not atomic compound operations. synchronized gives mutual exclusion and visibility but can contend. In practice I prefer immutable objects, atomic classes for counters, ConcurrentHashMap for shared maps and ExecutorService or virtual threads for running work, and keep shared mutable state to a minimum.",
        ),
        q(
            "java_developer", "MS",
            "How does garbage collection work in the JVM, and how would you diagnose a memory leak?",
            listOf("heap", "generational", "GC roots", "heap dump", "references", "profiler", "young", "old"),
            "The JVM reclaims objects that are no longer reachable from GC roots, using generational collectors that collect short-lived objects in the young generation cheaply. A leak in Java means objects stay reachable unintentionally, such as through static caches or listeners. I'd watch heap usage over time, take a heap dump and use a tool like Eclipse MAT or a profiler to find what retains the objects.",
        ),
        q(
            "java_developer", "S",
            "How would you design a REST service in Spring Boot to stay reliable when a downstream dependency is slow?",
            listOf("timeout", "circuit breaker", "retry", "bulkhead", "fallback", "Resilience4j", "idempotent", "monitoring"),
            "I'd set explicit timeouts on every outgoing call, add retries with backoff only for idempotent operations, and wrap the dependency in a circuit breaker, for example with Resilience4j, so we fail fast while it's down. Bulkheads keep one slow dependency from using all threads, and a fallback or cached response keeps the main flow working. Metrics and alerts on latency and error rates tell us when it happens.",
        ),
        q(
            "java_developer", "J",
            "What is the difference between an interface and an abstract class in Java?",
            listOf("interface", "abstract", "default methods", "state", "multiple", "inheritance", "constructor"),
            "An interface defines a contract, can be implemented by many unrelated classes, and since Java 8 can have default methods but no instance state. An abstract class can hold state and constructors and share implementation, but a class can extend only one. I use interfaces for capabilities and abstract classes when related classes share real behaviour.",
        ),
        // ---- General software engineering ------------------------------------------------
        q(
            "general_software_engineer", "JM",
            "How do you decide what to test, and at which level: unit, integration or end-to-end?",
            listOf("unit", "integration", "end-to-end", "pyramid", "fast", "fakes", "mocks", "confidence"),
            "I follow the testing pyramid: many fast unit tests for business logic, fewer integration tests for the boundaries such as the database or network, and a small number of end-to-end tests for critical user flows. I test behaviour rather than implementation details and prefer fakes to deep mocks, so tests stay reliable when I refactor.",
        ),
        q(
            "general_software_engineer", "MS",
            "Design a URL shortener. What are the main components and how does it scale?",
            listOf("hash", "base62", "database", "cache", "redirect", "read-heavy", "collision", "sharding"),
            "The core is a service that maps a short code to a long URL. I'd generate codes from a unique ID encoded in base62 to avoid collisions, store the mapping in a key-value store, and serve redirects through a cache because traffic is very read-heavy. To scale I'd shard by code, put a CDN or edge cache in front, and handle analytics asynchronously so redirects stay fast.",
        ),
        q(
            "general_software_engineer", "JMS",
            "Tell me how you debug a bug that only happens in production.",
            listOf("logs", "metrics", "reproduce", "hypothesis", "monitoring", "feature flag", "rollback", "postmortem"),
            "I start from the evidence: logs, metrics, traces and crash reports, to narrow down when and for whom it happens. Then I form a hypothesis and try to reproduce it with production-like data or configuration. If users are affected I mitigate first, for example by rolling back or disabling a feature flag, then fix the root cause, add a test and write a short postmortem.",
        ),
        q(
            "general_software_engineer", "S",
            "How do you approach a large refactoring of a legacy system without stopping feature work?",
            listOf("incremental", "strangler", "tests", "feature flags", "risk", "metrics", "stakeholders", "boundaries"),
            "I avoid a big-bang rewrite. I first add characterisation tests around the area, then refactor incrementally, often with the strangler pattern: new code behind a clear interface, traffic moved over gradually with feature flags. I agree on goals and success metrics with stakeholders and reserve a steady share of each sprint, so feature work continues while risk stays low.",
        ),
        q(
            "general_software_engineer", "JM",
            "What makes a good code review, both as the author and as the reviewer?",
            listOf("small", "context", "description", "tests", "readability", "kind", "questions", "automate"),
            "As an author I keep changes small, explain the why in the description and include tests. As a reviewer I focus on correctness, design and readability, ask questions rather than dictate, and leave formatting to automated tools. The goal is shared understanding and better code, not gatekeeping.",
        ),
        // ---- Behavioral --------------------------------------------------------------
        q(
            "behavioral", "JMS",
            "Tell me about a project you are proud of. What was your role and what was the result?",
            listOf("situation", "role", "I", "result", "impact", "team", "challenge", "learned"),
            "At [company], our checkout flow had a high drop-off rate. I owned the redesign of the payment screen: I analysed where users left, proposed a shorter flow and built it with two teammates. We shipped it behind an experiment and completion went up noticeably within a month. I'm proud of it because I drove it from data to release and learned to involve design early.",
        ),
        q(
            "behavioral", "JMS",
            "Describe a time you disagreed with a teammate or your manager. How did you handle it?",
            listOf("listened", "data", "compromise", "outcome", "respect", "perspective", "agreed", "learned"),
            "In [project] my tech lead wanted to add a new library while I worried about app size. I asked to understand his reasons first, then measured the size impact and suggested a lighter alternative. We agreed to try both in a spike and chose based on the numbers. It worked out, and I learned that bringing data turns disagreements into shared decisions.",
        ),
        q(
            "behavioral", "MS",
            "Tell me about a time something you shipped went wrong. What did you do?",
            listOf("ownership", "rollback", "communicated", "root cause", "postmortem", "prevent", "users", "learned"),
            "A release I owned caused crashes for some users on older devices. I flagged it immediately, we halted the rollout and shipped a fix the same day. I led the postmortem: the root cause was an untested API level, so we added those devices to our test matrix and a staged rollout policy. I took ownership openly, and the process change prevented similar issues.",
        ),
        q(
            "behavioral", "S",
            "How have you helped a less experienced engineer grow?",
            listOf("mentored", "pairing", "feedback", "goals", "ownership", "progress", "trust", "review"),
            "I mentored a junior developer who joined my team. We set goals together, paired on her first features and then I gradually handed her ownership of a small module, reviewing her code with explanations rather than just fixes. Within six months she was leading features on her own. I learned to adapt my style to how she learned best.",
        ),
        q(
            "behavioral", "JM",
            "Tell me about a time you had to learn something new quickly.",
            listOf("learned", "plan", "documentation", "asked", "practice", "deadline", "result", "applied"),
            "When our team moved to Jetpack Compose I had two weeks before building a new screen. I worked through the official codelabs, rebuilt a small existing screen as practice and asked a colleague to review it. I shipped the new screen on time, and afterwards I shared what I learned in a short session for the team.",
        ),
        q(
            "behavioral", "MS",
            "Describe a situation where you had to balance quality against a tight deadline.",
            listOf("trade-off", "priorities", "scope", "stakeholders", "technical debt", "communicated", "result", "follow-up"),
            "We had a fixed launch date for a partner integration. I split the work into must-haves and nice-to-haves with the product manager, kept tests and error handling for the critical path, and logged the shortcuts as tickets with owners. We launched on time and cleaned up the technical debt in the next sprint, because the trade-off was explicit and agreed.",
        ),
    )

    fun find(text: String): Question? = all.firstOrNull { it.text.equals(text.trim(), ignoreCase = true) }

    /** Follow-ups the demo interviewer can ask when an answer mentions one of these terms. */
    val followUps: Map<String, String> = linkedMapOf(
        "Room" to "You mentioned Room. How do you handle database schema changes between app versions?",
        "WorkManager" to "You brought up WorkManager. How would you make that background work reliable and testable?",
        "StateFlow" to "You mentioned StateFlow. How do you handle one-off events such as navigation or a snackbar alongside it?",
        "Compose" to "Since you mentioned Compose, how do you find and fix unnecessary recompositions?",
        "Hilt" to "You mentioned Hilt. How do you swap dependencies for fakes in tests?",
        "cache" to "You mentioned caching. How do you decide when cached data is stale?",
        "microservice" to "You mentioned microservices. How do you keep data consistent across services?",
        "feature flag" to "You mentioned feature flags. How do you keep them from piling up as technical debt?",
        "test" to "You mentioned testing. Which kind of test gave you the most confidence in that case, and why?",
    )
}
