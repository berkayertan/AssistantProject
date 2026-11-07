package com.careerassistant.core.network.ai

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import retrofit2.Retrofit
import java.io.IOException
import java.io.InterruptedIOException
import javax.inject.Inject

/** Sends completions to the backend proxy (see [AiProxyApi]) and maps failures to [AiProviderException]. */
class ProxyAiProvider internal constructor(private val api: AiProxyApi) : AiProvider {

    @Inject
    constructor(retrofit: Retrofit) : this(retrofit.create(AiProxyApi::class.java))

    override val isSimulated: Boolean = false

    override suspend fun complete(request: AiCompletionRequest): String {
        val response = try {
            api.complete(
                ProxyCompletionRequest(
                    task = request.task.wireName,
                    system = request.systemPrompt,
                    prompt = request.userPrompt,
                    maxTokens = request.maxOutputTokens,
                ),
            )
        } catch (e: HttpException) {
            throw e.toProviderException()
        } catch (e: ProxyRegistrationException) {
            val kind = when {
                e.code == HTTP_TOO_MANY_REQUESTS -> AiProviderException.Kind.RateLimited
                e.code >= HTTP_SERVER_ERROR -> AiProviderException.Kind.Server
                else -> AiProviderException.Kind.Rejected
            }
            throw AiProviderException(kind, "AI proxy registration failed", cause = e)
        } catch (e: InterruptedIOException) {
            // SocketTimeoutException and OkHttp's call timeout both land here.
            throw AiProviderException(AiProviderException.Kind.Timeout, "AI proxy timed out", cause = e)
        } catch (e: IOException) {
            throw AiProviderException(AiProviderException.Kind.Network, "AI proxy unreachable", cause = e)
        } catch (e: SerializationException) {
            throw AiProviderException(AiProviderException.Kind.MalformedResponse, "Unexpected AI proxy response", cause = e)
        }
        if (response.content.isBlank()) {
            throw AiProviderException(AiProviderException.Kind.MalformedResponse, "AI proxy returned no content")
        }
        return response.content
    }

    private fun HttpException.toProviderException(): AiProviderException {
        val code = code()
        val kind = when {
            code == HTTP_TOO_MANY_REQUESTS -> AiProviderException.Kind.RateLimited
            code == HTTP_REQUEST_TIMEOUT || code == HTTP_GATEWAY_TIMEOUT -> AiProviderException.Kind.Timeout
            code >= HTTP_SERVER_ERROR -> AiProviderException.Kind.Server
            else -> AiProviderException.Kind.Rejected
        }
        val retryAfter = response()?.headers()?.get("Retry-After")?.trim()?.toLongOrNull()
        return AiProviderException(kind, "AI proxy returned HTTP $code", retryAfterSeconds = retryAfter, cause = this)
    }

    private companion object {
        const val HTTP_REQUEST_TIMEOUT = 408
        const val HTTP_TOO_MANY_REQUESTS = 429
        const val HTTP_SERVER_ERROR = 500
        const val HTTP_GATEWAY_TIMEOUT = 504
    }
}
