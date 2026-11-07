package com.careerassistant.core.network.ai

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class ProxyAuthInterceptorTest {

    private class MemoryStore : InstallCredentialStore {
        override val installId = "4f9b6a3e-1c2d-4e5f-8a9b-0c1d2e3f4a5b"
        override var token: String? = null
        override var tokenExpiresAt: Instant? = null
    }

    private val server = MockWebServer()
    private val store = MemoryStore()
    private lateinit var client: OkHttpClient

    @Before
    fun setUp() {
        server.start()
        client = OkHttpClient.Builder().addInterceptor(ProxyAuthInterceptor(store)).build()
    }

    @After
    fun tearDown() = server.close()

    private fun registration(token: String) = MockResponse.Builder().code(200)
        .body("""{"token": "$token", "expires_at": "${Instant.now().plus(30, ChronoUnit.DAYS)}"}""").build()

    private fun complete() = client.newCall(
        Request.Builder().url(server.url("/v1/ai/complete")).post("{}".toRequestBody("application/json".toMediaType())).build(),
    ).execute().use { it.code }

    @Test
    fun `registers once, then sends the token with every request`() {
        server.enqueue(registration("t1"))
        server.enqueue(MockResponse.Builder().code(200).body("{}").build())
        server.enqueue(MockResponse.Builder().code(200).body("{}").build())

        assertEquals(200, complete())
        assertEquals(200, complete())

        val register = server.takeRequest()
        assertEquals("/v1/auth/register", register.url.encodedPath)
        assertEquals(true, register.body!!.utf8().contains(store.installId))
        assertEquals("Bearer t1", server.takeRequest().headers["Authorization"])
        assertEquals("Bearer t1", server.takeRequest().headers["Authorization"])
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `a rejected token is replaced and the request repeated once`() {
        store.token = "old"
        store.tokenExpiresAt = Instant.now().plus(1, ChronoUnit.DAYS)
        server.enqueue(MockResponse.Builder().code(401).build())
        server.enqueue(registration("new"))
        server.enqueue(MockResponse.Builder().code(200).body("{}").build())

        assertEquals(200, complete())

        assertEquals("Bearer old", server.takeRequest().headers["Authorization"])
        assertEquals("/v1/auth/register", server.takeRequest().url.encodedPath)
        assertEquals("Bearer new", server.takeRequest().headers["Authorization"])
        assertEquals("new", store.token)
    }

    @Test
    fun `other requests are left alone`() {
        server.enqueue(MockResponse.Builder().code(200).body("ok").build())
        client.newCall(Request.Builder().url(server.url("/health")).build()).execute().close()
        assertNull(server.takeRequest().headers["Authorization"])
    }
}
