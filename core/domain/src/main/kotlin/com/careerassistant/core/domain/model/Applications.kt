package com.careerassistant.core.domain.model

import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Pipeline stages of a job application, in the order they usually happen. */
enum class ApplicationStatus {
    Interested,
    Applied,
    Assessment,
    Interview,
    Offer,
    Rejected,
}

/** A tracked job application. */
data class JobApplication(
    val id: Long,
    val details: ApplicationDetails,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** The fields of an application the user can edit. */
data class ApplicationDetails(
    val company: String = "",
    val position: String = "",
    val location: String = "",
    val jobUrl: String = "",
    val status: ApplicationStatus = ApplicationStatus.Interested,
    val appliedDate: LocalDate? = null,
    val interviewDate: LocalDate? = null,
    val notes: String = "",
    /** The saved job posting this application was created from, if any. Not edited by the user. */
    val jobDescriptionId: Long? = null,
)

/** Status filter plus free-text search over company, position, location and notes. */
data class ApplicationFilter(
    val status: ApplicationStatus? = null,
    val query: String = "",
) {
    val isActive: Boolean get() = status != null || query.isNotBlank()

    fun matches(application: JobApplication): Boolean {
        val details = application.details
        if (status != null && details.status != status) return false
        val terms = query.trim().split(WHITESPACE).filter { it.isNotEmpty() }
        if (terms.isEmpty()) return true
        val haystack = listOf(details.company, details.position, details.location, details.notes)
        // Every term must appear somewhere, so "android berlin" narrows rather than widens.
        return terms.all { term -> haystack.any { it.contains(term, ignoreCase = true) } }
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}

data class ApplicationStats(
    val countsByStatus: Map<ApplicationStatus, Int>,
    val addedThisWeek: Int,
) {
    val total: Int get() = countsByStatus.values.sum()

    /** Applications still moving through the pipeline (submitted, not yet decided). */
    val inProgress: Int
        get() = ACTIVE_STATUSES.sumOf { countsByStatus[it] ?: 0 }

    fun countOf(status: ApplicationStatus): Int = countsByStatus[status] ?: 0

    companion object {
        private val ACTIVE_STATUSES = setOf(
            ApplicationStatus.Applied,
            ApplicationStatus.Assessment,
            ApplicationStatus.Interview,
        )

        val Empty = ApplicationStats(emptyMap(), addedThisWeek = 0)

        /** "This week" starts on Monday in the clock's time zone. */
        fun from(applications: List<JobApplication>, clock: Clock): ApplicationStats {
            val weekStart = LocalDate.now(clock)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay(clock.zone)
                .toInstant()
            return ApplicationStats(
                countsByStatus = applications.groupingBy { it.details.status }.eachCount(),
                addedThisWeek = applications.count { !it.createdAt.isBefore(weekStart) },
            )
        }
    }
}

/** Upcoming interviews (today or later), soonest first. */
fun List<JobApplication>.upcomingInterviews(today: LocalDate): List<JobApplication> =
    filter { app ->
        val date = app.details.interviewDate
        date != null && !date.isBefore(today) && app.details.status != ApplicationStatus.Rejected
    }.sortedBy { it.details.interviewDate }
