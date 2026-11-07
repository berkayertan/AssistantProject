package com.careerassistant.core.testing

import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.model.JobPosting
import java.time.Instant
import java.time.LocalDate

/** A fixed "now" for tests: Thursday 5 November 2026, 10:00 UTC. */
val TEST_NOW: Instant = Instant.parse("2026-11-05T10:00:00Z")
val TEST_TODAY: LocalDate = LocalDate.of(2026, 11, 5)

fun testApplication(
    id: Long,
    company: String = "Company $id",
    position: String = "Android Engineer",
    status: ApplicationStatus = ApplicationStatus.Applied,
    location: String = "",
    notes: String = "",
    interviewDate: LocalDate? = null,
    createdAt: Instant = TEST_NOW,
    updatedAt: Instant = createdAt,
) = JobApplication(
    id = id,
    details = ApplicationDetails(
        company = company,
        position = position,
        location = location,
        status = status,
        interviewDate = interviewDate,
        notes = notes,
    ),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun testJobMatch(
    id: Long = 0,
    title: String = "Senior Android Engineer",
    company: String = "Northwind Labs",
    resumeId: Long? = 1,
    score: Int = 80,
    improvements: List<String> = listOf("Mention GraphQL if you have used it."),
    topics: List<String> = listOf("Compose state management"),
    createdAt: Instant = TEST_NOW,
) = JobMatch(
    id = id,
    posting = JobPosting(title = title, company = company, location = "Remote", description = "We are hiring. ".repeat(10)),
    resumeId = resumeId,
    matchScore = score,
    matchingSkills = listOf("Kotlin"),
    missingSkills = listOf("GraphQL"),
    relevantExperience = listOf("Android Developer at Acme"),
    missingQualifications = emptyList(),
    recommendedImprovements = improvements,
    interviewTopics = topics,
    explanation = "Good overlap.",
    source = AnalysisSource.DemoAi,
    createdAt = createdAt,
)
