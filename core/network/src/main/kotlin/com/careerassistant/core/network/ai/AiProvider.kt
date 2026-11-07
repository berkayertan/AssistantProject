package com.careerassistant.core.network.ai

import kotlinx.serialization.json.JsonObject

/**
 * A source of model completions. The rest of the app only sees this interface, so the
 * provider (demo, backend proxy, or anything added later) can be swapped in DI without
 * touching repositories or the presentation layer.
 */
interface AiProvider {
    /** True when results are generated locally for demo purposes rather than by a model. */
    val isSimulated: Boolean

    /**
     * Returns the model's raw text answer, which is expected to contain one JSON object.
     * Throws [AiProviderException] for transport or service failures.
     */
    suspend fun complete(request: AiCompletionRequest): String
}

/** The kinds of AI work the app asks for. Sent to the proxy so it can route and rate-limit. */
enum class AiTask(val wireName: String) {
    CvReview("cv_review"),
    JobMatch("job_match"),
    InterviewQuestion("interview_question"),
    InterviewEvaluation("interview_evaluation"),
    CoverLetter("cover_letter"),
}

data class AiCompletionRequest(
    val task: AiTask,
    /** Role, rules and the required JSON shape. */
    val systemPrompt: String,
    /** The data to work on, embedded as JSON. */
    val userPrompt: String,
    /**
     * The same data as [userPrompt], structured. Providers that don't read prompts (the
     * demo provider) work from this; it is not sent over the network.
     */
    val payload: JsonObject,
    val maxOutputTokens: Int,
)

class AiProviderException(
    val kind: Kind,
    message: String,
    /** Seconds the service asked us to wait before retrying, if it said. */
    val retryAfterSeconds: Long? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {
    enum class Kind {
        /** No connection, DNS failure, connection reset. */
        Network,
        Timeout,

        /** HTTP 429. */
        RateLimited,

        /** HTTP 5xx, or a reply the proxy itself couldn't produce. */
        Server,

        /** HTTP 4xx other than 429: the request itself is wrong or not allowed. */
        Rejected,

        /** The proxy answered with something that isn't its documented envelope. */
        MalformedResponse,
    }
}
