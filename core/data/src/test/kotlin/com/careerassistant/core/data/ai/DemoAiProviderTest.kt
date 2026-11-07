package com.careerassistant.core.data.ai

import com.careerassistant.core.data.ai.demo.DemoAiProvider
import com.careerassistant.core.data.ai.demo.DemoJobMatcher
import com.careerassistant.core.data.demo.DemoContent
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.AnswerEvaluationRequest
import com.careerassistant.core.domain.model.CoverLetterInput
import com.careerassistant.core.domain.model.CoverLetterRequest
import com.careerassistant.core.domain.model.CoverLetterTone
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewJobContext
import com.careerassistant.core.domain.model.InterviewQuestionRequest
import com.careerassistant.core.domain.model.InterviewTurn
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.domain.model.JobPosting
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset
import java.util.Locale

/** Runs the demo provider through the real repository, parser and prompts. */
class DemoAiProviderTest {

    private val scope = TestScope()
    private val provider = DemoAiProvider(Clock.fixed(AiTestData.now, ZoneOffset.UTC), latencyMillis = 0)
    private val repository = repositoryIn(Locale.ENGLISH)

    private fun repositoryIn(locale: Locale) =
        DefaultAiRepository(provider, AiResponseParser(), RetryPolicy(), AiLanguageProvider { locale }, StandardTestDispatcher(scope.testScheduler))

    @Test
    fun `the CV review is complete, grounded in the CV and deterministic`() = scope.runTest {
        val review = repository.reviewCv(AiTestData.cvReviewRequest)

        assertEquals(AnalysisSource.DemoAi, review.source)
        assertEquals(CvScoreCategory.entries.toSet(), review.categoryScores.map { it.category }.toSet())
        assertTrue(review.overallScore in 1..99)
        assertTrue(review.summary.startsWith("A strong CV for a Senior Android Engineer role"))
        // The strongest metric in the sample CV is quoted back, not invented.
        assertTrue(review.strengths.any { "Cut cold start time by 38%" in it })
        assertTrue(review.suggestions.isNotEmpty())
        assertEquals(AiTestData.cvReviewRequest.onDeviceCheck.missingKeywords, review.missingKeywords)

        assertEquals(review, repository.reviewCv(AiTestData.cvReviewRequest))
    }

    @Test
    fun `the sample job matches the sample CV well, with honest gaps`() = scope.runTest {
        val match = repository.matchJob(AiTestData.jobMatchRequest)

        assertTrue("score ${match.matchScore}", match.matchScore in 65..90)
        assertTrue(match.matchingSkills.containsAll(listOf("Kotlin", "Jetpack Compose", "Room", "Retrofit", "Hilt")))
        assertTrue(match.missingSkills.containsAll(listOf("Kotlin Multiplatform", "GraphQL")))
        assertTrue(match.matchingSkills.intersect(match.missingSkills.toSet()).isEmpty())
        assertTrue(match.relevantExperience.first().startsWith("Senior Android Developer at Fintory"))
        // Nice-to-haves are gaps, but not missing requirements.
        assertFalse(match.missingQualifications.any { "GraphQL" in it })
        assertTrue(match.interviewTopics.isNotEmpty())
        assertTrue("5+ years" in match.explanation)
    }

    @Test
    fun `a posting without details still gets title and company read from the text`() = scope.runTest {
        val bare = DemoContent.sampleJobPosting.copy(title = "", company = "", location = "")
        val match = repository.matchJob(AiTestData.jobMatchRequest.copy(posting = bare))

        assertEquals("Senior Android Engineer", match.detectedTitle)
        assertEquals("Northwind Labs", match.detectedCompany)
    }

    @Test
    fun `an unrelated posting scores low`() = scope.runTest {
        val posting = JobPosting(
            title = "Senior iOS Engineer",
            description = "We are hiring an iOS engineer. You will build our app in Swift and SwiftUI, " +
                "with UIKit for legacy screens, Core Data for storage and XCTest for testing. 6+ years required.",
        )
        val match = repository.matchJob(AiTestData.jobMatchRequest.copy(posting = posting))

        assertTrue("score ${match.matchScore}", match.matchScore < 40)
        assertTrue(match.missingSkills.containsAll(listOf("Swift", "SwiftUI", "UIKit")))
    }

    @Test
    fun `posting details are detected from labels and common phrasing`() {
        val labelled = "Job title: Platform Engineer\nCompany: Acme Corp\nLocation: Berlin, Germany\n\nWe build things."
        assertEquals("Platform Engineer", DemoJobMatcher.detectTitle(labelled))
        assertEquals("Acme Corp", DemoJobMatcher.detectCompany(labelled))
        assertEquals("Berlin, Germany", DemoJobMatcher.detectLocation(labelled))

        val prose = "Join Brightloop as we grow. This is a fully remote role, and we are looking for a Staff Mobile Engineer."
        assertEquals("Staff Mobile Engineer", DemoJobMatcher.detectTitle(prose))
        assertEquals("Brightloop", DemoJobMatcher.detectCompany(prose))
        assertEquals("Fully remote", DemoJobMatcher.detectLocation(prose))

        assertNull(DemoJobMatcher.detectTitle("This sentence is a long description of a company and what it does every day."))
    }

