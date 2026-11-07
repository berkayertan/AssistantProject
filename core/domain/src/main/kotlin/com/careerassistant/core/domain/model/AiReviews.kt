package com.careerassistant.core.domain.model

/** What the AI needs to review a CV. The on-device check is included so the AI builds on it. */
data class CvReviewRequest(
    val resume: Resume,
    val targetRole: String,
    val profile: UserProfile,
    val onDeviceCheck: CvAnalysis,
)

/** The AI's review of a CV. Scores are 0-100 and describe the CV, not hiring chances. */
data class CvReview(
    val overallScore: Int,
    val categoryScores: List<CvCategoryScore>,
    val summary: String,
    val strengths: List<String>,
    val suggestions: List<AiSuggestion>,
    val matchedKeywords: List<String>,
    val missingKeywords: List<String>,
    val source: AnalysisSource,
)

/** A free-text improvement suggested by the AI. */
data class AiSuggestion(
    val category: CvScoreCategory,
    val severity: FindingSeverity,
    val text: String,
)

data class JobMatchRequest(
    val resume: Resume,
    val posting: JobPosting,
    val profile: UserProfile,
)

/** The AI's comparison of a CV with a job posting. */
data class JobMatchReview(
    /** 0-100 alignment between the CV and the posting; not a hiring probability. */
    val matchScore: Int,
    val matchingSkills: List<String>,
    val missingSkills: List<String>,
    val relevantExperience: List<String>,
    val missingQualifications: List<String>,
    val recommendedImprovements: List<String>,
    val interviewTopics: List<String>,
    /** Why the CV does or does not fit the role, in a few sentences. */
    val explanation: String,
    /** Title, company and location read from the posting, used when the user left them empty. */
    val detectedTitle: String?,
    val detectedCompany: String?,
    val detectedLocation: String?,
    val source: AnalysisSource,
)

data class InterviewQuestionRequest(
    val type: InterviewType,
    val difficulty: InterviewDifficulty,
    /** Earlier questions and answers, oldest first, so the next question can follow up. */
    val previousTurns: List<InterviewTurn>,
    val questionNumber: Int,
    val totalQuestions: Int,
    val profile: UserProfile,
    /** The primary CV, if any, to ground questions in the candidate's experience. */
    val resume: Resume?,
    /** Set when the interview prepares for a specific job. */
    val job: InterviewJobContext? = null,
)

data class AnswerEvaluationRequest(
    val type: InterviewType,
    val difficulty: InterviewDifficulty,
    val question: String,
    val answer: String,
)

data class AnswerEvaluation(
    /** 0-100: quality of this answer for the level, not a hiring prediction. */
    val score: Int,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val improvedAnswer: String,
    val source: AnalysisSource,
)

data class CoverLetterRequest(
    val resume: Resume,
    val profile: UserProfile,
    val input: CoverLetterInput,
)

data class GeneratedCoverLetter(val text: String, val source: AnalysisSource)
