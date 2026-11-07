package com.careerassistant.core.domain.cv

import com.careerassistant.core.domain.model.CvSection
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.WorkExperience
import java.time.LocalDate

/** What the parser recognised in a CV's text. */
data class ParsedCv(
    val content: ResumeContent,
    val detectedSections: Set<CvSection>,
) {
    /** Sections a typical CV has but this one seemed to lack (or used unusual headings for). */
    val missingSections: Set<CvSection>
        get() = EXPECTED - detectedSections

    private companion object {
        val EXPECTED = setOf(CvSection.Contact, CvSection.Summary, CvSection.Experience, CvSection.Education, CvSection.Skills)
    }
}

/**
 * Turns plain CV text (as extracted from a PDF or pasted) into structured fields.
 *
 * CVs have no standard layout, so this is a best-effort heuristic: it recognises
 * common English section headings, contact details and date ranges. The user reviews
 * and corrects the result in the editor, and the raw text is always kept.
 */
object CvTextParser {

    fun parse(rawText: String): ParsedCv {
        val lines = normalize(rawText)
        val sections = splitSections(lines)
        val detected = sections.keys.filterNotNull().toMutableSet()

        val email = EMAIL.find(rawText)?.value.orEmpty()
        val phone = PHONE.findAll(rawText).map { it.value.trim() }
            .firstOrNull { candidate -> candidate.count(Char::isDigit) in MIN_PHONE_DIGITS..MAX_PHONE_DIGITS }
            .orEmpty()
        if (email.isNotEmpty() || phone.isNotEmpty()) detected += CvSection.Contact

        val content = ResumeContent(
            fullName = findName(sections[null].orEmpty()),
            email = email,
            phone = phone,
            summary = sections[CvSection.Summary].orEmpty().joinToString(" ") { it.stripBullet() }.trim(),
            experiences = parseExperience(sections[CvSection.Experience].orEmpty()),
            education = parseEducation(sections[CvSection.Education].orEmpty()),
            skills = splitItems(sections[CvSection.Skills].orEmpty()).take(MAX_SKILLS).map { Skill(name = it) },
            projects = parseProjects(sections[CvSection.Projects].orEmpty()),
            certifications = sections[CvSection.Certifications].orEmpty()
                .flatMap { it.stripBullet().split(';') }
                .map { it.trim() }
                .filter { it.length in 2..MAX_LINE_ITEM_LENGTH },
            languages = splitItems(sections[CvSection.Languages].orEmpty()),
        )
        return ParsedCv(content, detected)
    }

    // ---- Lines and sections ------------------------------------------------------

    private fun normalize(text: String): List<String> =
        text.replace("\r", "\n")
            .replace(' ', ' ')
            .lines()
            .map { it.replace(WHITESPACE_RUN, " ").trim() }
            .filter { it.isNotEmpty() }

    /** Lines grouped under their heading; the key null holds everything before the first heading. */
    private fun splitSections(lines: List<String>): Map<CvSection?, List<String>> {
        val result = linkedMapOf<CvSection?, MutableList<String>>(null to mutableListOf())
        var current: CvSection? = null
        for (line in lines) {
            val heading = headingOf(line)
            if (heading != null) {
                current = heading
                result.getOrPut(heading) { mutableListOf() }
            } else {
                result.getValue(current).add(line)
            }
        }
        return result
    }

    private fun headingOf(line: String): CvSection? {
        if (line.length > MAX_HEADING_LENGTH) return null
        val key = normalizeHeading(line)
            .replace(" and ", " & ")
            .replace(" ve ", " & ")
            .replace(NON_HEADING_CHARS, "")
            .replace(WHITESPACE_RUN, " ")
            .trim()
        return HEADINGS.entries.firstOrNull { (_, names) -> key in names }?.key
    }

    private fun findName(headerLines: List<String>): String =
        headerLines.take(NAME_SEARCH_LINES).firstOrNull { line ->
            val words = line.split(' ')
            words.size in 2..4 &&
                line.length <= MAX_NAME_LENGTH &&
                line.none { it.isDigit() || it == '@' || it == '|' || it == ',' } &&
                words.all { word -> word.first().isLetter() && word.all { it.isLetter() || it in "-'." } }
        }.orEmpty()

    // ---- Dated entries -----------------------------------------------------------

    private class RawEntry(val headingParts: List<String>, val dates: DateRange?, val body: List<String>)

    private data class DateRange(val start: LocalDate?, val end: LocalDate?, val isCurrent: Boolean)

