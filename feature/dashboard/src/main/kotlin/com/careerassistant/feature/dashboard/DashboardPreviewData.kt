package com.careerassistant.feature.dashboard

import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.CvScoreSummary
import com.careerassistant.core.domain.model.Dashboard
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.JobMatchPreview
import com.careerassistant.core.domain.model.Recommendation
import com.careerassistant.core.domain.model.UserSummary
import java.time.Instant

/** Static data for Compose previews. Never used at runtime. */
internal object DashboardPreviewData {
    private val now: Instant = Instant.parse("2026-11-05T09:00:00Z")

    private val keywords = CvCategoryScore(CvScoreCategory.Keywords, 66)

    val dashboard = Dashboard(
        user = UserSummary("Deniz Kaya", "Senior Android Developer", "Istanbul, Türkiye", 72),
        cvScore = CvScoreSummary(
            overallScore = 78,
            categories = listOf(CvCategoryScore(CvScoreCategory.AtsCompatibility, 84), keywords),
            analyzedAt = now,
        ),
        applicationStats = ApplicationStats(
            countsByStatus = mapOf(
                ApplicationStatus.Interested to 3,
                ApplicationStatus.Applied to 5,
                ApplicationStatus.Assessment to 2,
                ApplicationStatus.Interview to 2,
                ApplicationStatus.Offer to 1,
                ApplicationStatus.Rejected to 3,
            ),
            addedThisWeek = 3,
        ),
        interviewProgress = InterviewProgress(14, 3, 5, listOf(58, 63, 61, 70, 74, 72, 81)),
        primaryResumeId = 1,
        recentMatches = listOf(
            JobMatchPreview(1, "Senior Android Engineer", "Northwind Labs", "Remote · EU", 86, now),
            JobMatchPreview(2, "Mobile Platform Engineer", "Fintory", "Istanbul · Hybrid", 74, now),
        ),
        recommendations = listOf(
            Recommendation.ImproveCv(
                resumeId = 1,
                finding = CvFinding(CvScoreCategory.ExperiencePresentation, FindingSeverity.Medium, FindingCode.NoMetrics, "Android Developer"),
            ),
            Recommendation.TailorForJob(1, "Senior Android Engineer", "Northwind Labs", "Mention Compose UI testing in your current role."),
        ),
        isAiDemoMode = true,
    )

    val successState = DashboardUiState.Success(
        greeting = Greeting.Morning,
        dashboard = dashboard,
        cvAnalyzedDaysAgo = 2,
        cvFocusArea = keywords,
    )

    val noOpActions = DashboardNavigationActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {})
}
