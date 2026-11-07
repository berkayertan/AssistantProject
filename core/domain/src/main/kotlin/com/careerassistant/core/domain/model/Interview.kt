package com.careerassistant.core.domain.model

import java.time.Instant

enum class InterviewType {
    AndroidDeveloper,
    KotlinDeveloper,
    JavaDeveloper,
    GeneralSoftwareEngineer,
    Behavioral,
}

data class InterviewProgress(
    val completedSessions: Int,
    val sessionsThisWeek: Int,
    val weeklyGoal: Int,
    /** Scores (0-100) of the most recent sessions, oldest first. */
    val recentScores: List<Int>,
) {
    val averageScore: Int?
        get() = recentScores.takeIf { it.isNotEmpty() }?.average()?.toInt()

    /** Weekly goal completion clamped to 0.0..1.0. */
    val weeklyGoalProgress: Float
        get() = if (weeklyGoal <= 0) 0f else (sessionsThisWeek.toFloat() / weeklyGoal).coerceIn(0f, 1f)

    companion object {
        /** Practice sessions per week the app encourages. */
        const val DEFAULT_WEEKLY_GOAL = 3

        /** How many recent scores the progress chart shows. */
        const val MAX_RECENT_SCORES = 7

        val None = InterviewProgress(0, 0, DEFAULT_WEEKLY_GOAL, emptyList())
    }
}

enum class InterviewDifficulty {
    Junior,
    MidLevel,
    Senior,
}

/** Who wrote a message in an interview. */
enum class InterviewRole {
    /** The interviewer's question. */
    Question,

    /** The candidate's answer. */
    Answer,

    /** The interviewer's evaluation of the answer before it. */
    Feedback,
}

data class InterviewMessage(
    val id: Long = 0,
    val role: InterviewRole,
    val content: String,
    /** 0-100, only on [InterviewRole.Feedback]. Rates the answer, not the candidate. */
    val score: Int? = null,
    val strengths: List<String> = emptyList(),
    val weaknesses: List<String> = emptyList(),
    /** A stronger version of the answer, only on feedback. */
    val improvedAnswer: String? = null,
    val createdAt: Instant,
)

/** A practice interview: questions, answers and feedback in the order they happened. */
data class InterviewSession(
    val id: Long,
    val type: InterviewType,
    val difficulty: InterviewDifficulty,
    val startedAt: Instant,
    val completedAt: Instant?,
    val overallScore: Int?,
    val messages: List<InterviewMessage>,
    /** The saved job posting the interview is tailored to, if any. */
    val jobDescriptionId: Long? = null,
    /** Title and company of that posting, for display. */
    val job: JobPosting? = null,
) {
    val isComplete: Boolean get() = completedAt != null
    val questionCount: Int get() = messages.count { it.role == InterviewRole.Question }
    val answeredCount: Int get() = messages.count { it.role == InterviewRole.Feedback }

    /** The question waiting for an answer, if the last message is one. */
    val pendingQuestion: InterviewMessage?
        get() = messages.lastOrNull()?.takeIf { it.role == InterviewRole.Question && !isComplete }

    /** True when the last answer was evaluated but the next question is still missing. */
    val needsNextQuestion: Boolean
        get() = !isComplete && messages.lastOrNull()?.role == InterviewRole.Feedback && answeredCount < QUESTIONS_PER_SESSION

    val answerScores: List<Int> get() = messages.filter { it.role == InterviewRole.Feedback }.mapNotNull { it.score }

    /** Question/answer/score triples so far, for the AI's context. */
    fun turns(): List<InterviewTurn> = buildList {
        var question: String? = null
        var answer: String? = null
        messages.forEach { message ->
            when (message.role) {
                InterviewRole.Question -> question = message.content
                InterviewRole.Answer -> answer = message.content
                InterviewRole.Feedback -> {
                    val q = question
                    val a = answer
                    if (q != null && a != null) add(InterviewTurn(q, a, message.score))
                    question = null
                    answer = null
                }
            }
        }
    }

    companion object {
        const val QUESTIONS_PER_SESSION = 5
    }
}

/** A row in the interview history. */
data class InterviewSessionSummary(
    val id: Long,
    val type: InterviewType,
    val difficulty: InterviewDifficulty,
    val startedAt: Instant,
    val completedAt: Instant?,
    val overallScore: Int?,
    val answeredCount: Int,
    val jobTitle: String? = null,
    val jobCompany: String? = null,
) {
    val isComplete: Boolean get() = completedAt != null
}

/** What a job-tailored interview focuses on, taken from a saved job match. */
data class InterviewJobContext(
    val title: String,
    val company: String,
    val interviewTopics: List<String>,
    val missingSkills: List<String>,
    val matchingSkills: List<String>,
) {
    companion object {
        fun from(match: JobMatch) = InterviewJobContext(
            title = match.posting.title,
            company = match.posting.company,
            interviewTopics = match.interviewTopics,
            missingSkills = match.missingSkills,
            matchingSkills = match.matchingSkills,
        )
    }
}

/** One answered question, as context for the next question. */
data class InterviewTurn(val question: String, val answer: String, val score: Int?)
