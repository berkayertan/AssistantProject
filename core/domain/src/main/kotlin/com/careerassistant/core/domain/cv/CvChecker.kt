package com.careerassistant.core.domain.cv

import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.domain.model.Resume
import java.time.Instant
import kotlin.math.roundToInt

/**
 * Rule-based CV review that runs entirely on the device. Every point deducted is tied
 * to a concrete [CvFinding], so the score is explainable. It checks what rules can check
 * (completeness, length, metrics, keywords); judging tone or relevance in depth is left
 * to the AI review.
 */
object CvChecker {

    fun analyze(resume: Resume, targetRole: String, now: Instant): CvAnalysis {
        val content = resume.content
        val text = buildString {
            append(resume.rawText).append('\n')
            append(content.summary).append('\n')
            content.experiences.forEach { append(it.title).append(' ').append(it.description).append('\n') }
            content.skills.forEach { append(it.name).append('\n') }
        }
        val keywords = RoleKeywords.forRole(targetRole)
        val matched = keywords.filter { it.isFoundIn(text) }
        val missing = keywords - matched.toSet()

        val categories = listOf(
            ats(resume),
            formatting(resume),
            keywords(matched.size, keywords.size),
            experience(resume),
            skills(resume, keywords),
        )
        val overall = categories.sumOf { it.score * WEIGHTS.getValue(it.category) }.roundToInt()

        return CvAnalysis(
            resumeId = resume.id,
            overallScore = overall.coerceIn(0, 100),
            categoryScores = categories.map { CvCategoryScore(it.category, it.score) },
            targetRole = targetRole,
            matchedKeywords = matched.map { it.name },
            missingKeywords = missing.map { it.name }.take(MAX_MISSING_KEYWORDS),
            findings = categories.flatMap { it.findings },
            source = AnalysisSource.OnDevice,
            createdAt = now,
        )
    }

    /** Score for one category: 100 minus the penalties of its findings. */
    private class Category(val category: CvScoreCategory, base: Int = 100) {
        val findings = mutableListOf<CvFinding>()
        var score = base
            private set

        fun penalize(points: Int, severity: FindingSeverity, code: FindingCode, subject: String? = null, value: Int? = null) {
            score = (score - points).coerceAtLeast(0)
            findings += CvFinding(category, severity, code, subject, value)
        }
    }

    private fun ats(resume: Resume) = Category(CvScoreCategory.AtsCompatibility).apply {
        val c = resume.content
        if (c.fullName.isBlank()) penalize(15, FindingSeverity.Medium, FindingCode.MissingName)
        if (c.email.isBlank()) penalize(25, FindingSeverity.High, FindingCode.MissingEmail)
        if (c.phone.isBlank()) penalize(10, FindingSeverity.Low, FindingCode.MissingPhone)
        if (c.experiences.isEmpty()) penalize(30, FindingSeverity.High, FindingCode.MissingExperience)
        if (c.education.isEmpty()) penalize(15, FindingSeverity.Medium, FindingCode.MissingEducation)
        if (c.skills.isEmpty()) penalize(25, FindingSeverity.High, FindingCode.MissingSkills)
    }

    private fun formatting(resume: Resume) = Category(CvScoreCategory.Formatting).apply {
        val words = resume.rawText.wordCount()
        when {
            words < MIN_WORDS -> penalize(25, FindingSeverity.Medium, FindingCode.TooShort, value = words)
            words > MAX_WORDS -> penalize(20, FindingSeverity.Medium, FindingCode.TooLong, value = words)
        }
        val summaryWords = resume.content.summary.wordCount()
        when {
            summaryWords == 0 -> penalize(20, FindingSeverity.Medium, FindingCode.MissingSummary)
            summaryWords > MAX_SUMMARY_WORDS -> penalize(10, FindingSeverity.Low, FindingCode.LongSummary, value = summaryWords)
        }
        resume.content.experiences.filter { it.startDate == null }.take(MAX_REPORTED_ENTRIES).forEach {
            penalize(8, FindingSeverity.Low, FindingCode.MissingDates, subject = it.title)
        }
        resume.content.experiences
            .filter { it.description.wordCount() > DENSE_WORDS && '\n' !in it.description.trim() }
            .take(MAX_REPORTED_ENTRIES)
            .forEach { penalize(8, FindingSeverity.Low, FindingCode.DenseDescription, subject = it.title) }
    }

