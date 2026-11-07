package com.careerassistant.core.data.ai.demo

import com.careerassistant.core.data.ai.ExperiencePayload
import com.careerassistant.core.data.ai.PRESENT
import com.careerassistant.core.data.ai.ResumePayload
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Text helpers shared by the demo reviewers. */
internal object DemoText {

    /** Everything the CV says, for keyword searches. */
    fun cvText(resume: ResumePayload): String = buildString {
        append(resume.fullText).append('\n')
        append(resume.summary).append('\n')
        resume.experience.forEach { append(it.title).append('\n').append(it.description).append('\n') }
        resume.skills.forEach { append(it).append('\n') }
        resume.projects.forEach { append(it).append('\n') }
        resume.certifications.forEach { append(it).append('\n') }
    }

    /** Total years in dated roles, overlaps not removed; null when no role has a start date. */
    fun yearsOfExperience(experience: List<ExperiencePayload>, today: LocalDate): Int? {
        val months = experience.mapNotNull { entry ->
            val start = entry.start?.toYearMonth() ?: return@mapNotNull null
            val end = when (entry.end) {
                null, PRESENT -> YearMonth.from(today)
                else -> entry.end.toYearMonth() ?: YearMonth.from(today)
            }
            ChronoUnit.MONTHS.between(start, end).coerceAtLeast(0)
        }
        if (months.isEmpty()) return null
        return ((months.sum() + MONTHS_PER_YEAR / 2) / MONTHS_PER_YEAR).toInt()
    }

    private fun String.toYearMonth(): YearMonth? = runCatching { YearMonth.parse(this) }.getOrNull()

    /** The first sentence or line containing a number, as evidence of a quantified result. */
    fun firstMetric(text: String): String? = text.split(SENTENCE_BREAK)
        .map { it.trim().trimStart('-', '•', '*', ' ') }
        .firstOrNull { it.length in MIN_METRIC_LENGTH..MAX_METRIC_LENGTH && METRIC.containsMatchIn(it) }
        ?.trimEnd('.', ';')

    /** "A", "A and B", "A, B and C" ("ve" in Turkish; [or] for "or" / "veya"). */
    fun joinNatural(items: List<String>, language: String = "en", or: Boolean = false): String {
        val word = when {
            language == "tr" && or -> " veya "
            language == "tr" -> " ve "
            or -> " or "
            else -> " and "
        }
        return when (items.size) {
            0 -> ""
            1 -> items[0]
            else -> items.dropLast(1).joinToString(", ") + word + items.last()
        }
    }

    private val SENTENCE_BREAK = Regex("(?<=[.;!?])\\s+|\\n")
    private val METRIC = Regex("\\d+\\s*(%|percent|x\\b|k\\b|m\\b|million|users|ms\\b|seconds|hours|days|weeks)|[$€£]\\s*\\d", RegexOption.IGNORE_CASE)
    private const val MIN_METRIC_LENGTH = 12
    private const val MAX_METRIC_LENGTH = 140
    private const val MONTHS_PER_YEAR = 12L
}
