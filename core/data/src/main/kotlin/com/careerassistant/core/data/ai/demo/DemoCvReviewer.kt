package com.careerassistant.core.data.ai.demo

import com.careerassistant.core.data.ai.CvReviewPayload
import com.careerassistant.core.data.ai.CvReviewResponse
import com.careerassistant.core.data.ai.PRESENT
import com.careerassistant.core.data.ai.SuggestionResponse
import com.careerassistant.core.data.ai.wireName
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingSeverity
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate

/**
 * Simulates an AI CV review for demo mode. It starts from the rule-based scores and
 * adds the kind of judgement an AI review gives (a verdict, strengths, tailored
 * suggestions), derived only from what the CV actually contains. Deterministic: the
 * same CV always gets the same review.
 */
internal object DemoCvReviewer {

    fun review(input: CvReviewPayload, today: LocalDate): CvReviewResponse {
        val resume = input.resume
        val check = input.ruleBasedCheck
        val descriptions = resume.experience.joinToString("\n") { it.description }
        val metric = DemoText.firstMetric(descriptions)
        val years = DemoText.yearsOfExperience(resume.experience, today)

        val scores = CvScoreCategory.entries.associateWith { category ->
            val base = check.categoryScores[category.wireName] ?: check.overallScore
            (base + adjustment(category, input, metric)).coerceIn(MIN_SCORE, MAX_SCORE)
        }
        val overall = (check.overallScore + scores.values.sum() / scores.size) / 2

        return CvReviewResponse(
            overallScore = JsonPrimitive(overall),
            categoryScores = scores.mapKeys { it.key.wireName }.mapValues { JsonPrimitive(it.value) },
            summary = summary(input, overall, years, scores),
            strengths = strengths(input, metric),
            suggestions = suggestions(input, metric, years),
            matchedKeywords = check.matchedKeywords,
            missingKeywords = check.missingKeywords,
        )
    }

    /** Small, explainable nudges where a reviewer would see more (or less) than the rules. */
    private fun adjustment(category: CvScoreCategory, input: CvReviewPayload, metric: String?): Int {
        val resume = input.resume
        return when (category) {
            CvScoreCategory.ExperiencePresentation -> when {
                metric != null && resume.experience.size >= 2 -> 4
                metric == null -> -4
                else -> 0
            }
            CvScoreCategory.Formatting -> if (resume.summary.split(' ').size in GOOD_SUMMARY_WORDS) 3 else -2
            CvScoreCategory.AtsCompatibility -> if (hasLinks(resume.fullText)) 2 else -3
            CvScoreCategory.SkillsRelevance -> if (resume.skills.size > MANY_SKILLS) -2 else 1
            CvScoreCategory.Keywords -> 0
        }
    }

    private fun summary(input: CvReviewPayload, overall: Int, years: Int?, scores: Map<CvScoreCategory, Int>): String {
        val tr = input.language == "tr"
        val best = scores.maxBy { it.value }.key.phrase(tr)
        val worst = scores.minBy { it.value }.key.phrase(tr)
        val role = input.targetRole
        val experienceYears = years?.takeIf { it > 0 }
        if (tr) {
            val quality = when {
                overall >= EXCELLENT -> "güçlü"
                overall >= GOOD -> "sağlam"
                overall >= FAIR -> "gelecek vaat eden"
                else -> "henüz gelişme aşamasında"
            }
            val experience = experienceYears?.let { "yaklaşık $it yıllık deneyimi yansıtan, " }.orEmpty()
            return "$role pozisyonu için ${experience}$quality bir CV. En güçlü alanı $best; en büyük gelişim fırsatı $worst."
        }
        val quality = when {
            overall >= EXCELLENT -> "A strong"
            overall >= GOOD -> "A solid"
            overall >= FAIR -> "A promising"
            else -> "An early-stage"
        }
        val experience = experienceYears?.let { " with about $it years of experience" }.orEmpty()
        return "$quality CV for a $role role$experience. Its strongest area is $best; the biggest opportunity is $worst."
    }

    private fun strengths(input: CvReviewPayload, metric: String?): List<String> = buildList {
        val tr = input.language == "tr"
        val resume = input.resume
        if (metric != null) add(if (tr) "Ölçülebilir etkiyi gösteriyor, örneğin: \"$metric\"." else "Shows measurable impact, for example: \"$metric\".")
        val matched = input.ruleBasedCheck.matchedKeywords
        if (matched.size >= STRONG_KEYWORD_COUNT) {
            val list = DemoText.joinNatural(matched.take(3), input.language)
            add(
                if (tr) "${input.targetRole} pozisyonunun temel anahtar kelimelerini içeriyor: $list."
                else "Covers core ${input.targetRole} keywords such as $list.",
            )
        }
        resume.experience.firstOrNull { it.end == PRESENT && it.title.isNotBlank() }?.let {
            add(
                if (tr) "${it.company.ifBlank { "Mevcut şirketin" }} bünyesindeki ${it.title} rolün güncel ve ilgili deneyim gösteriyor."
                else "Current role as ${it.title}${it.company.prefixed(" at ")} shows recent, relevant experience.",
            )
        }
        if (resume.summary.isNotBlank()) {
            add(if (tr) "CV'nin geri kalanını çerçeveleyen profesyonel bir özetle başlıyor." else "Opens with a professional summary that frames the rest of the CV.")
        }
        resume.education.firstOrNull { it.degree.isNotBlank() || it.fieldOfStudy.isNotBlank() }?.let {
            val degree = listOf(it.degree, it.fieldOfStudy).filter(String::isNotBlank).joinToString(" ")
            add(if (tr) "İlgili eğitim bilgisi var: $degree." else "Lists relevant education: $degree.")
        }
    }.take(MAX_STRENGTHS)