    /**
     * Splits a section into entries anchored on lines that contain a date (range). An
     * entry's heading is the anchor line minus the date plus up to two short lines just
     * above it; everything after the anchor until the next heading is the body.
     */
    private fun parseEntries(lines: List<String>, anchor: Regex): List<RawEntry> {
        val anchors = lines.indices.filter { anchor.containsMatchIn(lines[it]) && !lines[it].isBullet() }
        if (anchors.isEmpty()) {
            if (lines.isEmpty()) return emptyList()
            return listOf(RawEntry(splitHeading(lines.first()), null, lines.drop(1)))
        }
        val headingStarts = anchors.mapIndexed { k, index ->
            val floor = if (k == 0) 0 else anchors[k - 1] + 1
            var start = index
            while (start - 1 >= floor && index - (start - 1) <= MAX_HEADING_LINES && lines[start - 1].looksLikeHeading()) start--
            start
        }
        return anchors.mapIndexed { k, index ->
            val headingLines = lines.subList(headingStarts[k], index) + anchor.replace(lines[index], " ")
            val bodyEnd = if (k + 1 < anchors.size) headingStarts[k + 1] else lines.size
            RawEntry(
                headingParts = headingLines.flatMap(::splitHeading),
                dates = parseRange(anchor.find(lines[index])!!.value),
                body = lines.subList(index + 1, bodyEnd),
            )
        }
    }

    private fun parseExperience(lines: List<String>): List<WorkExperience> =
        parseEntries(lines, DATE_RANGE).map { entry ->
            val parts = entry.headingParts
            WorkExperience(
                title = parts.getOrElse(0) { "" },
                company = parts.getOrElse(1) { "" },
                location = parts.drop(2).joinToString(", "),
                startDate = entry.dates?.start,
                endDate = entry.dates?.end,
                isCurrent = entry.dates?.isCurrent == true,
                description = joinBody(entry.body),
            )
        }.filter { it.title.isNotBlank() || it.description.isNotBlank() }

    private fun parseEducation(lines: List<String>): List<Education> =
        parseEntries(lines, DATE_RANGE_OR_YEAR).map { entry ->
            val parts = entry.headingParts
            val degreePart = parts.firstOrNull { DEGREE.containsMatchIn(it) }
            val institution = parts.firstOrNull { it != degreePart && INSTITUTION.containsMatchIn(it) }
                ?: parts.firstOrNull { it != degreePart }
                ?: ""
            val (degree, field) = splitDegree(degreePart.orEmpty())
            Education(
                institution = institution,
                degree = degree,
                fieldOfStudy = field,
                startDate = entry.dates?.start,
                endDate = entry.dates?.end,
                description = joinBody(entry.body),
            )
        }.filter { it.institution.isNotBlank() }

    /**
     * One line per bullet or sentence. PDFs hard-wrap long lines, so a line that doesn't
     * start a bullet and follows one without closing punctuation continues it.
     */
    private fun joinBody(lines: List<String>): String {
        val out = mutableListOf<String>()
        for (line in lines) {
            val continues = !line.isBullet() && out.isNotEmpty() && out.last().last() !in SENTENCE_END
            if (continues) out[out.lastIndex] = out.last() + " " + line else out += line.stripBullet()
        }
        return out.filter { it.isNotBlank() }.joinToString("\n").trim()
    }

    /** "BSc in Computer Engineering" -> ("BSc", "Computer Engineering"). */
    /**
     * Lower-cases a heading so English and Turkish spellings compare equal: "İŞ DENEYİMİ",
     * "İş Deneyimi" and "IS DENEYIMI" all become "iş deneyimi"-like keys (dotted and dotless
     * i are treated alike, since PDFs mix them).
     */
    private fun normalizeHeading(text: String): String = text.lowercase().replace("\u0307", "").replace('ı', 'i')

    private fun splitDegree(text: String): Pair<String, String> {
        val match = DEGREE_FIELD.find(text)
        return if (match != null) match.groupValues[1].trim() to match.groupValues[2].trim() else text to ""
    }

    private fun parseRange(text: String): DateRange {
        val tokens = DATE_TOKEN.findAll(text).map { it.value }.toList()
        val current = PRESENT.containsMatchIn(text)
        val first = tokens.getOrNull(0)?.let(::parseDate)
        // A lone year (e.g. a graduation year) marks the end of the period.
        if (tokens.size == 1 && !current) return DateRange(start = null, end = first, isCurrent = false)
        val end = if (current) null else tokens.getOrNull(1)?.let(::parseDate)
        return DateRange(start = first, end = end, isCurrent = current)
    }

