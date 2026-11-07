package com.careerassistant.core.domain.model

/**
 * A next step shown on the home screen, taken from the user's latest CV review and job
 * matches. Each one points at the screen where it can be acted on.
 */
sealed interface Recommendation {
    /** Stable identity for lists. */
    val key: String

    /** Fix an issue found in the primary CV. */
    data class ImproveCv(val resumeId: Long, val finding: CvFinding) : Recommendation {
        override val key: String get() = "cv:$resumeId:${finding.code}:${finding.subject}"
    }

    /** Change the CV to fit a job the user matched against. */
    data class TailorForJob(
        val matchId: Long,
        val jobTitle: String,
        val company: String,
        val improvement: String,
    ) : Recommendation {
        override val key: String get() = "tailor:$matchId:$improvement"
    }

    /** Prepare an interview topic that a matched job is likely to cover. */
    data class PrepareTopic(
        val matchId: Long,
        val jobTitle: String,
        val company: String,
        val topic: String,
    ) : Recommendation {
        override val key: String get() = "topic:$matchId:$topic"
    }
}
