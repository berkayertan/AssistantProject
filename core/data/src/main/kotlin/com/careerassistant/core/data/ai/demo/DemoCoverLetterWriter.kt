package com.careerassistant.core.data.ai.demo

import com.careerassistant.core.data.ai.CoverLetterPayload
import com.careerassistant.core.data.ai.CoverLetterResponse
import com.careerassistant.core.data.ai.PRESENT
import java.time.LocalDate

/** Writes a cover letter for demo mode from the CV's own facts, in the requested tone. */
internal object DemoCoverLetterWriter {

    fun write(input: CoverLetterPayload, today: LocalDate): CoverLetterResponse {
        if (input.language == "tr") return writeTurkish(input, today)
        val resume = input.resume
        val name = resume.fullName.ifBlank { "" }
        val company = input.company
        val position = input.position
        val years = DemoText.yearsOfExperience(resume.experience, today)?.takeIf { it > 0 }
        val latest = resume.experience.firstOrNull { it.title.isNotBlank() }
        val metric = DemoText.firstMetric(resume.experience.joinToString("\n") { it.description })
        val relevant = resume.skills.filter { skill ->
            input.jobDescription.isNotBlank() && Regex("(?<![\\p{L}\\p{N}])${Regex.escape(skill)}(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
                .containsMatchIn(input.jobDescription)
        }
        val skills = relevant.ifEmpty { resume.skills }.take(3)
        val skillText = DemoText.joinNatural(skills)
        val experience = years?.let { "$it years of experience" } ?: "hands-on experience"
        val roleIntro = latest?.let { role ->
            val current = role.end == null || role.end == PRESENT
            val at = if (role.company.isNotBlank()) " at ${role.company}" else ""
            val highlight = role.description.lineSequence().map { it.trim().trimStart('-', '•', '*', ' ') }.firstOrNull { it.length > 20 }
            val action = highlight?.let { asClause(it.trimEnd('.')) }
            val prefix = if (current) "In my current role as ${role.title}$at" else "As ${role.title}$at"
            if (action != null) "$prefix, $action." else "$prefix, I work across the full lifecycle of the product."
        }

        val paragraphs = when (input.tone) {
            "confident" -> listOf(
                "I'm applying for the $position role at $company because it matches what I do best${if (skillText.isNotBlank()) ": $skillText" else ""}.",
                listOfNotNull(roleIntro, metric?.let { "Most recently, ${asClause(it)}." }).joinToString(" "),
                "I bring $experience and a track record of shipping, and I'm ready to have the same impact at $company. " +
                    "I'd welcome a conversation about what I can deliver for your team.",
            )
            "concise" -> listOf(
                "I'd like to apply for the $position role at $company.",
                listOfNotNull(
                    roleIntro,
                    if (skillText.isNotBlank()) "My experience with $skillText fits this role well." else null,
                ).joinToString(" "),
                "Thank you for your time. I'd be glad to talk further.",
            )
            "enthusiastic" -> listOf(
                "I was excited to see the $position opening at $company. It's exactly the kind of role I've been working towards!",
                listOfNotNull(roleIntro, metric?.let { "One result I'm especially proud of: ${it.replaceFirstChar(Char::lowercaseChar)}." }).joinToString(" "),
                if (skillText.isNotBlank()) {
                    "I love working with $skillText, and the chance to do that at $company is genuinely energising."
                } else {
                    "The chance to grow with the team at $company is genuinely energising."
                },
                "Thank you for considering my application. I'd be thrilled to talk about how I can help $company.",
            )
            else -> listOf(
                "I am writing to apply for the $position position at $company. With $experience, I would welcome the opportunity to contribute to your team.",
                listOfNotNull(roleIntro, metric?.let { "One result I am proud of: ${it.replaceFirstChar(Char::lowercaseChar)}." }).joinToString(" "),
                if (skillText.isNotBlank()) {
                    "My background in $skillText aligns closely with the requirements of this role, and I take care to build software that is reliable, maintainable and well tested."
                } else {
                    "I take care to build software that is reliable, maintainable and well tested."
                },
                "Thank you for considering my application. I would be glad to discuss how my experience can support $company's goals.",
            )
        }.filter { it.isNotBlank() }

        val greeting = if (input.tone == "enthusiastic") "Dear $company team," else "Dear $company hiring team,"
        val signOff = if (input.tone == "enthusiastic") "Best wishes," else "Kind regards,"
        val letter = buildString {
            append(greeting).append("\n\n")
            append(paragraphs.joinToString("\n\n"))
            append("\n\n").append(signOff)
            if (name.isNotBlank()) append('\n').append(name)
        }
        return CoverLetterResponse(letter)
    }

    /**
     * The Turkish letter. Names are never given a suffix (which would depend on their
     * vowels), so "X bünyesindeki" is used instead of "X'teki".
     */
    private fun writeTurkish(input: CoverLetterPayload, today: LocalDate): CoverLetterResponse {
        val resume = input.resume
        val company = input.company
        val position = input.position
        val years = DemoText.yearsOfExperience(resume.experience, today)?.takeIf { it > 0 }
        val latest = resume.experience.firstOrNull { it.title.isNotBlank() }
        val metric = DemoText.firstMetric(resume.experience.joinToString("\n") { it.description })
        val relevant = resume.skills.filter { skill ->
            input.jobDescription.isNotBlank() && Regex("(?<![\\p{L}\\p{N}])${Regex.escape(skill)}(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
                .containsMatchIn(input.jobDescription)
        }
        val skillText = DemoText.joinNatural(relevant.ifEmpty { resume.skills }.take(3), "tr")
        val experience = years?.let { "$it yıllık deneyim" } ?: "uygulamalı deneyim"
        val roleIntro = latest?.let { role ->
            val current = role.end == null || role.end == PRESENT
            val place = if (role.company.isNotBlank()) "${role.company} bünyesinde " else ""
            val highlight = role.description.lineSequence().map { it.trim().trimStart('-', '•', '*', ' ') }.firstOrNull { it.length > 20 }
            val intro = if (current) "Şu anda $place${role.title} olarak çalışıyorum." else "${place.replaceFirstChar { it.uppercase() }}${role.title} olarak çalıştım."
            if (highlight != null) "$intro Bu roldeki öne çıkan çalışmalarımdan biri: ${highlight.trimEnd('.')}." else intro
        }
        val forRole = "$company bünyesindeki $position"
        val paragraphs = when (input.tone) {
            "confident" -> listOf(
                "$forRole rolüne başvuruyorum, çünkü bu rol en iyi yaptığım işle örtüşüyor${if (skillText.isNotBlank()) ": $skillText" else ""}.",
                listOfNotNull(roleIntro, metric?.let { "En son elde ettiğim sonuç: $it." }).joinToString(" "),
                "$experience ve ürün teslim etme konusunda kanıtlanmış bir geçmiş getiriyorum; aynı etkiyi $company ekibinde de yaratmaya hazırım. " +
                    "Ekibiniz için neler yapabileceğimi konuşmak isterim.",
            )
            "concise" -> listOf(
                "$forRole pozisyonuna başvurmak istiyorum.",
                listOfNotNull(roleIntro, if (skillText.isNotBlank()) "$skillText deneyimim bu role çok uygun." else null).joinToString(" "),
                "Zaman ayırdığınız için teşekkür ederim. Görüşmekten memnuniyet duyarım.",
            )
            "enthusiastic" -> listOf(
                "$forRole ilanını görünce çok heyecanlandım. Tam da hedeflediğim türden bir rol!",
                listOfNotNull(roleIntro, metric?.let { "Özellikle gurur duyduğum bir sonuç: $it." }).joinToString(" "),
                if (skillText.isNotBlank()) {
                    "$skillText ile çalışmayı çok seviyorum ve bunu $company ekibinde yapma fikri beni gerçekten motive ediyor."
                } else {
                    "$company ekibiyle birlikte büyüme fikri beni gerçekten motive ediyor."
                },
                "Başvurumu değerlendirdiğiniz için teşekkür ederim. $company ekibine nasıl katkı sağlayabileceğimi konuşmayı çok isterim.",
            )
            else -> listOf(
                "$forRole pozisyonu için başvurmak istiyorum. $experience ile ekibinize katkı sağlamaktan memnuniyet duyarım.",
                listOfNotNull(roleIntro, metric?.let { "Gurur duyduğum sonuçlardan biri: $it." }).joinToString(" "),
                if (skillText.isNotBlank()) {
                    "$skillText konusundaki deneyimim bu rolün gereksinimleriyle yakından örtüşüyor; güvenilir, sürdürülebilir ve iyi test edilmiş yazılım geliştirmeye özen gösteriyorum."
                } else {
                    "Güvenilir, sürdürülebilir ve iyi test edilmiş yazılım geliştirmeye özen gösteriyorum."
                },
                "Başvurumu değerlendirdiğiniz için teşekkür ederim. Deneyimimin $company hedeflerine nasıl katkı sağlayabileceğini konuşmaktan memnuniyet duyarım.",
            )
        }.filter { it.isNotBlank() }
        val greeting = if (input.tone == "enthusiastic") "Merhaba $company ekibi," else "Sayın $company işe alım ekibi,"
        val signOff = if (input.tone == "enthusiastic") "İyi dileklerimle," else "Saygılarımla,"
        val letter = buildString {
            append(greeting).append("\n\n")
            append(paragraphs.joinToString("\n\n") { it.replaceFirstChar { c -> c.uppercase() } })
            append("\n\n").append(signOff)
            if (resume.fullName.isNotBlank()) append('\n').append(resume.fullName)
        }
        return CoverLetterResponse(letter)
    }

    /** Turns a CV bullet like "Led the migration..." into "I led the migration...". */
    private fun asClause(bullet: String): String {
        val first = bullet.substringBefore(' ')
        val rest = bullet.substringAfter(' ', "")
        return when {
            first.equals("Responsible", ignoreCase = true) -> "I was ${bullet.replaceFirstChar { it.lowercase() }}"
            first.endsWith("ed") || first in IRREGULAR_PAST ->
                "I ${first.lowercase()} $rest".trimEnd()
            first in PRESENT_VERBS -> "I ${first.lowercase()} $rest".trimEnd()
            else -> "my work includes: ${bullet.replaceFirstChar { it.lowercase() }}"
        }
    }

    private val IRREGULAR_PAST = setOf("Led", "Built", "Ran", "Cut", "Wrote", "Drove", "Made", "Grew", "Took", "Won", "Set", "Shipped")
    private val PRESENT_VERBS = setOf("Mentor", "Lead", "Build", "Own", "Run", "Manage", "Design", "Develop", "Maintain")
}
