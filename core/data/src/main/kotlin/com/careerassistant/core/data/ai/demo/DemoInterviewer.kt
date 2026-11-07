package com.careerassistant.core.data.ai.demo

import com.careerassistant.core.data.ai.AnswerEvaluationPayload
import com.careerassistant.core.data.ai.AnswerEvaluationResponse
import com.careerassistant.core.data.ai.InterviewJobPayload
import com.careerassistant.core.data.ai.InterviewQuestionPayload
import com.careerassistant.core.data.ai.InterviewQuestionResponse
import kotlinx.serialization.json.JsonPrimitive

/**
 * Simulates an interviewer for demo mode, in English or Turkish: asks level-appropriate
 * questions from a curated bank, follows up on what the candidate said, tailors questions
 * to a saved job when given one, and scores answers on observable qualities (depth,
 * relevant terms, examples, results, trade-offs).
 */
internal object DemoInterviewer {

    // ---- Questions -----------------------------------------------------------------------

    fun nextQuestion(input: InterviewQuestionPayload): InterviewQuestionResponse {
        val tr = input.language == TURKISH
        val asked = input.previousTurns.map { it.question.trim().lowercase() }.toSet()
        followUp(input, asked, tr)?.let { return InterviewQuestionResponse(it) }

        input.job?.let { job -> jobQuestion(input, job, asked, tr)?.let { return InterviewQuestionResponse(it) } }

        if (input.previousTurns.isEmpty() && input.track != BEHAVIORAL) {
            input.candidate.recentRoles.firstOrNull()?.let { role ->
                return InterviewQuestionResponse(
                    if (tr) {
                        "Başlamak için bana $role olarak yaptığın işi anlat. Orada çözdüğün en ilginç teknik problem neydi?"
                    } else {
                        "To start, tell me about your work as $role. What is the most interesting technical problem you solved there?"
                    },
                )
            }
        }

        val level = levelLetter(input.level)
        val fresh = DemoQuestionBank.all.filter { question -> question.texts().none { it.lowercase() in asked } }
        val candidates = fresh.filter { it.track == input.track && level in it.levels }
            .ifEmpty { fresh.filter { it.track == input.track } }
            .ifEmpty { fresh }
        if (candidates.isEmpty()) return InterviewQuestionResponse(if (tr) CLOSING_QUESTION_TR else CLOSING_QUESTION)
        // Deterministic but varied: depends on the candidate and on how the interview went so far.
        val seed = input.candidate.headline.hashCode() + input.previousTurns.sumOf { it.answer.length } + input.questionNumber
        val question = candidates[Math.floorMod(seed, candidates.size)]
        return InterviewQuestionResponse(if (tr) question.turkish()?.text ?: question.text else question.text)
    }

    /**
     * For a job-tailored interview: an opener about the role, then its interview topics and
     * missing skills, before falling back to the general bank.
     */
    private fun jobQuestion(input: InterviewQuestionPayload, job: InterviewJobPayload, asked: Set<String>, tr: Boolean): String? {
        val parts = listOf(job.title, job.company).filter { it.isNotBlank() }
        val candidates = buildList {
            if (input.previousTurns.isEmpty()) {
                add(
                    if (tr) {
                        "${parts.joinToString(" · ").ifBlank { "Bu" }} pozisyonuna hazırlanalım. Seni bu rol için güçlü bir aday yapan ne, ilk aylarında nelere odaklanırdın?"
                    } else {
                        "Let's prepare for the ${parts.joinToString(" at ").ifBlank { "this" }} position. What makes you a strong fit for it, and what would you focus on in your first months?"
                    },
                )
            }
            job.interviewTopics.forEach { topic ->
                val subject = topic.substringBefore(':').trimEnd('.')
                add(
                    if (tr) {
                        "Bu rolde şu konu önemli olacak: $subject. Bunu gerçek bir projede nasıl ele aldığını anlatır mısın?"
                    } else {
                        "This role will involve ${subject.replaceFirstChar { it.lowercase() }}. Walk me through how you have handled that in a real project."
                    },
                )
            }
            job.missingSkills.take(2).forEach { skill ->
                add(
                    if (tr) {
                        "İlan $skill istiyor ama bu CV'nde görünmüyor. Buna yakın hangi deneyimin var ve nasıl hızla öğrenirdin?"
                    } else {
                        "The posting asks for $skill, which isn't on your CV. What related experience do you have, and how would you get up to speed?"
                    },
                )
            }
        }
        return candidates.firstOrNull { it.lowercase() !in asked }
    }

