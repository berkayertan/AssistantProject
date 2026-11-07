package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.AnswerEvaluationRequest
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewJobContext
import com.careerassistant.core.domain.model.InterviewMessage
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.InterviewQuestionRequest
import com.careerassistant.core.domain.model.InterviewRole
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.model.InterviewSessionSummary
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.repository.AiRepository
import com.careerassistant.core.domain.repository.InterviewRepository
import com.careerassistant.core.domain.repository.JobMatchRepository
import com.careerassistant.core.domain.repository.ProfileRepository
import com.careerassistant.core.domain.repository.ResumeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.Clock
import javax.inject.Inject
import kotlin.math.roundToInt

class ObserveInterviewSessionsUseCase @Inject constructor(private val repository: InterviewRepository) {
    operator fun invoke(): Flow<List<InterviewSessionSummary>> = repository.observeSessions()
}

class ObserveInterviewSessionUseCase @Inject constructor(private val repository: InterviewRepository) {
    operator fun invoke(id: Long): Flow<InterviewSession?> = repository.observeSession(id)
}

class ObserveInterviewProgressUseCase @Inject constructor(private val repository: InterviewRepository) {
    operator fun invoke(): Flow<InterviewProgress> = repository.observeProgress()
}

class DeleteInterviewSessionUseCase @Inject constructor(private val repository: InterviewRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteSession(id)
}

/** Builds the interviewer's next question from the session so far, the profile and the primary CV. */
class InterviewQuestioner @Inject constructor(
    private val aiRepository: AiRepository,
    private val profileRepository: ProfileRepository,
    private val resumeRepository: ResumeRepository,
    private val jobMatchRepository: JobMatchRepository,
    private val clock: Clock,
) {
    suspend fun ask(
        type: InterviewType,
        difficulty: InterviewDifficulty,
        session: InterviewSession?,
        jobDescriptionId: Long? = session?.jobDescriptionId,
    ): InterviewMessage {
        val turns = session?.turns().orEmpty()
        val job = jobDescriptionId?.let { jobMatchRepository.findMatchForJob(it) }?.let(InterviewJobContext::from)
        val text = aiRepository.nextInterviewQuestion(
            InterviewQuestionRequest(
                type = type,
                difficulty = difficulty,
                previousTurns = turns,
                questionNumber = turns.size + 1,
                totalQuestions = InterviewSession.QUESTIONS_PER_SESSION,
                profile = profileRepository.observeProfile().first(),
                resume = primaryResume(),
                job = job,
            ),
        )
        return InterviewMessage(role = InterviewRole.Question, content = text, createdAt = clock.instant())
    }

    private suspend fun primaryResume(): Resume? {
        val id = resumeRepository.observeResumes().first().firstOrNull { it.isPrimary }?.id ?: return null
        return resumeRepository.observeResume(id).first()
    }
}

sealed interface InterviewStartResult {
    data class Started(val sessionId: Long) : InterviewStartResult
    data class Failed(val error: AiError) : InterviewStartResult
}

/**
 * Starts a session once its first question is ready, so no empty sessions are stored.
 * With [jobDescriptionId], questions focus on that saved posting's topics and gaps.
 */
class StartInterviewUseCase @Inject constructor(
    private val questioner: InterviewQuestioner,
    private val repository: InterviewRepository,
) {
    suspend operator fun invoke(
        type: InterviewType,
        difficulty: InterviewDifficulty,
        jobDescriptionId: Long? = null,
    ): InterviewStartResult = try {
        val question = questioner.ask(type, difficulty, session = null, jobDescriptionId = jobDescriptionId)
        InterviewStartResult.Started(repository.createSession(type, difficulty, jobDescriptionId, question))
    } catch (e: AiException) {
        InterviewStartResult.Failed(e.error)
    }
}

/** A sensible track for a job title, e.g. Kotlin for "Kotlin Backend Engineer". */
object InterviewTrack {
    fun forJobTitle(title: String): InterviewType {
        val lower = title.lowercase()
        return when {
            "android" in lower || "mobile" in lower -> InterviewType.AndroidDeveloper
            "kotlin" in lower -> InterviewType.KotlinDeveloper
            "java" in lower && "javascript" !in lower -> InterviewType.JavaDeveloper
            else -> InterviewType.GeneralSoftwareEngineer
        }
    }