    private fun parseDate(token: String): LocalDate? {
        val year = YEAR.find(token)?.value?.toInt() ?: return null
        val lower = token.lowercase()
        val month = MONTHS.indexOfFirst { lower.startsWith(it) }.takeIf { it >= 0 }?.plus(1)
            ?: TURKISH_MONTHS.indexOfFirst { lower.startsWith(it) }.takeIf { it >= 0 }?.plus(1)
            ?: NUMERIC_MONTH.find(token)?.groupValues?.get(1)?.toInt()?.takeIf { it in 1..12 }
            ?: 1
        return LocalDate.of(year, month, 1)
    }

    /** A project is a name line plus its bullets: "Habitly — tracker. 10k downloads." */
    private fun parseProjects(lines: List<String>): List<String> {
        val projects = mutableListOf<String>()
        for (line in lines) {
            val previous = projects.lastOrNull()
            when {
                previous == null -> projects += line.stripBullet()
                line.isBullet() -> {
                    val separator = if (previous.last() in SENTENCE_END) " " else ". "
                    projects[projects.lastIndex] = previous + separator + line.stripBullet()
                }
                // A wrapped line continues the previous one; otherwise a new project starts.
                previous.last() !in SENTENCE_END && line.first().isLowerCase() ->
                    projects[projects.lastIndex] = "$previous $line"
                else -> projects += line.stripBullet()
            }
        }
        return projects.map { it.take(MAX_LINE_ITEM_LENGTH).trim() }.filter { it.length > 1 }
    }

    // ---- Small helpers -----------------------------------------------------------

    /** Splits "Mobile: Kotlin, Java | Git" style lists into distinct short items. */
    private fun splitItems(lines: List<String>): List<String> {
        val seen = mutableSetOf<String>()
        return lines.flatMap { line ->
            val text = line.stripBullet()
            // "Mobile: Kotlin, Compose" -> the label before the colon is not a skill.
            val items = if (':' in text) text.substringAfter(':') else text
            items.split(ITEM_SEPARATOR)
        }.map { it.trim().trimEnd('.') }
            .filter { it.length in 1..MAX_ITEM_LENGTH && it.split(' ').size <= MAX_ITEM_WORDS }
            .filter { seen.add(it.lowercase()) }
    }

    private fun splitHeading(line: String): List<String> =
        line.split(HEADING_SEPARATOR)
            .map { it.trim().trim(',', '|', '-', '–', '—', '(', ')').trim() }
            .filter { it.isNotEmpty() }

    private fun String.isBullet() = BULLET.containsMatchIn(this)

    private fun String.stripBullet() = replace(BULLET, "").trim()

    private fun String.looksLikeHeading() =
        !isBullet() && length <= MAX_ENTRY_HEADING_LENGTH && !trimEnd().endsWith('.')

    private const val MAX_HEADING_LENGTH = 40
    private const val MAX_ENTRY_HEADING_LENGTH = 80
    private const val MAX_HEADING_LINES = 2
    private const val MAX_NAME_LENGTH = 40
    private const val NAME_SEARCH_LINES = 6
    private const val MAX_ITEM_LENGTH = 40
    private const val MAX_ITEM_WORDS = 5
    private const val MAX_SKILLS = 60
    private const val MAX_LINE_ITEM_LENGTH = 300
    private const val MIN_PHONE_DIGITS = 9
    private const val MAX_PHONE_DIGITS = 15

