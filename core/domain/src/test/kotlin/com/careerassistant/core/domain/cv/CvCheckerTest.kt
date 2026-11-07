package com.careerassistant.core.domain.cv

import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.testing.TEST_NOW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CvCheckerTest {

    private val strongDescription =
        "Led the Compose migration of a payments app with 2M users.\nCut cold start time by 38% with Baseline Profiles."
    private val androidSkills = listOf(
        "Kotlin", "Jetpack Compose", "Coroutines", "Room", "Hilt", "Retrofit", "MVVM", "JUnit", "Git", "Gradle",
        "GitHub Actions", "Clean Architecture", "REST", "Espresso",
    )

    private fun resume(content: ResumeContent, words: Int = 500) = Resume(
        id = 1,
        title = "CV",
        sourceFileName = null,
        rawText = (listOf(content.summary) + List(words) { "word" }).joinToString(" "),
        content = content,
        isPrimary = true,
        createdAt = TEST_NOW,
        updatedAt = TEST_NOW,
    )

    private val strong = ResumeContent(
        fullName = "Deniz Kaya",
        email = "deniz@example.com",
        phone = "+90 555 010 2030",
        summary = "Android developer with 7 years of experience in fintech.",
        experiences = listOf(
            WorkExperience(title = "Senior Android Developer", company = "Fintory", startDate = LocalDate.of(2022, 3, 1), isCurrent = true, description = strongDescription),
        ),
        education = listOf(Education(institution = "METU")),
        skills = androidSkills.map { Skill(name = it) },
    )

    @Test
    fun `a complete, quantified CV scores high with no serious findings`() {
        val analysis = CvChecker.analyze(resume(strong), "Senior Android Engineer", TEST_NOW)

        assertTrue("overall ${analysis.overallScore}", analysis.overallScore >= 90)
        assertEquals(AnalysisSource.OnDevice, analysis.source)
        assertTrue(analysis.findings.none { it.severity == FindingSeverity.High })
        assertTrue("Kotlin" in analysis.matchedKeywords)
        assertEquals(5, analysis.categoryScores.size)
    }

    @Test
    fun `missing contact and sections are ATS findings`() {
        val analysis = CvChecker.analyze(resume(ResumeContent()), "Android Developer", TEST_NOW)
        val ats = analysis.findingsIn(CvScoreCategory.AtsCompatibility).map { it.code }

        assertEquals(
            listOf(
                FindingCode.MissingName, FindingCode.MissingEmail, FindingCode.MissingPhone,
                FindingCode.MissingExperience, FindingCode.MissingEducation, FindingCode.MissingSkills,
            ),
            ats,
        )
        assertEquals(0, analysis.scoreOf(CvScoreCategory.AtsCompatibility))
        assertTrue(analysis.overallScore < 30)
    }

    @Test
    fun `weak experience descriptions are flagged per entry`() {
        val content = strong.copy(
            experiences = listOf(
                WorkExperience(title = "Android Developer", startDate = LocalDate.of(2019, 1, 1), description = "Responsible for the booking flow and its many screens and features over several releases"),
                WorkExperience(title = "Junior Developer", description = "Bug fixes."),
            ),
        )
        val findings = CvChecker.analyze(resume(content), "Android Developer", TEST_NOW)
            .findingsIn(CvScoreCategory.ExperiencePresentation)

        assertTrue(findings.any { it.code == FindingCode.NoMetrics && it.subject == "Android Developer" })
        assertTrue(findings.any { it.code == FindingCode.WeakOpening && it.subject == "Android Developer" })
        assertTrue(findings.any { it.code == FindingCode.ShortDescription && it.subject == "Junior Developer" })
    }

    @Test
    fun `length checks report the word count`() {
        val short = CvChecker.analyze(resume(strong, words = 50), "Android Developer", TEST_NOW)
        val finding = short.findings.single { it.code == FindingCode.TooShort }
        assertTrue(finding.value!! < CvChecker.MIN_WORDS)

        val long = CvChecker.analyze(resume(strong, words = 2000), "Android Developer", TEST_NOW)
        assertTrue(long.findings.any { it.code == FindingCode.TooLong })
    }

    @Test
    fun `keywords and skill relevance depend on the target role`() {
        val asAndroid = CvChecker.analyze(resume(strong), "Android Developer", TEST_NOW)
        val asFrontend = CvChecker.analyze(resume(strong), "Frontend Engineer", TEST_NOW)

        assertTrue(asAndroid.scoreOf(CvScoreCategory.Keywords)!! > asFrontend.scoreOf(CvScoreCategory.Keywords)!!)
        assertTrue("TypeScript" in asFrontend.missingKeywords)
        assertTrue(asFrontend.findings.any { it.code == FindingCode.SkillsNotForRole })
        assertFalse(asAndroid.findings.any { it.code == FindingCode.SkillsNotForRole })
    }

    @Test
    fun `keyword aliases count as matches`() {
        assertTrue(Keyword("CI/CD", listOf("GitHub Actions")).isFoundIn("Set up GitHub Actions pipelines"))
        assertTrue(Keyword("CI/CD").isFoundIn("Owned CI/CD."))
        // Whole words only: "Roomba" is not Room.
        assertFalse(Keyword("Room").isFoundIn("Roomba firmware"))
    }

    @Test
    fun `top recommendations put the most severe findings first`() {
        val analysis = CvChecker.analyze(resume(ResumeContent(fullName = "A B")), "Android Developer", TEST_NOW)
        assertTrue(analysis.topRecommendations.all { it.severity == FindingSeverity.High })
        assertEquals(3, analysis.topRecommendations.size)
    }
}
