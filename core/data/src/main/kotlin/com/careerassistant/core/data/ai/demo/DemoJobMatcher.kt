package com.careerassistant.core.data.ai.demo

import com.careerassistant.core.data.ai.ExperiencePayload
import com.careerassistant.core.data.ai.JobMatchPayload
import com.careerassistant.core.data.ai.JobMatchResponse
import com.careerassistant.core.data.ai.PRESENT
import com.careerassistant.core.data.ai.ResumePayload
import com.careerassistant.core.domain.cv.RoleKeywords
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Simulates an AI job match for demo mode with transparent heuristics: which known skills
 * the posting mentions and the CV shows, the years of experience asked for, and how close
 * the CV's job titles are to the role. Everything it says is derived from the two texts.
 */
internal object DemoJobMatcher {

    fun match(input: JobMatchPayload, today: LocalDate): JobMatchResponse {
        val tr = input.language == "tr"
        val job = input.job
        val resume = input.resume
        val jobText = job.title + "\n" + job.description
        val cvText = DemoText.cvText(resume)

        val niceToHaveFrom = NICE_TO_HAVE.find(job.description)?.range?.first?.plus(job.title.length + 1) ?: Int.MAX_VALUE
        val jobSkills = VOCABULARY
            .mapNotNull { term -> term.firstIndexIn(jobText)?.let { SkillMention(term, term.labelIn(jobText), it, it < niceToHaveFrom) } }
            .sortedBy { it.index }
            .take(MAX_JOB_SKILLS)
        val (matched, missing) = jobSkills.partition { it.term.isIn(cvText) }

        val requiredYears = YEARS.find(job.description)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..MAX_YEARS }
        val cvYears = DemoText.yearsOfExperience(resume.experience, today)
        val title = job.title.ifBlank { detectTitle(job.description).orEmpty() }
        val titleFit = titleFit(title, input)

        val score = score(matched, missing, requiredYears, cvYears, titleFit, title)
        val profileSkills = input.profile.skills