    @Test
    fun `the demo interviewer asks varied questions, follows up and grounds the score in the answer`() = scope.runTest {
        val first = repository.nextInterviewQuestion(
            InterviewQuestionRequest(
                InterviewType.AndroidDeveloper, InterviewDifficulty.Senior, emptyList(), 1, 5, DemoContent.profile, AiTestData.resume,
            ),
        )
        assertTrue(first.contains("Senior Android Developer at Fintory"))

        val bankQuestion = "What is a ViewModel for, and what should not go into it?"
        val followUp = repository.nextInterviewQuestion(
            InterviewQuestionRequest(
                InterviewType.AndroidDeveloper, InterviewDifficulty.Senior,
                listOf(InterviewTurn(bankQuestion, "It keeps state in a StateFlow and survives rotation.", 60)), 2, 5, DemoContent.profile, null,
            ),
        )
        assertTrue(followUp, followUp.contains("StateFlow"))

        val weak = repository.evaluateAnswer(AnswerEvaluationRequest(InterviewType.AndroidDeveloper, InterviewDifficulty.Senior, bankQuestion, "It holds data."))
        val strong = repository.evaluateAnswer(
            AnswerEvaluationRequest(
                InterviewType.AndroidDeveloper, InterviewDifficulty.Senior, bankQuestion,
                "A ViewModel holds UI state and survives configuration changes, and viewModelScope cancels work when the screen is gone. " +
                    "It must never reference an Activity or Context because that would leak them. For example, in my current role I moved " +
                    "screen state into ViewModels with StateFlow, which removed rotation bugs. The trade-off is that process death still " +
                    "loses that state, so small inputs go into SavedStateHandle instead.",
            ),
        )
        assertTrue("${weak.score} < ${strong.score}", weak.score + 25 < strong.score)
        assertTrue(weak.weaknesses.isNotEmpty() && strong.strengths.isNotEmpty())
        assertTrue(strong.improvedAnswer.startsWith("A ViewModel holds"))
    }

    @Test
    fun `the demo cover letter uses the CV's facts and the requested tone`() = scope.runTest {
        val input = CoverLetterInput("Northwind Labs", "Senior Android Engineer", DemoContent.sampleJobPosting.description, CoverLetterTone.Concise)
        val letter = repository.writeCoverLetter(CoverLetterRequest(AiTestData.resume, DemoContent.profile, input)).text

        assertTrue(letter.startsWith("Dear Northwind Labs hiring team,"))
        assertTrue(letter.contains("Senior Android Developer at Fintory"))
        assertTrue(letter.trimEnd().endsWith("Deniz Kaya"))
        assertEquals(3, letter.split("\n\n").size - 2)
        assertFalse(letter.contains("["))
    }

    @Test
    fun `in Turkish the demo writes every analysis in Turkish`() = scope.runTest {
        val turkish = repositoryIn(Locale.forLanguageTag("tr"))

        val review = turkish.reviewCv(AiTestData.cvReviewRequest)
        assertTrue(review.summary, review.summary.contains("pozisyonu için") && review.summary.contains("En güçlü alanı"))

        val match = turkish.matchJob(AiTestData.jobMatchRequest)
        assertTrue(match.explanation, match.explanation.startsWith("CV'n bu ilanda geçen"))
        assertTrue(match.relevantExperience.first(), match.relevantExperience.first().contains("uygulamalı deneyim"))

        val question = turkish.nextInterviewQuestion(
            InterviewQuestionRequest(InterviewType.Behavioral, InterviewDifficulty.MidLevel, emptyList(), 1, 5, DemoContent.profile, null),
        )
        val evaluation = turkish.evaluateAnswer(
            AnswerEvaluationRequest(
                InterviewType.Behavioral, InterviewDifficulty.MidLevel, question,
                "Önceki ekibimde ödeme ekranının yeniden tasarımını yönettim. Kullanıcıların nerede ayrıldığını analiz ettim, akışı " +
                    "kısalttım ve iki ekip arkadaşımla geliştirdim. Sonuç olarak tamamlama oranı %12 arttı ve tasarım ekibini erken " +
                    "dahil etmeyi öğrendim.",
            ),
        )
        assertTrue(evaluation.strengths.joinToString(), evaluation.strengths.any { "deneyimine" in it || "sonuç" in it })
        assertTrue("score ${evaluation.score}", evaluation.score >= 50)

        val letter = turkish.writeCoverLetter(
            CoverLetterRequest(AiTestData.resume, DemoContent.profile, CoverLetterInput("Northwind Labs", "Senior Android Engineer", "", CoverLetterTone.Professional)),
        ).text
        assertTrue(letter.startsWith("Sayın Northwind Labs işe alım ekibi,"))
        assertTrue(letter.contains("Saygılarımla,"))
    }

    @Test
    fun `a job-tailored demo interview asks about the job's topics`() = scope.runTest {
        val job = InterviewJobContext("Senior Android Engineer", "Northwind Labs", listOf("Compose state management, recomposition."), listOf("GraphQL"), listOf("Kotlin"))
        fun request(turns: List<InterviewTurn>) =
            InterviewQuestionRequest(InterviewType.AndroidDeveloper, InterviewDifficulty.Senior, turns, turns.size + 1, 5, DemoContent.profile, null, job)

        val first = repository.nextInterviewQuestion(request(emptyList()))
        assertTrue(first, first.contains("Senior Android Engineer at Northwind Labs"))
        val second = repository.nextInterviewQuestion(request(listOf(InterviewTurn(first, "I am a good fit.", 70))))
        assertTrue(second, second.contains("compose state management"))
    }
}
