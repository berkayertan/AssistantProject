package com.careerassistant.core.network.ai

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** The proxy refused to register this install, e.g. 403 when it was revoked or 429 when rate-limited. */
class ProxyRegistrationException(val code: Int) : IOException("AI proxy registration failed with HTTP $code")

/** Where this install's id and proxy token live; an interface so tests can keep them in memory. */
interface InstallCredentialStore {
    val installId: String
    var token: String?
    var tokenExpiresAt: Instant?
}

/** Install id and token in private SharedPreferences. They identify the install, not the person. */
@Singleton
class SharedPreferencesCredentialStore @Inject constructor(
    @param:ApplicationContext context: Context,
) : InstallCredentialStore {
    private val prefs: SharedPreferences = context.getSharedPreferences("ai_proxy_auth", Context.MODE_PRIVATE)

    override val installId: String
        @Synchronized get() = prefs.getString(KEY_INSTALL_ID, null)
            ?: UUID.randomUUID().toString().also { prefs.edit().putString(KEY_INSTALL_ID, it).apply() }

    override var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_TOKEN, value).apply()

    override var tokenExpiresAt: Instant?
        get() = prefs.getLong(KEY_EXPIRES, 0).takeIf { it > 0 }?.let(Instant::ofEpochMilli)
        set(value) = prefs.edit().putLong(KEY_EXPIRES, value?.toEpochMilli() ?: 0).apply()

    private companion object {
        const val KEY_INSTALL_ID = "install_id"
        const val KEY_TOKEN = "token"
        const val KEY_EXPIRES = "token_expires_at"
    }
}

@Serializable
internal data class RegisterRequest(@SerialName("install_id") val installId: String)

@Serializable
internal data class RegisterResponse(val token: String, @SerialName("expires_at") val expiresAt: String)

/**
 * Adds this install's proxy token to AI requests. Without a valid token it registers first
 * (`POST v1/auth/register`); if the proxy rejects the token (expired, server restarted),
 * it registers once more and repeats the request.
 */
class ProxyAuthInterceptor @Inject constructor(
    private val store: InstallCredentialStore,
) : Interceptor {

    private val json = Json { ignoreUnknownKeys = true }

    /** Registration uses its own client, so it never goes through this interceptor. */
    private val registrationClient by lazy { OkHttpClient() }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!request.url.encodedPath.endsWith(COMPLETE_PATH)) return chain.proceed(request)

        val response = chain.proceed(request.withToken(validToken(request.url, forceNew = false)))
        if (response.code != HTTP_UNAUTHORIZED) return response
        response.close()
        return chain.proceed(request.withToken(validToken(request.url, forceNew = true)))
    }

    @Synchronized
    private fun validToken(url: HttpUrl, forceNew: Boolean): String {
        val current = store.token
        val expires = store.tokenExpiresAt
        if (!forceNew && current != null && expires != null && expires.isAfter(Instant.now().plusSeconds(EXPIRY_MARGIN_SECONDS))) {
            return current
        }
        val registration = register(url)
        store.token = registration.token
        store.tokenExpiresAt = runCatching { Instant.parse(registration.expiresAt) }.getOrNull()
        return registration.token
    }

    private fun register(completeUrl: HttpUrl): RegisterResponse {
        val url = completeUrl.newBuilder().encodedPath(completeUrl.encodedPath.removeSuffix(COMPLETE_PATH) + REGISTER_PATH).build()
        val body = json.encodeToString(RegisterRequest.serializer(), RegisterRequest(store.installId))
            .toRequestBody("application/json".toMediaType())
        registrationClient.newCall(Request.Builder().url(url).post(body).build()).execute().use { response ->
            if (!response.isSuccessful) throw ProxyRegistrationException(response.code)
            val text = response.body.string()
            return try {
                json.decodeFromString(RegisterResponse.serializer(), text)
            } catch (e: kotlinx.serialization.SerializationException) {
                throw IOException("Unexpected registration response", e)
            }
        }
    }

    private fun Request.withToken(token: String) = newBuilder().header("Authorization", "Bearer $token").build()

    private companion object {
        const val COMPLETE_PATH = "v1/ai/complete"
        const val REGISTER_PATH = "v1/auth/register"
        const val HTTP_UNAUTHORIZED = 401
        const val EXPIRY_MARGIN_SECONDS = 60L
    }
}