    private fun suggestions(input: CvReviewPayload, metric: String?, years: Int?): List<SuggestionResponse> = buildList {
        val tr = input.language == "tr"
        val resume = input.resume
        val role = input.targetRole
        if (resume.summary.isNotBlank() && resume.summary.none(Char::isDigit)) {
            val text = if (tr) {
                val opening = if (years != null && years > 0) "\"$years yıllık deneyime sahip $role…\"" else "\"… alanında deneyimli $role\""
                "Özetine deneyim seviyen ve hedef rolünle başla, örneğin $opening. Böylece ilk satır, işe alım uzmanlarının aradığı bilgiyi verir."
            } else {
                val opening = if (years != null && years > 0) "\"$role with $years years of experience in …\"" else "\"$role with experience in …\""
                "Open your summary with your experience level and target role, e.g. $opening, so the first line answers what recruiters scan for."
            }
            add(suggestion(CvScoreCategory.Formatting, FindingSeverity.Medium, text))
        }
        val missing = input.ruleBasedCheck.missingKeywords.take(2)
        if (missing.isNotEmpty()) {
            val list = DemoText.joinNatural(missing, input.language, or = true)
            val text = if (tr) {
                "$list ile çalıştıysan bunu bir rol açıklamasında açıkça yaz; $role ilanları bunu sıkça ister."
            } else {
                "If you have worked with $list, name it explicitly in a role description; $role postings often ask for it."
            }
            add(suggestion(CvScoreCategory.Keywords, FindingSeverity.Medium, text))
        }
        val current = resume.experience.firstOrNull()
        if (metric != null && current != null && DemoText.firstMetric(current.description.lines().firstOrNull().orEmpty()) == null) {
            val text = if (tr) {
                "Son rolünü en güçlü sonucunla aç; \"$metric\" ilk madde olarak çok daha ikna edici olur."
            } else {
                "Lead your most recent role with your strongest result; \"$metric\" is more convincing as the first bullet than further down."
            }
            add(suggestion(CvScoreCategory.ExperiencePresentation, FindingSeverity.Low, text))
        }
        if (!hasLinks(resume.fullText)) {
            val text = if (tr) {
                "İletişim bilgilerinin yanına LinkedIn profilini ve bir GitHub ya da portfolyo bağlantısı ekle."
            } else {
                "Add your LinkedIn profile and a GitHub or portfolio link next to your contact details."
            }
            add(suggestion(CvScoreCategory.AtsCompatibility, FindingSeverity.Low, text))
        }
        if (resume.skills.size > MANY_SKILLS) {
            val count = resume.skills.size
            val text = if (tr) {
                "$count beceriyi birkaç kategoride grupla (örneğin diller, framework'ler, araçlar); böylece saniyeler içinde taranabilir."
            } else {
                "Group your $count skills into a few categories (for example languages, frameworks, tools) so they can be scanned in seconds."
            }
            add(suggestion(CvScoreCategory.SkillsRelevance, FindingSeverity.Low, text))
        }
        if (resume.projects.isEmpty()) {
            val text = if (tr) {
                "İş tanımlarının ötesindeki çalışmalarını göstermek için bağlantısı ve tek satırlık sonucu olan bir iki proje ekle."
            } else {
                "Add one or two projects with a link and a one-line result to show work beyond your job descriptions."
            }
            add(suggestion(CvScoreCategory.ExperiencePresentation, FindingSeverity.Low, text))
        }
    }.take(MAX_SUGGESTIONS)

    private fun suggestion(category: CvScoreCategory, severity: FindingSeverity, text: String) =
        SuggestionResponse(category = category.wireName, severity = severity.name.lowercase(), text = text)

    private fun hasLinks(text: String) = LINK.containsMatchIn(text)

    private fun String.prefixed(prefix: String) = if (isBlank()) "" else prefix + this

    private fun CvScoreCategory.phrase(tr: Boolean): String = when (this) {
        CvScoreCategory.AtsCompatibility -> if (tr) "ATS uyumluluğu" else "ATS compatibility"
        CvScoreCategory.Formatting -> if (tr) "biçimlendirme" else "formatting"
        CvScoreCategory.Keywords -> if (tr) "anahtar kelime kapsamı" else "keyword coverage"
        CvScoreCategory.ExperiencePresentation -> if (tr) "deneyimin sunuluşu" else "how the experience is presented"
        CvScoreCategory.SkillsRelevance -> if (tr) "becerilerin uygunluğu" else "skills relevance"
    }

    private val LINK = Regex("linkedin|github|gitlab|https?://|www\\.", RegexOption.IGNORE_CASE)
    private val GOOD_SUMMARY_WORDS = 25..90
    private const val MANY_SKILLS = 12
    private const val STRONG_KEYWORD_COUNT = 5
    private const val MAX_STRENGTHS = 4
    private const val MAX_SUGGESTIONS = 4
    private const val MIN_SCORE = 5
    private const val MAX_SCORE = 98
    private const val EXCELLENT = 85
    private const val GOOD = 70
    private const val FAIR = 50
}