    /** A level for a job title: senior/lead roles are senior, junior/intern roles junior. */
    fun levelForJobTitle(title: String): InterviewDifficulty {
        val lower = title.lowercase()
        return when {
            listOf("senior", "lead", "staff", "principal", "sr.").any { it in lower } -> InterviewDifficulty.Senior
            listOf("junior", "intern", "graduate", "jr.").any { it in lower } -> InterviewDifficulty.Junior
            else -> InterviewDifficulty.MidLevel
        }
    }
}

sealed interface InterviewStepResult {
    /** The answer was evaluated and the next question asked. */
    data object Continued : InterviewStepResult

    /** That was the last question; the session is complete. */
    data class Completed(val overallScore: Int?) : InterviewStepResult

    /** The answer was evaluated, but the next question failed; retry with [AskNextQuestionUseCase]. */
    data class NextQuestionFailed(val error: AiError) : InterviewStepResult

    /** The answer could not be evaluated; nothing was stored, so the user can resend it. */
    data class EvaluationFailed(val error: AiError) : InterviewStepResult

    data object EmptyAnswer : InterviewStepResult
    data object TooLong : InterviewStepResult
    data object NotWaitingForAnswer : InterviewStepResult
}

/**
 * Handles one turn: evaluates the answer, stores answer and feedback together, then asks
 * the next question (or completes the session after the last one).
 */
class SubmitInterviewAnswerUseCase @Inject constructor(
    private val repository: InterviewRepository,
    private val aiRepository: AiRepository,
    private val askNext: AskNextQuestionUseCase,
    private val clock: Clock,
) {
    suspend operator fun invoke(sessionId: Long, answer: String): InterviewStepResult {
        val text = answer.trim()
        if (text.isEmpty()) return InterviewStepResult.EmptyAnswer
        if (text.length > MAX_ANSWER_LENGTH) return InterviewStepResult.TooLong
        val session = repository.observeSession(sessionId).first() ?: return InterviewStepResult.NotWaitingForAnswer
        val question = session.pendingQuestion ?: return InterviewStepResult.NotWaitingForAnswer

        val evaluation = try {
            aiRepository.evaluateAnswer(AnswerEvaluationRequest(session.type, session.difficulty, question.content, text))
        } catch (e: AiException) {
            return InterviewStepResult.EvaluationFailed(e.error)
        }
        val now = clock.instant()
        repository.addMessages(
            sessionId,
            listOf(
                InterviewMessage(role = InterviewRole.Answer, content = text, createdAt = now),
                InterviewMessage(
                    role = InterviewRole.Feedback,
                    content = "",
                    score = evaluation.score.coerceIn(0, 100),
                    strengths = evaluation.strengths,
                    weaknesses = evaluation.weaknesses,
                    improvedAnswer = evaluation.improvedAnswer,
                    createdAt = now,
                ),
            ),
        )
        return askNext(sessionId)
    }

    companion object {
        const val MAX_ANSWER_LENGTH = 4_000
    }
}

/** Asks the next question, or completes the session when all questions are answered. */
class AskNextQuestionUseCase @Inject constructor(
    private val repository: InterviewRepository,
    private val questioner: InterviewQuestioner,
    private val finish: FinishInterviewUseCase,
) {
    suspend operator fun invoke(sessionId: Long): InterviewStepResult {
        val session = repository.observeSession(sessionId).first() ?: return InterviewStepResult.NotWaitingForAnswer
        if (session.answeredCount >= InterviewSession.QUESTIONS_PER_SESSION) {
            return InterviewStepResult.Completed(finish(sessionId))
        }
        if (!session.needsNextQuestion) return InterviewStepResult.Continued
        return try {
            repository.addMessages(sessionId, listOf(questioner.ask(session.type, session.difficulty, session)))
            InterviewStepResult.Continued
        } catch (e: AiException) {
            InterviewStepResult.NextQuestionFailed(e.error)
        }
    }
}

/** Ends a session (also early); its score is the average of the answers given. Returns that score. */
class FinishInterviewUseCase @Inject constructor(private val repository: InterviewRepository) {
    suspend operator fun invoke(sessionId: Long): Int? {
        val session = repository.observeSession(sessionId).first() ?: return null
        if (session.isComplete) return session.overallScore
        val score = session.answerScores.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
        repository.completeSession(sessionId, score)
        return score
    }
}