    /** A natural follow-up on the last answer; never on a follow-up, so depth alternates with new topics. */
    private fun followUp(input: InterviewQuestionPayload, asked: Set<String>, tr: Boolean): String? {
        val last = input.previousTurns.lastOrNull() ?: return null
        if (last.question in FOLLOW_UP_TEXTS) return null
        if (input.questionNumber >= input.totalQuestions) return null
        val candidates = buildList {
            DemoQuestionBank.followUps.forEach { (term, question) ->
                if (word(term).containsMatchIn(last.answer)) {
                    add(if (tr) DemoQuestionBankTurkish.followUps[term] ?: question else question)
                }
            }
            if (input.track == BEHAVIORAL && last.answer.none(Char::isDigit)) add(if (tr) RESULT_FOLLOW_UP_TR else RESULT_FOLLOW_UP)
            if ((last.score ?: 100) < WEAK_SCORE) add(if (tr) EXAMPLE_FOLLOW_UP_TR else EXAMPLE_FOLLOW_UP)
        }
        return candidates.firstOrNull { it.lowercase() !in asked }
    }

    // ---- Evaluation ----------------------------------------------------------------------

    fun evaluate(input: AnswerEvaluationPayload): AnswerEvaluationResponse {
        val tr = input.language == TURKISH
        val answer = input.answer
        val words = answer.split(Regex("\\s+")).count { it.any(Char::isLetterOrDigit) }
        val bank = find(input.question)
        val translation = bank?.turkish()
        val keywords = when {
            bank == null -> GENERIC_KEYWORDS.getValue(if (input.track == BEHAVIORAL) BEHAVIORAL else TECHNICAL)
            // Turkish answers keep English tech terms, so both lists count.
            translation != null -> (translation.keywords + bank.keywords).distinct()
            else -> bank.keywords
        }
        val covered = keywords.filter { prefix(it).containsMatchIn(answer) }
        val hasExample = EXAMPLE.containsMatchIn(answer)
        val hasResult = answer.any(Char::isDigit) || RESULT.containsMatchIn(answer)
        val hasTradeOffs = TRADE_OFF.containsMatchIn(answer)
        val level = levelLetter(input.level)
        val expected = (bank?.keywords?.size ?: keywords.size).coerceAtLeast(1)

        var score = BASE_SCORE
        score += when {
            words < 15 -> -15
            words < 40 -> 0
            words <= 250 -> 15
            else -> 8
        }
        score += (covered.size.toDouble() / expected * KEYWORD_POINTS).toInt().coerceAtMost(KEYWORD_POINTS)
        if (hasExample) score += 10
        if (hasResult) score += 5
        if (hasTradeOffs) score += if (level == 'S') 10 else 5
        if (level == 'S' && !hasTradeOffs) score -= 8
        if (level == 'J') score += 5

        val lang = if (tr) TURKISH else "en"
        val strengths = buildList {
            if (covered.size >= 2) {
                val list = DemoText.joinNatural(covered.take(3), lang)
                add(if (tr) "$list gibi önemli noktalara değiniyor." else "Covers key points such as $list.")
            }
            if (hasExample) add(if (tr) "Cevabı kendi deneyimine dayandırıyor." else "Grounds the answer in your own experience.")
            if (hasResult) add(if (tr) "Somut bir sonuçtan bahsediyor." else "Mentions a concrete outcome.")
            if (hasTradeOffs) add(if (tr) "Tek bir doğru cevap yerine ödünleşimleri tartışıyor." else "Discusses trade-offs instead of a single right answer.")
            if (words in 40..250) add(if (tr) "Uzunluğu iyi: dağılmadan yeterince ayrıntılı." else "Good length: detailed without rambling.")
        }.ifEmpty { listOf(if (tr) "Soruyu doğrudan cevapladın." else "You answered the question directly.") }

        val missing = (translation?.keywords ?: bank?.keywords ?: keywords).filterNot { it in covered }.take(3)
        val weaknesses = buildList {
            if (words < 40) add(if (tr) "Çok kısa: sadece ne yaptığını değil, nasıl ve neden yaptığını da anlat." else "Too brief: expand with how and why, not just what.")
            if (words > 250) add(if (tr) "Oldukça uzun: ana fikirle başla ve ayrıntıları kısalt." else "Quite long: lead with the main point and trim details.")
            if (missing.isNotEmpty() && covered.size < expected / 2) {
                val list = DemoText.joinNatural(missing, lang)
                add(if (tr) "$list konularına da değinebilirsin." else "Could also cover $list.")
            }
            if (!hasExample) add(if (tr) "Üzerinde çalıştığın bir projeden somut bir örnek ekle." else "Add a concrete example from a project you worked on.")
            if (input.track == BEHAVIORAL && !hasResult) add(if (tr) "Sonucu, mümkünse ölçülebilir şekilde söyleyerek bitir." else "Close with the result, ideally measurable.")
            if (level == 'S' && !hasTradeOffs) add(if (tr) "Senior seviyede, seçimlerinin arkasındaki ödünleşimleri açıkla." else "At senior level, explain the trade-offs behind your choices.")
        }.ifEmpty { listOf(if (tr) "Bir somut ayrıntı daha eklersen daha da güçlü olur." else "Could be even stronger with one more specific detail.") }

        val improved = when {
            tr && translation != null -> translation.sample
            bank != null && !tr -> bank.sample
            input.track == BEHAVIORAL -> if (tr) GENERIC_BEHAVIORAL_ANSWER_TR else GENERIC_BEHAVIORAL_ANSWER
            else -> if (tr) GENERIC_TECHNICAL_ANSWER_TR else GENERIC_TECHNICAL_ANSWER
        }
        return AnswerEvaluationResponse(
            score = JsonPrimitive(score.coerceIn(MIN_SCORE, MAX_SCORE)),
            strengths = strengths.take(3),
            weaknesses = weaknesses.take(3),
            improvedAnswer = improved,
        )
    }

