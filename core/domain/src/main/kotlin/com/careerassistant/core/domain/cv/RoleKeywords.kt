package com.careerassistant.core.domain.cv

/** A keyword employers search for, plus other ways a CV might phrase it. */
data class Keyword(val name: String, val aliases: List<String> = emptyList()) {
    private val patterns: List<Regex> = (listOf(name) + aliases).map { term ->
        Regex("(?<![\\p{L}\\p{N}])${Regex.escape(term)}(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
    }

    fun isFoundIn(text: String): Boolean = patterns.any { it.containsMatchIn(text) }
}

/**
 * Keywords commonly listed in job postings for a role family, most important first.
 * Used by the on-device check; an AI review can compare against an actual posting.
 */
object RoleKeywords {

    fun forRole(role: String): List<Keyword> {
        val lower = role.lowercase()
        return when {
            "android" in lower || "mobile" in lower -> ANDROID
            "ios" in lower || "swift" in lower -> IOS
            "front" in lower || "web" in lower || "react" in lower || "javascript" in lower -> FRONTEND
            "kotlin" in lower -> KOTLIN_BACKEND
            "java" in lower || "back" in lower -> JAVA_BACKEND
            else -> GENERAL
        }
    }

    /** Every keyword of every role family, each name once, in list order. */
    val all: List<Keyword> by lazy {
        listOf(ANDROID, IOS, FRONTEND, KOTLIN_BACKEND, JAVA_BACKEND, GENERAL).flatten().distinctBy { it.name.lowercase() }
    }

    private fun k(name: String, vararg aliases: String) = Keyword(name, aliases.toList())

    private val ANDROID = listOf(
        k("Kotlin"),
        k("Jetpack Compose", "Compose"),
        k("Android SDK", "Android"),
        k("Coroutines", "Coroutine", "Flow"),
        k("MVVM", "MVI"),
        k("Clean Architecture", "multi-module", "modular"),
        k("Hilt", "Dagger", "Koin", "dependency injection"),
        k("Room", "SQLite"),
        k("Retrofit", "OkHttp"),
        k("REST", "RESTful", "REST API", "GraphQL"),
        k("Unit testing", "unit test", "unit tests", "JUnit", "MockK", "Mockito", "TDD"),
        k("UI testing", "Espresso", "Compose UI test", "screenshot test"),
        k("CI/CD", "GitHub Actions", "Jenkins", "Bitrise", "continuous integration"),
        k("Git"),
        k("Gradle"),
        k("Java"),
        k("Material Design", "Material 3"),
        k("Performance", "profiling", "startup time"),
        k("Accessibility", "a11y", "TalkBack"),
        k("Play Store", "Google Play"),
    )

    private val IOS = listOf(
        k("Swift"),
        k("SwiftUI"),
        k("UIKit"),
        k("Combine", "async/await"),
        k("Xcode"),
        k("Core Data", "SwiftData"),
        k("MVVM", "VIPER"),
        k("REST", "RESTful", "GraphQL"),
        k("Unit testing", "XCTest", "unit test"),
        k("CI/CD", "GitHub Actions", "Fastlane", "Bitrise"),
        k("Git"),
        k("App Store"),
    )

    private val FRONTEND = listOf(
        k("JavaScript"),
        k("TypeScript"),
        k("React", "React.js"),
        k("HTML", "HTML5"),
        k("CSS", "CSS3", "Sass", "Tailwind"),
        k("Next.js", "Vue", "Angular"),
        k("Redux", "state management"),
        k("REST", "RESTful", "GraphQL"),
        k("Unit testing", "Jest", "Testing Library", "unit test"),
        k("Accessibility", "WCAG", "a11y"),
        k("Responsive design", "responsive"),
        k("Performance", "Core Web Vitals"),
        k("CI/CD", "GitHub Actions"),
        k("Git"),
    )

    private val KOTLIN_BACKEND = listOf(
        k("Kotlin"),
        k("Coroutines", "Coroutine"),
        k("Spring Boot", "Spring", "Ktor"),
        k("REST", "RESTful", "gRPC", "GraphQL"),
        k("SQL", "PostgreSQL", "MySQL"),
        k("Microservices", "microservice"),
        k("Docker"),
        k("Kubernetes", "K8s"),
        k("AWS", "GCP", "Azure", "cloud"),
        k("Kafka", "RabbitMQ", "messaging"),
        k("Unit testing", "JUnit", "unit test", "TDD"),
        k("CI/CD", "GitHub Actions", "Jenkins"),
        k("Git"),
        k("Gradle"),
    )

    private val JAVA_BACKEND = listOf(
        k("Java"),
        k("Spring Boot", "Spring"),
        k("Hibernate", "JPA"),
        k("REST", "RESTful", "gRPC"),
        k("Microservices", "microservice"),
        k("SQL", "PostgreSQL", "MySQL", "Oracle"),
        k("Docker"),
        k("Kubernetes", "K8s"),
        k("AWS", "GCP", "Azure", "cloud"),
        k("Kafka", "RabbitMQ", "messaging"),
        k("Unit testing", "JUnit", "Mockito", "unit test", "TDD"),
        k("Maven", "Gradle"),
        k("CI/CD", "GitHub Actions", "Jenkins"),
        k("Git"),
    )

    private val GENERAL = listOf(
        k("Git"),
        k("Unit testing", "unit test", "TDD", "automated tests"),
        k("CI/CD", "GitHub Actions", "Jenkins", "continuous integration"),
        k("REST", "RESTful", "API", "APIs"),
        k("SQL", "PostgreSQL", "MySQL"),
        k("System design", "architecture"),
        k("Data structures", "algorithms"),
        k("Agile", "Scrum", "Kanban"),
        k("Code review", "code reviews"),
        k("Docker", "containers"),
        k("Cloud", "AWS", "GCP", "Azure"),
        k("Debugging", "troubleshooting"),
        k("Documentation", "technical writing"),
    )
}