        return JobMatchResponse(
            matchScore = JsonPrimitive(score),
            matchingSkills = matched.map { it.name },
            missingSkills = missing.map { it.name },
            relevantExperience = relevantExperience(resume.experience, matched.map { it.term }, title, resume, jobText, tr),
            missingQualifications = missingQualifications(missing, requiredYears, cvYears, jobText, cvText, resume, tr),
            recommendedImprovements = improvements(matched, missing, profileSkills, title, resume, cvYears, requiredYears, tr),
            interviewTopics = interviewTopics(matched, missing, title, tr),
            explanation = explanation(matched, missing, requiredYears, cvYears, titleFit, resume.experience.firstOrNull(), tr),
            jobTitle = job.title.ifBlank { title }.ifBlank { null },
            company = job.company.ifBlank { detectCompany(job.description).orEmpty() }.ifBlank { null },
            location = job.location.ifBlank { detectLocation(job.description).orEmpty() }.ifBlank { null },
        )
    }

    /** A skill the posting asks for; [name] is how the posting calls it (e.g. GraphQL rather than REST). */
    private class SkillMention(val term: Term, val name: String, val index: Int, val required: Boolean)

    // ---- Scoring --------------------------------------------------------------------

    private fun score(
        matched: List<SkillMention>,
        missing: List<SkillMention>,
        requiredYears: Int?,
        cvYears: Int?,
        titleFit: Double,
        title: String,
    ): Int {
        val weight = { m: SkillMention -> if (m.required) 1.0 else NICE_TO_HAVE_WEIGHT }
        val total = (matched + missing).sumOf(weight)
        val skills = if (total == 0.0) NEUTRAL else matched.sumOf(weight) / total
        val years = when {
            requiredYears == null -> NEUTRAL_HIGH
            cvYears == null -> NEUTRAL
            else -> (cvYears.toDouble() / requiredYears).coerceAtMost(1.0)
        }
        var titleScore = titleFit
        if (SENIOR.containsMatchIn(title) && (cvYears ?: 0) < SENIOR_YEARS) titleScore -= SENIORITY_PENALTY
        val raw = SKILLS_WEIGHT * skills + YEARS_WEIGHT * years + TITLE_WEIGHT * titleScore.coerceIn(0.0, 1.0)
        return (raw * 100).roundToInt().coerceIn(MIN_SCORE, MAX_SCORE)
    }

    /** Share of the job title's meaningful words found in the candidate's titles and goals. */
    private fun titleFit(title: String, input: JobMatchPayload): Double {
        val words = title.significantWords()
        if (words.isEmpty()) return NEUTRAL
        val candidate = buildString {
            input.resume.experience.forEach { append(it.title).append(' ') }
            append(input.profile.headline).append(' ')
            input.profile.preferredPositions.forEach { append(it).append(' ') }
        }.significantWords()
        return words.count { it in candidate }.toDouble() / words.size
    }

    private fun String.significantWords(): Set<String> =
        lowercase().split(Regex("[^\\p{L}\\p{N}+#]+")).filter { it.length > 1 && it !in TITLE_STOPWORDS }.toSet()

    // ---- Lists (English or Turkish, by the requested language) ----------------------------

    private fun relevantExperience(
        experience: List<ExperiencePayload>,
        matched: List<Term>,
        title: String,
        resume: ResumePayload,
        jobText: String,
        tr: Boolean,
    ): List<String> = buildList {
        val titleWords = title.significantWords()
        val lang = if (tr) "tr" else "en"
        experience.take(MAX_ROLES).forEach { role ->
            // Skip skills the title already names ("Android" in "Android Developer").
            val used = matched
                .filter { it.isIn(role.title + "\n" + role.description) && !role.title.contains(it.name.substringBefore(' '), ignoreCase = true) }
                .map { it.name }
            val related = role.title.significantWords().any { it in titleWords }
            if (used.isEmpty() && !related) return@forEach
            val heading = when {
                role.company.isBlank() -> role.title
                tr -> "${role.title} · ${role.company}"
                else -> "${role.title} at ${role.company}"
            }
            val end = if (role.end == null || role.end == PRESENT) (if (tr) "halen" else "present") else role.end.take(4)
            val period = role.start?.let { " (${it.take(4)}–$end)" }.orEmpty()
            val detail = when {
                used.isNotEmpty() && tr -> ": ${DemoText.joinNatural(used.take(4), lang)} ile uygulamalı deneyim"
                used.isNotEmpty() -> ": hands-on with ${DemoText.joinNatural(used.take(4))}"
                tr -> ": bu pozisyonla yakından ilgili bir rol"
                else -> ": a closely related role"
            }
            add(heading + period + detail + ".")
        }
        if (DEGREE.containsMatchIn(jobText)) {
            resume.education.firstOrNull()?.let { edu ->
                val degree = listOf(edu.degree, edu.fieldOfStudy).filter(String::isNotBlank).joinToString(" ")
                val school = if (edu.institution.isNotBlank()) ", ${edu.institution}" else ""
                if (degree.isNotBlank()) add(if (tr) "$degree$school: eğitim şartını karşılıyor." else "$degree$school meets the degree requirement.")
            }
        }
    }.take(MAX_ITEMS)

    private fun missingQualifications(
        missing: List<SkillMention>,
        requiredYears: Int?,
        cvYears: Int?,
        jobText: String,
        cvText: String,
        resume: ResumePayload,
        tr: Boolean,
    ): List<String> = buildList {
        if (requiredYears != null) {
            when {
                cvYears == null -> add(
                    if (tr) "İlan $requiredYears+ yıl deneyim istiyor; CV'nde bunu gösteren tarihler yok."
                    else "The role asks for $requiredYears+ years of experience; your CV has no dates that show this.",
                )
                cvYears < requiredYears -> add(
                    if (tr) "$requiredYears+ yıl deneyim isteniyor; CV'n yaklaşık $cvYears yıl gösteriyor."
                    else "$requiredYears+ years of experience asked; your CV shows about $cvYears.",
                )
            }
        }
        if (DEGREE.containsMatchIn(jobText) && resume.education.isEmpty()) {
            add(if (tr) "İlgili bir alanda diploma isteniyor; CV'nde eğitim bilgisi yok." else "A degree in a related field is mentioned; your CV lists no education.")
        }
        LANGUAGES.filter { (english, turkish) ->
            val asked = Regex("\\b$english\\b").containsMatchIn(jobText) || unicodeWord(turkish).containsMatchIn(jobText)
            val listed = Regex("\\b$english\\b", RegexOption.IGNORE_CASE).containsMatchIn(cvText) || unicodeWord(turkish).containsMatchIn(cvText)
            asked && !listed
        }
            .take(2)
            .forEach { (english, turkish) ->
                add(if (tr) "İlanda $turkish bilgisi isteniyor; CV'nde bu dil yok." else "$english language skills are mentioned; your CV doesn't list them.")
            }
        missing.filter { it.required }.take(3).forEach { add(if (tr) "Gerekli deneyim: ${it.name}." else "Required experience with ${it.name}.") }
    }.take(MAX_ITEMS)

    private fun improvements(
        matched: List<SkillMention>,
        missing: List<SkillMention>,
        profileSkills: List<String>,
        title: String,
        resume: ResumePayload,
        cvYears: Int?,
        requiredYears: Int?,
        tr: Boolean,
    ): List<String> = buildList {
        val lang = if (tr) "tr" else "en"
        val inProfile = missing.filter { mention -> profileSkills.any { mention.term.isIn(it) } }
        inProfile.take(2).forEach {
            add(if (tr) "${it.name} becerisini bu CV'ye ekle; profilinde var ama CV'de yok." else "Add ${it.name} to this CV; it is in your profile but not on the CV.")
        }
        val notInSummary = matched.filterNot { it.term.isIn(resume.summary) }.take(3).map { it.name }
        if (notInSummary.size >= 2) {
            val list = DemoText.joinNatural(notInSummary, lang)
            add(if (tr) "Özetinde $list konularından bahset; bu rolün merkezinde yer alıyorlar." else "Mention $list in your summary; they are central to this role.")
        }
        (missing - inProfile.toSet()).firstOrNull { it.required }?.let {
            add(
                if (tr) "${it.name} kullandıysan bir rol ya da projeye somut bir örnek ekle. Kullanmadıysan küçük bir yan proje bunu gösterebilir."
                else "If you have used ${it.name}, add a concrete example to a role or project. If not, a small side project would show it.",
            )
        }
        if (requiredYears != null && cvYears == null) {
            add(if (tr) "Deneyim seviyenin net görünmesi için her role başlangıç ve bitiş tarihi ekle." else "Add start and end dates to each role so your experience level is clear.")
        }
        if (title.isNotBlank() && title.significantWords().none { it in resume.summary.lowercase() }) {
            add(
                if (tr) "Seni doğru tanımlıyorsa ilandaki ifadeyi (\"$title\") özetinde kullan."
                else "Use the posting's wording (\"$title\") in your summary if it truthfully describes you.",
            )
        }
        if (DemoText.firstMetric(resume.experience.joinToString("\n") { it.description }) == null) {
            add(
                if (tr) "Son rollerindeki sonuçları sayılarla göster: performans kazanımı, ulaşılan kullanıcı ya da yayın sıklığı gibi."
                else "Quantify results in your recent roles, such as performance gains, users reached or release frequency.",
            )
        }
    }.take(MAX_ITEMS)

    private fun interviewTopics(matched: List<SkillMention>, missing: List<SkillMention>, title: String, tr: Boolean): List<String> = buildList {
        val topics = if (tr) TOPICS_TR else TOPICS
        matched.take(3).forEach {
            add(
                topics[it.term.name]
                    ?: if (tr) "${it.name}: onu kullandığın bir projeyi ve verdiğin ödünleşim kararlarını anlat."
                    else "${it.name}: walk through a project where you used it and the trade-offs you made.",
            )
        }
        missing.firstOrNull { it.required }?.let {
            add(
                if (tr) "${it.name} konusunda nasıl hızla yetkinleşeceğin ve yararlanabileceğin benzer deneyimler."
                else "How you would get up to speed with ${it.name}, and related experience you can draw on.",
            )
        }
        if (SENIOR.containsMatchIn(title)) {
            add(if (tr) "Teknik liderlik: yönlendirdiğin kararlar, mentorluk ve anlaşmazlıkları yönetme." else "Technical leadership: decisions you drove, mentoring and handling disagreement.")
        }
        add(
            if (tr) "Gurur duyduğun bir proje: rolün, en zor problem ve ölçülebilir sonuç."
            else "A project you are proud of: your role, the hardest problem and the measurable result.",
        )
    }.distinct().take(MAX_ITEMS)

    private fun explanation(
        matched: List<SkillMention>,
        missing: List<SkillMention>,
        requiredYears: Int?,
        cvYears: Int?,
        titleFit: Double,
        latestRole: ExperiencePayload?,
        tr: Boolean,
    ): String = buildList {
        val lang = if (tr) "tr" else "en"
        val total = matched.size + missing.size
        if (total == 0) {
            add(
                if (tr) "İlan az sayıda belirli teknoloji içeriyor; bu karşılaştırma büyük ölçüde unvanlarına ve deneyimine dayanıyor."
                else "The posting names few specific technologies, so this comparison relies mostly on your job titles and experience.",
            )
        } else {
            val examples = DemoText.joinNatural(matched.take(3).map { it.name }, lang)
            add(
                when {
                    tr && matched.isEmpty() -> "CV'n bu ilandaki $total becerinin hiçbirini göstermiyor."
                    tr -> "CV'n bu ilanda geçen $total becerinin ${matched.size} tanesini gösteriyor; örneğin $examples."
                    matched.isEmpty() -> "Your CV shows none of the $total skills this posting mentions."
                    else -> "Your CV shows ${matched.size} of the $total skills this posting mentions, including $examples."
                },
            )
        }
        if (missing.isNotEmpty()) {
            val gaps = DemoText.joinNatural(missing.take(3).map { it.name }, lang)
            add(if (tr) "En önemli eksikler: $gaps." else "The main gaps are $gaps.")
        }
        if (requiredYears != null && cvYears != null) {
            add(
                when {
                    tr && cvYears >= requiredYears -> "İlan $requiredYears+ yıl deneyim istiyor; CV'n yaklaşık $cvYears yıl gösteriyor ve bu şartı karşılıyor."
                    tr -> "İlan $requiredYears+ yıl deneyim istiyor; CV'n ise yaklaşık $cvYears yıl gösteriyor."
                    cvYears >= requiredYears -> "The role asks for $requiredYears+ years and your CV shows about $cvYears, which meets it."
                    else -> "The role asks for $requiredYears+ years while your CV shows about $cvYears."
                },
            )
        }
        if (latestRole != null && latestRole.title.isNotBlank()) {
            add(
                when {
                    tr && titleFit >= GOOD_TITLE_FIT -> "${latestRole.title} rolün bu pozisyonla yakından ilgili."
                    tr -> "Unvanların bu rolden farklı; ortak noktaları özetinde açıkça belirt."
                    titleFit >= GOOD_TITLE_FIT -> "Your role as ${latestRole.title} is closely related to this position."
                    else -> "Your job titles differ from this role, so make the overlap explicit in your summary."
                },
            )
        }
    }.joinToString(" ")

    /** A whole-word, case-insensitive match that also works for Turkish letters. */
    private fun unicodeWord(word: String) =
        Regex("(?<![\\p{L}\\p{N}])${Regex.escape(word)}(?![\\p{L}\\p{N}])", setOf(RegexOption.IGNORE_CASE))

    // ---- Posting details --------------------------------------------------------------

    fun detectTitle(description: String): String? {
        LABELLED_TITLE.find(description)?.let { return it.groupValues[1].trim() }
        HIRING_TITLE.find(description)?.let { return it.groupValues[1].trim() }
        val first = description.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return null
        return first.takeIf { it.length <= MAX_TITLE_LENGTH && !it.endsWith('.') && it.split(' ').size <= MAX_TITLE_WORDS }
    }

    fun detectCompany(description: String): String? =
        (LABELLED_COMPANY.find(description) ?: LEADING_COMPANY.find(description) ?: JOIN_COMPANY.find(description))
            ?.groupValues?.get(1)?.trim()?.trimEnd(',', '.', '!')

    fun detectLocation(description: String): String? =
        LABELLED_LOCATION.find(description)?.groupValues?.get(1)?.trim()
            ?: REMOTE.find(description)?.value?.replaceFirstChar { it.uppercase() }

    // ---- Vocabulary ---------------------------------------------------------------------

    /** A skill and the ways a text may name it. */
    private class Term(val name: String, aliases: List<String>, caseSensitive: Boolean) {
        private val names = listOf(name) + aliases
        private val patterns = names.map { alias ->
            val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            Regex("(?<![\\p{L}\\p{N}])${Regex.escape(alias)}(?![\\p{L}\\p{N}])", options)
        }

        fun firstIndexIn(text: String): Int? = patterns.mapNotNull { it.find(text)?.range?.first }.minOrNull()

        /**
         * The canonical name if the text uses it, otherwise the alias the text uses, capitalised
         * ("GraphQL" for REST, "Mentor" rather than "mentor").
         */
        fun labelIn(text: String): String {
            val index = patterns.indexOfFirst { it.containsMatchIn(text) }.coerceAtLeast(0)
            return names[index].replaceFirstChar { it.uppercaseChar() }
        }

        fun isIn(text: String): Boolean = patterns.any { it.containsMatchIn(text) }
    }

    /** Skill names that are also everyday words only count when capitalised like the product. */
    private val CASE_SENSITIVE = setOf("Room", "Combine", "React", "Spring Boot", "Swift", "Performance", "Flow", "Go")

    /** Overlapping or too-generic role keywords that would double count one mention. */
    private val EXCLUDED = setOf("Cloud", "Debugging", "Documentation", "Performance")

    private val EXTRA = listOf(
        Term("Kotlin Multiplatform", listOf("KMP", "KMM"), caseSensitive = false),
        Term("Firebase", emptyList(), caseSensitive = false),
        Term("WorkManager", emptyList(), caseSensitive = false),
        Term("RxJava", listOf("Rx"), caseSensitive = true),
        Term("Python", emptyList(), caseSensitive = false),
        Term("Go", listOf("Golang"), caseSensitive = true),
        Term("Node.js", listOf("Node"), caseSensitive = true),
        Term("Mentoring", listOf("mentor", "mentored", "mentorship"), caseSensitive = false),
        Term("Security", listOf("OWASP", "encryption"), caseSensitive = false),
        Term("Offline-first", listOf("offline"), caseSensitive = false),
        Term("Analytics", listOf("A/B testing", "experimentation"), caseSensitive = false),
    )

    /** Aliases too common in ordinary prose to signal a skill on their own. */
    private val AMBIGUOUS_ALIASES = setOf("flow", "api", "apis", "cloud", "responsive", "modular", "architecture", "messaging", "profiling")

    private val VOCABULARY: List<Term> = RoleKeywords.all
        .filter { it.name !in EXCLUDED }
        .map { Term(it.name, it.aliases.filter { alias -> alias.lowercase() !in AMBIGUOUS_ALIASES }, it.name in CASE_SENSITIVE) } + EXTRA

    private val TOPICS = mapOf(
        "Kotlin" to "Kotlin language features: null safety, sealed and data classes, extension functions and generics.",
        "Jetpack Compose" to "Compose state management, recomposition, side effects and performance.",
        "Coroutines" to "Coroutines: structured concurrency, cancellation, dispatchers and Flow operators.",
        "MVVM" to "Architecture patterns (MVVM/MVI), unidirectional data flow and where business logic belongs.",
        "Clean Architecture" to "Modularisation and Clean Architecture: layer boundaries, dependencies and trade-offs.",
        "Hilt" to "Dependency injection with Hilt/Dagger: scopes, components and testing.",
        "Room" to "Local persistence with Room: migrations, relations and observing data with Flow.",
        "Unit testing" to "Testing strategy: unit tests, fakes versus mocks, and testing coroutines.",
        "UI testing" to "UI testing: Compose test APIs, semantics and keeping UI tests stable.",
        "CI/CD" to "CI/CD: build pipelines, release automation and keeping builds fast.",
        "Android SDK" to "Android fundamentals: lifecycle, configuration changes, process death and background work.",
        "Java" to "Java fundamentals: collections, concurrency and the JVM memory model.",
        "Spring Boot" to "Spring Boot: dependency injection, transactions and building REST APIs.",
        "System design" to "System design: scaling a service, data modelling and failure handling.",
        "REST" to "API design: REST conventions, pagination, error handling and versioning.",
        "SQL" to "SQL: joins, indexes and query performance.",
        "Accessibility" to "Accessibility: semantics, TalkBack, touch targets and contrast.",
    )

    private val TOPICS_TR = mapOf(
        "Kotlin" to "Kotlin dil özellikleri: null safety, sealed ve data class'lar, extension fonksiyonlar ve generics.",
        "Jetpack Compose" to "Compose'da state yönetimi, recomposition, side effect'ler ve performans.",
        "Coroutines" to "Coroutine'ler: structured concurrency, iptal, dispatcher'lar ve Flow operatörleri.",
        "MVVM" to "Mimari kalıplar (MVVM/MVI), tek yönlü veri akışı ve iş mantığının nerede durduğu.",
        "Clean Architecture" to "Modülerleştirme ve Clean Architecture: katman sınırları, bağımlılıklar ve ödünleşimler.",
        "Hilt" to "Hilt/Dagger ile bağımlılık enjeksiyonu: scope'lar, component'ler ve test.",
        "Room" to "Room ile yerel veri saklama: migration'lar, ilişkiler ve Flow ile veriyi izleme.",
        "Unit testing" to "Test stratejisi: unit testler, fake ve mock farkı, coroutine'leri test etme.",
        "UI testing" to "UI testleri: Compose test API'leri, semantics ve UI testlerini kararlı tutma.",
        "CI/CD" to "CI/CD: derleme hatları, yayın otomasyonu ve derlemeleri hızlı tutma.",
        "Android SDK" to "Android temelleri: yaşam döngüsü, yapılandırma değişiklikleri, process death ve arka plan işleri.",
        "Java" to "Java temelleri: koleksiyonlar, eşzamanlılık ve JVM bellek modeli.",
        "Spring Boot" to "Spring Boot: bağımlılık enjeksiyonu, transaction'lar ve REST API geliştirme.",
        "System design" to "Sistem tasarımı: bir servisi ölçekleme, veri modelleme ve hata yönetimi.",
        "REST" to "API tasarımı: REST kuralları, sayfalama, hata yönetimi ve sürümleme.",
        "SQL" to "SQL: join'ler, index'ler ve sorgu performansı.",
        "Accessibility" to "Erişilebilirlik: semantics, TalkBack, dokunma alanları ve kontrast.",
    )

    private val NICE_TO_HAVE = Regex(
        "nice to have|nice-to-have|bonus|preferred|is a plus|would be a plus|good to have|tercih sebebi|tercihen|artı olarak|avantaj",
        RegexOption.IGNORE_CASE,
    )
    private val YEARS = Regex("(\\d{1,2})\\s*\\+?\\s*(?:years|yrs|yıl)", RegexOption.IGNORE_CASE)
    private val SENIOR = Regex("\\b(senior|sr\\.?|lead|staff|principal)\\b", RegexOption.IGNORE_CASE)
    private val DEGREE = Regex(
        "\\b(bachelor'?s?|master'?s?|degree|bsc|msc|b\\.sc|m\\.sc|phd|lisans|yüksek lisans|üniversite mezunu|mezun)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val LABELLED_TITLE = Regex("(?im)^\\s*(?:job title|position|role)\\s*:\\s*(.{2,80})$")
    private val LABELLED_COMPANY = Regex("(?im)^\\s*company\\s*:\\s*(.{2,60})$")
    private val LABELLED_LOCATION = Regex("(?im)^\\s*location\\s*:\\s*(.{2,60})$")
    private val HIRING_TITLE = Regex(
        "(?:looking for|hiring|seeking)\\s+(?:an?|our next|a new)\\s+((?:[A-Z][\\w+#/-]*)(?:\\s+[A-Z][\\w+#/()-]*){0,4})",
    )
    private val LEADING_COMPANY = Regex(
        "^\\s*((?:[A-Z][\\w&.-]*)(?:\\s+[A-Z][\\w&.-]*){0,2})\\s+(?:is|are|builds|helps|makes|creates|develops|provides|powers|was)\\b",
    )
    private val JOIN_COMPANY = Regex("\\b(?:[Jj]oin|[Aa]t)\\s+((?:[A-Z][\\w&.-]*)(?:\\s+[A-Z][\\w&.-]*){0,2})")
    private val REMOTE = Regex("\\b(fully remote|remote|hybrid|on-site|onsite)\\b", RegexOption.IGNORE_CASE)
    /** English and Turkish names of languages postings often ask for. */
    private val LANGUAGES = listOf(
        "English" to "İngilizce", "German" to "Almanca", "French" to "Fransızca", "Spanish" to "İspanyolca",
        "Dutch" to "Felemenkçe", "Turkish" to "Türkçe", "Italian" to "İtalyanca", "Portuguese" to "Portekizce",
    )
    private val TITLE_STOPWORDS = setOf(
        "senior", "sr", "junior", "jr", "lead", "staff", "principal", "mid", "level", "the", "and", "of", "for", "in", "at", "with", "ii", "iii",
    )

    private const val SKILLS_WEIGHT = 0.6
    private const val YEARS_WEIGHT = 0.2
    private const val TITLE_WEIGHT = 0.2
    private const val NICE_TO_HAVE_WEIGHT = 0.5
    private const val NEUTRAL = 0.6
    private const val NEUTRAL_HIGH = 0.9
    private const val GOOD_TITLE_FIT = 0.5
    private const val SENIOR_YEARS = 4
    private const val SENIORITY_PENALTY = 0.25
    private const val MIN_SCORE = 5
    private const val MAX_SCORE = 97
    private const val MAX_JOB_SKILLS = 20
    private const val MAX_YEARS = 20
    private const val MAX_ROLES = 4
    private const val MAX_ITEMS = 5
    private const val MAX_TITLE_LENGTH = 80
    private const val MAX_TITLE_WORDS = 8
}
