package com.careerassistant.core.network.ai

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** The proxy client against a local HTTP server: wire format and error mapping. */
class ProxyAiProviderTest {

    private val server = MockWebServer()
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var provider: ProxyAiProvider

    private val request = AiCompletionRequest(
        task = AiTask.JobMatch,
        systemPrompt = "You are a recruiter.",
        userPrompt = "<data>{}</data>",
        payload = JsonObject(emptyMap()),
        maxOutputTokens = 900,
    )

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder().readTimeout(500, TimeUnit.MILLISECONDS).build()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        provider = ProxyAiProvider(retrofit)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(code: Int, body: String = "", vararg headers: Pair<String, String>) {
        server.enqueue(
            MockResponse.Builder().code(code).body(body).apply { headers.forEach { (k, v) -> addHeader(k, v) } }.build(),
        )
    }

    private suspend fun failure(): AiProviderException =
        runCatching { provider.complete(request) }.exceptionOrNull() as AiProviderException

    @Test
    fun `posts the task and prompts, without the structured payload, and returns the content`() = runTest {
        respond(200, """{"content": "{\"match_score\": 70}", "model": "some-model", "usage": {}}""")

        assertEquals("""{"match_score": 70}""", provider.complete(request))

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/v1/ai/complete", recorded.url.encodedPath)
        val body = json.parseToJsonElement(recorded.body!!.utf8()).jsonObject
        assertEquals("job_match", body["task"]!!.jsonPrimitive.content)
        assertEquals("You are a recruiter.", body["system"]!!.jsonPrimitive.content)
        assertEquals("<data>{}</data>", body["prompt"]!!.jsonPrimitive.content)
        assertEquals(900, body["max_tokens"]!!.jsonPrimitive.int)
        assertFalse("payload" in body)
    }

    @Test
    fun `HTTP errors map to failure kinds`() = runTest {
        respond(429, "{}", "Retry-After" to "7")
        failure().let {
            assertEquals(AiProviderException.Kind.RateLimited, it.kind)
            assertEquals(7L, it.retryAfterSeconds)
        }
        respond(503)
        assertEquals(AiProviderException.Kind.Server, failure().kind)
        respond(504)
        assertEquals(AiProviderException.Kind.Timeout, failure().kind)
        respond(401)
        assertEquals(AiProviderException.Kind.Rejected, failure().kind)
        respond(413)
        assertEquals(AiProviderException.Kind.Rejected, failure().kind)
    }

    @Test
    fun `an unexpected or empty envelope is malformed`() = runTest {
        respond(200, """{"text": "wrong field"}""")
        assertEquals(AiProviderException.Kind.MalformedResponse, failure().kind)
        respond(200, """{"content": "  "}""")
        assertEquals(AiProviderException.Kind.MalformedResponse, failure().kind)
    }

    @Test
    fun `a slow proxy times out`() = runTest {
        server.enqueue(MockResponse.Builder().code(200).body("""{"content": "late"}""").headersDelay(2, TimeUnit.SECONDS).build())
        assertEquals(AiProviderException.Kind.Timeout, failure().kind)
    }

    @Test
    fun `an unreachable proxy is a network failure`() = runTest {
        server.close()
        assertEquals(AiProviderException.Kind.Network, failure().kind)
    }
}
