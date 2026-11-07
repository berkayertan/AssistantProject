package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewRole
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.testJobMatch
import com.careerassistant.core.testing.repository.FakeAiRepository
import com.careerassistant.core.testing.repository.FakeInterviewRepository
import com.careerassistant.core.testing.repository.FakeJobMatchRepository
import com.careerassistant.core.testing.repository.FakeProfileRepository
import com.careerassistant.core.testing.repository.FakeResumeRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

class InterviewUseCasesTest {

    private val clock = Clock.fixed(TEST_NOW, ZoneOffset.UTC)
    private val ai = FakeAiRepository()
    private val interviews = FakeInterviewRepository()
    private val matches = FakeJobMatchRepository()
    private val questioner = InterviewQuestioner(ai, FakeProfileRepository(), FakeResumeRepository(), matches, clock)
    private val finish = FinishInterviewUseCase(interviews)
    private val askNext = AskNextQuestionUseCase(interviews, questioner, finish)
    private val start = StartInterviewUseCase(questioner, interviews)
    private val submit = SubmitInterviewAnswerUseCase(interviews, ai, askNext, clock)

    private suspend fun session(id: Long) = interviews.observeSession(id).first()!!

    @Test
    fun `a full interview asks one question at a time and completes with the average score`() = runTest {
        val id = (start(InterviewType.AndroidDeveloper, InterviewDifficulty.Senior) as InterviewStartResult.Started).sessionId
        assertEquals("Question 1", session(id).pendingQuestion!!.content)

        repeat(InterviewSession.QUESTIONS_PER_SESSION - 1) { index ->
            ai.evaluationScore = 60 + index * 10
            assertEquals(InterviewStepResult.Continued, submit(id, "Answer $index"))
        }
        ai.evaluationScore = 100
        val last = submit(id, "Final answer")

        // Scores 60, 70, 80, 90, 100.
        assertEquals(InterviewStepResult.Completed(80), last)
        val done = session(id)
        assertTrue(done.isComplete)
        assertEquals(InterviewSession.QUESTIONS_PER_SESSION, done.questionCount)
        assertEquals(
            listOf(InterviewRole.Question, InterviewRole.Answer, InterviewRole.Feedback),
            done.messages.take(3).map { it.role },
        )
        assertEquals(InterviewSession.QUESTIONS_PER_SESSION, done.turns().size)
    }

    @Test
    fun `a failed evaluation stores nothing, a failed next question can be retried`() = runTest {
        val id = (start(InterviewType.Behavioral, InterviewDifficulty.Junior) as InterviewStartResult.Started).sessionId

        ai.failWith = AiError.Network
        assertEquals(InterviewStepResult.EvaluationFailed(AiError.Network), submit(id, "My answer"))
        assertEquals(1, session(id).messages.size)

        ai.failWith = null
        ai.questionFailure = AiError.Timeout
        assertEquals(InterviewStepResult.NextQuestionFailed(AiError.Timeout), submit(id, "My answer"))
        assertTrue(session(id).needsNextQuestion)

        ai.questionFailure = null
        assertEquals(InterviewStepResult.Continued, askNext(id))
        assertEquals("Question 2", session(id).pendingQuestion!!.content)
    }

    @Test
    fun `ending early scores the answers given, and blank answers are rejected`() = runTest {
        val id = (start(InterviewType.KotlinDeveloper, InterviewDifficulty.MidLevel) as InterviewStartResult.Started).sessionId
        assertEquals(InterviewStepResult.EmptyAnswer, submit(id, "   "))
        ai.evaluationScore = 55
        submit(id, "An answer")

        assertEquals(55, finish(id))
        assertTrue(session(id).isComplete)
        assertEquals(InterviewStepResult.NotWaitingForAnswer, submit(id, "Too late"))
    }

    @Test
    fun `a job-tailored interview sends the job's topics and gaps with every question`() = runTest {
        val matchId = matches.saveMatch(testJobMatch(topics = listOf("Compose state"), title = "Android Lead"))
        val jobId = matches.matches.value.single { it.id == matchId }.jobDescriptionId

        val id = (start(InterviewType.AndroidDeveloper, InterviewDifficulty.Senior, jobId) as InterviewStartResult.Started).sessionId
        submit(id, "An answer")

        assertEquals(jobId, session(id).jobDescriptionId)
        assertEquals(listOf("Android Lead", "Android Lead"), ai.questionRequests.map { it.job?.title })
        assertEquals(listOf("Compose state"), ai.questionRequests.first().job?.interviewTopics)
    }

    @Test
    fun `a job title suggests a track and level`() {
        assertEquals(InterviewType.KotlinDeveloper, InterviewTrack.forJobTitle("Senior Kotlin Backend Engineer"))
        assertEquals(InterviewType.GeneralSoftwareEngineer, InterviewTrack.forJobTitle("JavaScript Developer"))
        assertEquals(InterviewDifficulty.Senior, InterviewTrack.levelForJobTitle("Staff Mobile Engineer"))
        assertEquals(InterviewDifficulty.Junior, InterviewTrack.levelForJobTitle("Graduate Android Developer"))
    }
}
