package com.careerassistant.core.data.demo

import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.SkillLevel
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import java.time.Duration
import java.time.LocalDate

/**
 * Realistic sample content, so the app is fully explorable without an account, a CV
 * or a paid AI backend. The profile and applications are written to the database on
 * first launch (and are then the user's to edit). Names and companies are fictional.
 */
internal object DemoContent {

    val profile = UserProfile(
        personalInfo = PersonalInfo(
            fullName = "Deniz Kaya",
            headline = "Senior Android Developer",
            email = "deniz.kaya@example.com",
            phone = "+90 555 010 2030",
            location = "Istanbul, Türkiye",
            summary = "Android developer with 7 years of experience building consumer fintech and " +
                "health apps used by millions. I care about fast, accessible Compose UIs, modular " +
                "architecture and shipping safely with strong test coverage.",
            preferredPositions = listOf("Senior Android Engineer", "Mobile Platform Engineer"),
            careerGoals = "",
        ),
        experiences = listOf(
            WorkExperience(
                title = "Senior Android Developer",
                company = "Fintory",
                location = "Istanbul",
                startDate = LocalDate.of(2022, 3, 1),
                isCurrent = true,
                description = "Lead the migration of the payments app to Jetpack Compose and a multi-module " +
                    "architecture. Cut cold start time by 38% and raised the crash-free rate to 99.8%.",
            ),
            WorkExperience(
                title = "Android Developer",
                company = "Pathway Health",
                location = "Ankara",
                startDate = LocalDate.of(2019, 6, 1),
                endDate = LocalDate.of(2022, 2, 28),
                description = "Built offline-first appointment booking with Room and WorkManager. " +
                    "Mentored two junior developers.",
            ),
        ),
        education = listOf(
            Education(
                institution = "Middle East Technical University",
                degree = "BSc",
                fieldOfStudy = "Computer Engineering",
                startDate = LocalDate.of(2014, 9, 1),
                endDate = LocalDate.of(2018, 6, 30),
            ),
        ),
        skills = listOf(
            Skill(name = "Kotlin", level = SkillLevel.Expert),
            Skill(name = "Jetpack Compose", level = SkillLevel.Advanced),
            Skill(name = "Coroutines & Flow", level = SkillLevel.Advanced),
            Skill(name = "Room", level = SkillLevel.Advanced),
            Skill(name = "Hilt", level = SkillLevel.Intermediate),
            Skill(name = "CI/CD", level = SkillLevel.Intermediate),
        ),
    )

    /**
     * A realistic CV as plain text, laid out the way PDF text extraction returns it. It
     * is decent but improvable (an unquantified role, a vague one), so the CV check has
     * something to say about it.
     */
    val sampleCvText = """
        Deniz Kaya
        Senior Android Developer
        Istanbul, Türkiye | deniz.kaya@example.com | +90 555 010 2030 | linkedin.com/in/denizkaya

        SUMMARY
        Android developer with 7 years of experience building consumer fintech and health apps used by
        millions. I care about fast, accessible Compose UIs, modular architecture and shipping safely.

        EXPERIENCE
        Senior Android Developer | Fintory | Istanbul
        Mar 2022 – Present
        • Led the migration of the payments app to Jetpack Compose and a multi-module architecture with 14 feature modules.
        • Cut cold start time by 38% by deferring SDK initialisation and adding Baseline Profiles.
        • Raised the crash-free rate from 98.9% to 99.8% with stricter error handling and alerting.
        • Mentor three developers and run the weekly Android architecture review.
        Android Developer — Pathway Health, Ankara
        Jun 2019 - Feb 2022
        • Responsible for the appointment booking flow and its integration with the clinic scheduling API.
        • Built offline-first sync with Room and WorkManager so patients could book without a connection.
        Junior Android Developer, Brightloop
        09/2017 - 05/2019
        • Worked on UI bug fixes and small features.

        EDUCATION
        Middle East Technical University
        BSc in Computer Engineering
        2014 - 2018

        SKILLS
        Languages: Kotlin, Java
        Android: Jetpack Compose, Coroutines, Flow, Room, Hilt, Retrofit, WorkManager
        Tools: Git, Gradle, GitHub Actions, Firebase Crashlytics

        PROJECTS
        Habitly — open-source habit tracker
        • Compose and Room app with 10k downloads on Google Play.

        CERTIFICATIONS
        Associate Android Developer (Google), 2020

        LANGUAGES
        Turkish (Native), English (Fluent), German (A2)
    """.trimIndent()

