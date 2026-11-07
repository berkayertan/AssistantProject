package com.careerassistant.core.network.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * The backend proxy's contract. The proxy adds the provider credentials, picks the model
 * and enforces quotas; the app never talks to an AI vendor directly. A reference
 * implementation for local development lives in `tools/ai-proxy`.
 */
internal interface AiProxyApi {
    @POST("v1/ai/complete")
    suspend fun complete(@Body body: ProxyCompletionRequest): ProxyCompletionResponse
}

@Serializable
internal data class ProxyCompletionRequest(
    val task: String,
    val system: String,
    val prompt: String,
    @SerialName("max_tokens") val maxTokens: Int,
)

@Serializable
internal data class ProxyCompletionResponse(
    /** The model's text answer. */
    val content: String,
    val model: String? = null,
)