    // ---- Helpers -------------------------------------------------------------------------

    private fun DemoQuestionBank.Question.turkish() = DemoQuestionBankTurkish.questions[text]

    private fun DemoQuestionBank.Question.texts() = listOfNotNull(text, turkish()?.text)

    /** A bank question by its English or Turkish wording. */
    private fun find(text: String): DemoQuestionBank.Question? {
        val wanted = text.trim()
        return DemoQuestionBank.all.firstOrNull { question -> question.texts().any { it.equals(wanted, ignoreCase = true) } }
    }

    private fun levelLetter(level: String) = when (level) {
        "junior" -> 'J'
        "senior" -> 'S'
        else -> 'M'
    }

    /**
     * Word-start matching that also works for Turkish letters: `\b` and plain IGNORE_CASE
     * only understand ASCII on the JVM.
     */
    private fun prefix(term: String) = Regex("(?<![\\p{L}\\p{N}])${Regex.escape(term)}", UNICODE_IGNORE_CASE)

    private fun word(term: String) = prefix(term)

    // Kotlin adds UNICODE_CASE to IGNORE_CASE on the JVM, so "Öğrendim" matches "öğren".
    private val UNICODE_IGNORE_CASE = setOf(RegexOption.IGNORE_CASE)

    private const val TURKISH = "tr"
    private const val BEHAVIORAL = "behavioral"
    private const val TECHNICAL = "technical"
    private const val WEAK_SCORE = 50
    private const val BASE_SCORE = 35
    private const val KEYWORD_POINTS = 25
    private const val MIN_SCORE = 10
    private const val MAX_SCORE = 96

