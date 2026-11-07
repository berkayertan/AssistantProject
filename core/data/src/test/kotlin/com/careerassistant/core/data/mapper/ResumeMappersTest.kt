package com.careerassistant.core.data.mapper

import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.database.model.ResumeWithDetails
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.Skill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ResumeMappersTest {

    private val now = Instant.parse("2026-11-06T10:00:00Z")

    private val analysis = CvAnalysis(
        id = 3,
        resumeId = 7,
        overallScore = 81,
        categoryScores = listOf(CvCategoryScore(CvScoreCategory.Keywords, 64), CvCategoryScore(CvScoreCategory.Formatting, 90)),
        targetRole = "Android Developer",
        matchedKeywords = listOf("Kotlin"),
        missingKeywords = listOf("Unit testing"),
        findings = listOf(
            CvFinding(CvScoreCategory.ExperiencePresentation, FindingSeverity.Medium, FindingCode.NoMetrics, subject = "Dev"),
            CvFinding(CvScoreCategory.Formatting, FindingSeverity.Low, FindingCode.TooShort, value = 180),
        ),
        source = AnalysisSource.OnDevice,
        createdAt = now,
    )

    @Test
    fun `analysis round-trips through its row`() {
        assertEquals(analysis, analysis.toEntity().toDomain())
    }

    @Test
    fun `an AI review keeps its source, summary, strengths and free-text findings`() {
        val ai = analysis.copy(
            source = AnalysisSource.DemoAi,
            summary = "Solid CV.",
            strengths = listOf("Clear metrics"),
            findings = analysis.findings + CvFinding(CvScoreCategory.Keywords, FindingSeverity.High, FindingCode.Custom, subject = "Name Compose."),
        )
        assertEquals(ai, ai.toEntity().toDomain())
    }

    @Test
    fun `findings from a newer app version are skipped, not fatal`() {
        val row = analysis.toEntity().copy(
            findingsJson = """[
                {"category":"Formatting","severity":"Low","code":"TooShort","value":180},
                {"category":"Formatting","severity":"Low","code":"SomeFutureCheck"},
                {"category":"Vibes","severity":"High","code":"NoMetrics"},
                {"category":"Keywords","severity":"Unknown","code":"LowKeywordCoverage","value":40,"extra":true}
            ]""",
            source = "QuantumOracle",
        )

        val mapped = row.toDomain()

        assertEquals(listOf(FindingCode.TooShort, FindingCode.LowKeywordCoverage), mapped.findings.map { it.code })
        assertEquals(FindingSeverity.Low, mapped.findings[1].severity)
        assertEquals(AnalysisSource.OnDevice, mapped.source)
    }

    @Test
    fun `resume entries keep their CV order and belong to the resume`() {
        val row = ResumeEntity(
            id = 7, title = "CV", sourceFileName = "cv.pdf", rawText = "raw", fullName = "Ada", email = "", phone = "",
            summary = "", projects = listOf("P"), certifications = emptyList(), languages = listOf("English"),
            isPrimary = true, createdAt = now, updatedAt = now,
        )
        fun exp(id: Long, title: String) = WorkExperienceEntity(id, null, 7, title, "", "", null, null, false, "")
        val resume = ResumeWithDetails(
            resume = row,
            experiences = listOf(exp(12, "Second"), exp(11, "First")),
            education = emptyList(),
            skills = listOf(SkillEntity(20, null, 7, "Kotlin", null)),
        ).toDomain()

        assertEquals(listOf("First", "Second"), resume.content.experiences.map { it.title })
        assertEquals(listOf("P"), resume.content.projects)
        assertEquals(true, resume.isUnreviewed)

        val skillRow = Skill(name = "Room").toResumeEntity(resumeId = 7)
        assertEquals(7L, skillRow.resumeId)
        assertNull(skillRow.profileId)

        val updated = row.withContent("New", ResumeContent(fullName = "Ada L.", languages = emptyList()), updatedAt = now.plusSeconds(5))
        assertEquals("raw", updated.rawText)
        assertEquals(now, updated.createdAt)
        assertEquals("Ada L.", updated.fullName)
    }
}