    private fun keywords(found: Int, total: Int): Category {
        val coverage = if (total == 0) 1.0 else found.toDouble() / total
        // Nobody lists every keyword: covering ~70% of the list already earns full marks.
        val score = (coverage / FULL_KEYWORD_COVERAGE * 100).roundToInt().coerceIn(0, 100)
        return Category(CvScoreCategory.Keywords, base = score).apply {
            if (score < GOOD_SCORE) {
                val severity = if (score < POOR_SCORE) FindingSeverity.High else FindingSeverity.Medium
                findings += CvFinding(category, severity, FindingCode.LowKeywordCoverage, value = (coverage * 100).roundToInt())
            }
        }
    }

    private fun experience(resume: Resume): Category {
        val entries = resume.content.experiences
        if (entries.isEmpty()) return Category(CvScoreCategory.ExperiencePresentation, base = NO_EXPERIENCE_SCORE)
        return Category(CvScoreCategory.ExperiencePresentation).apply {
            entries.take(MAX_REPORTED_ENTRIES).forEach { entry ->
                val description = entry.description
                if (description.wordCount() < MIN_DESCRIPTION_WORDS) {
                    penalize(15, FindingSeverity.Medium, FindingCode.ShortDescription, subject = entry.title)
                } else if (!METRIC.containsMatchIn(description)) {
                    penalize(12, FindingSeverity.Medium, FindingCode.NoMetrics, subject = entry.title)
                }
                val weak = description.lines().map { it.trim().lowercase() }
                    .firstNotNullOfOrNull { line -> WEAK_OPENINGS.firstOrNull { line.startsWith(it) } }
                if (weak != null) penalize(8, FindingSeverity.Low, FindingCode.WeakOpening, subject = entry.title)
            }
        }
    }

    private fun skills(resume: Resume, keywords: List<Keyword>) = Category(CvScoreCategory.SkillsRelevance).apply {
        val skills = resume.content.skills
        if (skills.isEmpty()) {
            penalize(100, FindingSeverity.High, FindingCode.FewSkills, value = 0)
            return@apply
        }
        if (skills.size < MIN_SKILLS) penalize(25, FindingSeverity.Medium, FindingCode.FewSkills, value = skills.size)
        val relevant = skills.count { skill -> keywords.any { it.isFoundIn(skill.name) } }
        // The first half of a role's list is what defines the role (e.g. Kotlin and Compose
        // for Android); generic tools like Git alone don't make a CV fit it.
        val core = keywords.take(keywords.size / 2)
        val relevantCore = skills.count { skill -> core.any { it.isFoundIn(skill.name) } }
        when {
            relevantCore == 0 -> penalize(45, FindingSeverity.High, FindingCode.SkillsNotForRole, value = relevant)
            relevant < MIN_RELEVANT_SKILLS -> penalize(20, FindingSeverity.Medium, FindingCode.SkillsNotForRole, value = relevant)
        }
    }

    private fun String.wordCount() = split(WHITESPACE).count { it.any(Char::isLetterOrDigit) }

    private val WEIGHTS = mapOf(
        CvScoreCategory.AtsCompatibility to 0.25,
        CvScoreCategory.Formatting to 0.15,
        CvScoreCategory.Keywords to 0.25,
        CvScoreCategory.ExperiencePresentation to 0.20,
        CvScoreCategory.SkillsRelevance to 0.15,
    )

    private val WHITESPACE = Regex("\\s+")

    /** Numbers, percentages, money or multipliers suggest a quantified result. */
    private val METRIC = Regex("\\d|%|\\$|€|£|\\bx\\d|percent", RegexOption.IGNORE_CASE)

    private val WEAK_OPENINGS = listOf(
        "responsible for", "worked on", "helped", "duties included", "tasked with", "in charge of", "involved in",
    )

    const val MIN_WORDS = 250
    const val MAX_WORDS = 1100
    const val MAX_SUMMARY_WORDS = 90
    const val MIN_DESCRIPTION_WORDS = 12
    const val MIN_SKILLS = 5
    private const val MIN_RELEVANT_SKILLS = 3
    private const val DENSE_WORDS = 80
    private const val MAX_REPORTED_ENTRIES = 3
    private const val MAX_MISSING_KEYWORDS = 8
    private const val FULL_KEYWORD_COVERAGE = 0.7
    private const val GOOD_SCORE = 70
    private const val POOR_SCORE = 40
    private const val NO_EXPERIENCE_SCORE = 20
}
