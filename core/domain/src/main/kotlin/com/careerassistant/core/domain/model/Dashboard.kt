package com.careerassistant.core.domain.model

/** Everything the home screen shows, assembled by [com.careerassistant.core.domain.usecase.ObserveDashboardUseCase]. */
data class Dashboard(
    val user: UserSummary,
    /** Latest review of the primary CV; null if it was never analysed or there is no CV. */
    val cvScore: CvScoreSummary?,
    val primaryResumeId: Long?,
    val applicationStats: ApplicationStats,
    val interviewProgress: InterviewProgress,
    val recentMatches: List<JobMatchPreview>,
    val recommendations: List<Recommendation>,
    /** True while AI results are simulated by the built-in demo provider. */
    val isAiDemoMode: Boolean,
)
