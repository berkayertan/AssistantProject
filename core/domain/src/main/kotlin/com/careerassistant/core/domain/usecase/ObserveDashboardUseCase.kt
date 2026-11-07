package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.AiMode
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.Dashboard
import com.careerassistant.core.domain.repository.AiRepository
import com.careerassistant.core.domain.repository.InterviewRepository
import com.careerassistant.core.domain.repository.JobMatchRepository
import com.careerassistant.core.domain.repository.ResumeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Assembles the home screen from the user's own data: profile summary, the primary CV's
 * latest review, tracker statistics, interview practice, saved job matches and the next
 * steps derived from them.
 */
class ObserveDashboardUseCase @Inject constructor(
    private val observeUserSummary: ObserveUserSummaryUseCase,
    private val observeApplicationStats: ObserveApplicationStatsUseCase,
    private val resumeRepository: ResumeRepository,
    private val jobMatchRepository: JobMatchRepository,
    private val interviewRepository: InterviewRepository,
    private val aiRepository: AiRepository,
) {
    operator fun invoke(): Flow<Dashboard> = combine(
        observeUserSummary(),
        observeApplicationStats(),
        observePrimaryCv(),
        jobMatchRepository.observeMatches(),
        interviewRepository.observeProgress(),
    ) { user, applicationStats, primaryCv, matches, interviewProgress ->
        val newestFirst = matches.sortedByDescending { it.createdAt }
        Dashboard(
            user = user,
            cvScore = primaryCv.analysis?.toScoreSummary(),
            primaryResumeId = primaryCv.resumeId,
            applicationStats = applicationStats,
            interviewProgress = interviewProgress,
            recentMatches = newestFirst.take(MAX_RECENT_MATCHES).map { it.toPreview() },
            recommendations = RecommendationPlanner.plan(
                primaryResumeId = primaryCv.resumeId,
                cvAnalysis = primaryCv.analysis,
                latestMatch = newestFirst.firstOrNull(),
                limit = MAX_RECOMMENDATIONS,
            ),
            isAiDemoMode = aiRepository.mode == AiMode.Demo,
        )
    }

    private class PrimaryCv(val resumeId: Long?, val analysis: CvAnalysis?)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePrimaryCv(): Flow<PrimaryCv> = resumeRepository.observeResumes()
        .map { resumes -> resumes.firstOrNull { it.isPrimary }?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(PrimaryCv(null, null))
            } else {
                resumeRepository.observeLatestAnalysis(id).map { PrimaryCv(id, it) }
            }
        }

    companion object {
        const val MAX_RECENT_MATCHES = 5
        const val MAX_RECOMMENDATIONS = 3
    }
}
