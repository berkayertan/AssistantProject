package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.model.Recommendation

/**
 * Picks the home screen's next steps: the most important fixes from the primary CV's
 * latest review, interleaved with improvements and interview topics from the newest job
 * match, so one source can't crowd out the other.
 */
object RecommendationPlanner {

    fun plan(
        primaryResumeId: Long?,
        cvAnalysis: CvAnalysis?,
        latestMatch: JobMatch?,
        limit: Int,
    ): List<Recommendation> {
        val cv = if (primaryResumeId != null && cvAnalysis != null) {
            cvAnalysis.topRecommendations.map { Recommendation.ImproveCv(primaryResumeId, it) }
        } else {
            emptyList()
        }
        val tailor = latestMatch?.let { match ->
            match.recommendedImprovements.map {
                Recommendation.TailorForJob(match.id, match.posting.title, match.posting.company, it)
            }
        }.orEmpty()
        val topics = latestMatch?.let { match ->
            match.interviewTopics.take(1).map {
                Recommendation.PrepareTopic(match.id, match.posting.title, match.posting.company, it)
            }
        }.orEmpty()

        val sources = listOf(cv, tailor, topics)
        return buildList {
            var index = 0
            while (size < limit && sources.any { index < it.size }) {
                sources.forEach { source -> if (index < source.size && size < limit) add(source[index]) }
                index++
            }
        }
    }
}
