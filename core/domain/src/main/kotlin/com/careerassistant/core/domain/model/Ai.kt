package com.careerassistant.core.domain.model

/** Which AI backend produces reviews. Chosen at build time; see the README's "AI integration". */
enum class AiMode {
    /** A built-in provider generates realistic but simulated results. No network, no API key. */
    Demo,

    /** Requests go through the backend proxy, which holds the provider credentials. */
    Live,
}

/** Why an AI request failed, in terms the UI can explain and act on. */
enum class AiError {
    /** No connection to the AI service. Retrying later may help. */
    Network,

    /** The service took too long to answer. */
    Timeout,

    /** Too many requests in a short time. */
    RateLimited,

    /** The service is down or returned a server error. */
    ServiceUnavailable,

    /** The model's answer could not be understood, even after asking again. */
    InvalidResponse,

    /** The request was refused (e.g. not allowed, too large or unsupported). Retrying won't help. */
    Rejected,
    ;

    /** Errors worth retrying automatically. */
    val isRecoverable: Boolean
        get() = this != Rejected
}

/** Thrown by [com.careerassistant.core.domain.repository.AiRepository] when a request fails. */
class AiException(
    val error: AiError,
    message: String? = null,
    cause: Throwable? = null,
    /** How long the service asked to wait before trying again, if it said. */
    val retryAfterMillis: Long? = null,
) : Exception(message ?: error.name, cause)