    private const val SENTENCE_END = ".!?:;"
    private val WHITESPACE_RUN = Regex("[\\t ]+")
    private val NON_HEADING_CHARS = Regex("[^\\p{L}& ]")
    private val BULLET = Regex("^[•●▪■◦‣∙*➢➤►–-]\\s*")
    private val EMAIL = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val PHONE = Regex("(?<![\\w/])\\+?\\(?\\d[\\d ().-]{7,}\\d(?![\\w/])")
    private val HEADING_SEPARATOR = Regex("\\s+(?:at|@)\\s+|\\s*[|·•]\\s*|\\s+[–—-]\\s+|,\\s+")
    private val ITEM_SEPARATOR = Regex("[,;|•·]|\\s{2,}")
    private val YEAR = Regex("(?:19|20)\\d{2}")
    private val NUMERIC_MONTH = Regex("^(\\d{1,2})[/.]")
    private val DEGREE_FIELD = Regex("^(.*?)\\s+(?:in|of)\\s+(.+)$", RegexOption.IGNORE_CASE)

    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val TURKISH_MONTHS = listOf("oca", "şub", "mar", "nis", "may", "haz", "tem", "ağu", "eyl", "eki", "kas", "ara")
    private const val MONTH =
        "(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?|" +
            "oca(?:k)?|şub(?:at)?|mart|nis(?:an)?|mayıs|haz(?:iran)?|tem(?:muz)?|ağu(?:stos)?|eyl(?:ül)?|eki(?:m)?|kas(?:ım)?|ara(?:lık)?)"
    private const val DATE = "(?:$MONTH\\.?\\s+(?:19|20)\\d{2}|\\d{1,2}[/.](?:19|20)\\d{2}|(?:19|20)\\d{2})"
    private const val PRESENT_WORDS = "(?:present|current|now|today|ongoing|halen|günümüz|devam ediyor|hâlâ|şu an)"
    private val DATE_TOKEN = Regex(DATE, RegexOption.IGNORE_CASE)
    private val PRESENT = Regex("\\b$PRESENT_WORDS\\b", RegexOption.IGNORE_CASE)
    private val DATE_RANGE = Regex(
        "\\(?\\b$DATE\\s*(?:-|–|—|to|until)\\s*(?:$DATE|$PRESENT_WORDS)\\b\\)?",
        RegexOption.IGNORE_CASE,
    )
    private val DATE_RANGE_OR_YEAR = Regex("${DATE_RANGE.pattern}|\\(?\\b(?:19|20)\\d{2}\\b\\)?", RegexOption.IGNORE_CASE)

    private val DEGREE = Regex(
        "\\b(?:bachelor|master|b\\.?\\s?sc|m\\.?\\s?sc|b\\.?\\s?s|m\\.?\\s?s|ph\\.?\\s?d|mba|b\\.?\\s?a|m\\.?\\s?a|" +
            "b\\.?\\s?eng|m\\.?\\s?eng|associate|diploma|degree|high school|lisans|yüksek lisans|ön lisans|doktora|lise)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val INSTITUTION = Regex(
        "\\b(?:university|college|institute|school|academy|polytechnic|üniversitesi|üniversite|enstitüsü|lisesi|akademisi)\\b",
        RegexOption.IGNORE_CASE,
    )

    // English and Turkish headings; normalised like the lines they are compared with.
    private val HEADINGS: Map<CvSection, Set<String>> = mapOf(
        CvSection.Summary to setOf(
            "summary", "professional summary", "profile", "professional profile", "personal profile", "about", "about me",
            "objective", "career objective", "executive summary", "career summary",
            "özet", "profesyonel özet", "profil", "hakkımda", "kariyer hedefi", "kariyer özeti", "kişisel özet",
        ),
        CvSection.Experience to setOf(
            "experience", "work experience", "professional experience", "employment", "employment history",
            "work history", "career history", "relevant experience",
            "deneyim", "deneyimler", "iş deneyimi", "iş deneyimleri", "profesyonel deneyim", "çalışma deneyimi",
            "tecrübe", "iş tecrübesi", "kariyer geçmişi",
        ),
        CvSection.Education to setOf(
            "education", "academic background", "education & training", "academic history",
            "eğitim", "eğitim bilgileri", "öğrenim", "öğrenim bilgileri", "eğitim & sertifikalar",
        ),
        CvSection.Skills to setOf(
            "skills", "technical skills", "key skills", "core skills", "core competencies", "competencies",
            "technologies", "tech stack", "tools", "skills & tools", "skills & technologies", "tools & technologies",
            "beceriler", "yetenekler", "yetkinlikler", "teknik beceriler", "teknik yetenekler", "teknik yetkinlikler", "teknolojiler",
        ),
        CvSection.Projects to setOf(
            "projects", "personal projects", "selected projects", "key projects", "side projects",
            "projeler", "kişisel projeler", "öne çıkan projeler",
        ),
        CvSection.Certifications to setOf(
            "certifications", "certificates", "licenses & certifications", "licences & certifications",
            "courses", "courses & certifications", "certifications & courses",
            "sertifikalar", "sertifikalar & kurslar", "kurslar", "kurslar & sertifikalar", "belgeler",
        ),
        CvSection.Languages to setOf(
            "languages", "language skills", "spoken languages",
            "diller", "yabancı diller", "dil becerileri", "yabancı dil",
        ),
    ).mapValues { (_, names) -> names.mapTo(HashSet(), ::normalizeHeading) }
}