    private const val CLOSING_QUESTION = "Is there anything about your experience we haven't covered that you think is important for this role?"
    private const val CLOSING_QUESTION_TR = "Deneyiminde bu rol için önemli olduğunu düşündüğün ama henüz konuşmadığımız bir şey var mı?"
    private const val RESULT_FOLLOW_UP = "What was the measurable result of that, and what would you do differently next time?"
    private const val RESULT_FOLLOW_UP_TR = "Bunun ölçülebilir sonucu neydi ve bir dahaki sefere neyi farklı yapardın?"
    private const val EXAMPLE_FOLLOW_UP = "Let's dig into that a bit more. Can you give a concrete example from your own work?"
    private const val EXAMPLE_FOLLOW_UP_TR = "Bunu biraz daha açalım. Kendi işinden somut bir örnek verebilir misin?"

    private val FOLLOW_UP_TEXTS: Set<String> by lazy {
        DemoQuestionBank.followUps.values.toSet() + DemoQuestionBankTurkish.followUps.values +
            setOf(RESULT_FOLLOW_UP, RESULT_FOLLOW_UP_TR, EXAMPLE_FOLLOW_UP, EXAMPLE_FOLLOW_UP_TR)
    }

    private val EXAMPLE = Regex(
        "for example|for instance|in my (last|previous|current)|at my|at \\[|on (a|my|our) (project|team)|we (built|used|had|moved|decided)|" +
            "I (built|led|used|implemented|designed|worked|fixed|wrote|introduced)|" +
            "örneğin|mesela|önceki (işimde|ekibimde|projemde)|mevcut (işimde|rolümde)|projemde|ekibimde|" +
            "geliştirdim|yönettim|kullandım|tasarladım|düzelttim|yazdım|uyguladım|taşıdım|kurdum|liderlik ettim",
        UNICODE_IGNORE_CASE,
    )
    private val RESULT = Regex(
        "result|outcome|reduced|improved|increased|decreased|shipped|launched|saved|" +
            "sonuç|azalt|artır|iyileştir|düşür|yayınla|kazandır|hızlandır",
        UNICODE_IGNORE_CASE,
    )
    private val TRADE_OFF = Regex(
        "trade-?off|downside|on the other hand|however|instead of|at the cost|depends on|cons\\b|" +
            "ödünleşim|dezavantaj|öte yandan|ancak|fakat|yerine|bağlıdır|maliyet",
        UNICODE_IGNORE_CASE,
    )

    private val GENERIC_KEYWORDS = mapOf(
        TECHNICAL to listOf("because", "example", "test", "performance", "design", "team", "users", "çünkü", "örnek", "performans", "tasarım", "ekip", "kullanıcı"),
        BEHAVIORAL to listOf("situation", "I", "team", "result", "learned", "decided", "durum", "ekip", "sonuç", "öğren", "karar"),
    )

    private const val GENERIC_TECHNICAL_ANSWER =
        "I'd start with a one-sentence answer, then explain how it works and why. For example, in [your project] I [what you did], " +
            "which [result]. I chose that approach because [reason], and the trade-off was [downside], which we handled by [mitigation]."
    private const val GENERIC_TECHNICAL_ANSWER_TR =
        "Önce tek cümlelik bir cevapla başlar, sonra nasıl çalıştığını ve nedenini açıklardım. Örneğin [proje] üzerinde [ne yaptığın]; " +
            "bunun sonucunda [sonuç]. Bu yaklaşımı [neden] seçtim; ödünleşimi [dezavantaj] idi ve bunu [önlem] ile yönettik."
    private const val GENERIC_BEHAVIORAL_ANSWER =
        "In [situation], my task was [goal]. I [specific actions you took, in first person], and involved [people] by [how]. " +
            "As a result, [measurable outcome]. Looking back, I learned [lesson] and now I [what you do differently]."
    private const val GENERIC_BEHAVIORAL_ANSWER_TR =
        "[Durum] sırasında görevim [hedef] idi. [Kendi yaptığın somut adımlar] yaptım ve [kişileri] [nasıl] sürece dahil ettim. " +
            "Sonuç olarak [ölçülebilir sonuç]. Geriye dönüp baktığımda [ders] öğrendim; artık [farklı yaptığın şey]."
}