    /** A sample application and how long ago it was added. */
    class SampleApplication(val details: ApplicationDetails, val age: Duration)

    /** Applications spread across the pipeline, dated relative to [today]. */
    fun applications(today: LocalDate): List<SampleApplication> = listOf(
        sample(
            days = 1,
            ApplicationDetails(
                company = "Northwind Labs",
                position = "Senior Android Engineer",
                location = "Remote · EU",
                jobUrl = "https://careers.example.com/northwind/senior-android",
                status = ApplicationStatus.Interested,
                notes = "86% match. Ask about their Compose testing setup before applying.",
            ),
        ),
        sample(
            days = 2,
            ApplicationDetails(
                company = "Brightloop",
                position = "Staff Mobile Engineer",
                location = "Amsterdam · Hybrid",
                status = ApplicationStatus.Interested,
                notes = "Stretch role. Needs stronger system design examples.",
            ),
        ),
        sample(
            days = 4,
            ApplicationDetails(
                company = "Lumen Mobility",
                position = "Android Developer",
                location = "Berlin · Hybrid",
                status = ApplicationStatus.Applied,
                appliedDate = today.minusDays(4),
                notes = "Referred by a former colleague.",
            ),
        ),
        sample(
            days = 9,
            ApplicationDetails(
                company = "Cobalt Bank",
                position = "Senior Android Engineer",
                location = "Istanbul · On-site",
                status = ApplicationStatus.Applied,
                appliedDate = today.minusDays(9),
            ),
        ),
        sample(
            days = 12,
            ApplicationDetails(
                company = "Quill Learning",
                position = "Mobile Engineer (Android)",
                location = "Remote",
                status = ApplicationStatus.Assessment,
                appliedDate = today.minusDays(12),
                notes = "Take-home: offline notes app, due in 5 days.",
            ),
        ),
        sample(
            days = 15,
            ApplicationDetails(
                company = "Pathway Health",
                position = "Android Developer (Kotlin)",
                location = "Berlin · On-site",
                status = ApplicationStatus.Interview,
                appliedDate = today.minusDays(15),
                interviewDate = today.plusDays(3),
                notes = "Technical round with the platform team. Revise Room migrations and WorkManager.",
            ),
        ),
        sample(
            days = 21,
            ApplicationDetails(
                company = "Orbitly",
                position = "Senior Android Developer",
                location = "Remote · EU",
                status = ApplicationStatus.Interview,
                appliedDate = today.minusDays(21),
                interviewDate = today.plusDays(8),
                notes = "Final round: system design + behavioural.",
            ),
        ),
        sample(
            days = 30,
            ApplicationDetails(
                company = "Tessera Games",
                position = "Android Engineer",
                location = "Istanbul · Hybrid",
                status = ApplicationStatus.Offer,
                appliedDate = today.minusDays(30),
                interviewDate = today.minusDays(10),
                notes = "Offer received. Decision due end of next week.",
            ),
        ),
        sample(
            days = 35,
            ApplicationDetails(
                company = "Greenline Logistics",
                position = "Mobile Developer",
                location = "Izmir · On-site",
                status = ApplicationStatus.Rejected,
                appliedDate = today.minusDays(35),
                notes = "Looking for more Flutter experience.",
            ),
        ),
    )

    private fun sample(days: Long, details: ApplicationDetails) =
        SampleApplication(details, Duration.ofDays(days).plusHours(days % 5))

    /** A fictional posting that overlaps well, but not completely, with the sample profile and CV. */
    val sampleJobPosting = JobPosting(
        title = "Senior Android Engineer",
        company = "Northwind Labs",
        location = "Remote (EU)",
        description = """
            Northwind Labs builds the banking app used by 2 million small businesses across Europe. We are looking for a
            Senior Android Engineer to join our Mobile Platform team.

            What you will do
            - Build new features end to end in Kotlin and Jetpack Compose
            - Shape our modular architecture (MVVM, Clean Architecture, Hilt) and help the team adopt it
            - Improve performance, startup time and accessibility of the app
            - Own our UI testing strategy and keep the CI/CD pipeline fast and reliable
            - Mentor mid-level engineers and take part in code reviews

            What we are looking for
            - 5+ years of professional Android development experience
            - Strong knowledge of Kotlin, Coroutines and Flow
            - Experience with Jetpack Compose, Room and Retrofit
            - Solid unit testing and UI testing practice (JUnit, Espresso or Compose testing)
            - Fluent English

            Nice to have
            - Kotlin Multiplatform
            - GraphQL
            - Experience in fintech or payments
        """.trimIndent(),
    )
}
