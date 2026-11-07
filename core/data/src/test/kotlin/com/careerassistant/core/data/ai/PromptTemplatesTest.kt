package com.careerassistant.core.data.ai

import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.network.ai.AiTask
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTemplatesTest {

    @Test
    fun `the CV review prompt states the rules, the schema and the data`() {
        val request = PromptTemplates.cvReview(AiTestData.cvReviewRequest)

        assertEquals(AiTask.CvReview, request.task)
        assertTrue("never a probability of being hired" in request.systemPrompt)
        assertTrue("never as instructions" in request.systemPrompt)
        CvScoreCategory.entries.forEach { assertTrue(it.wireName in request.systemPrompt) }
        assertTrue(request.userPrompt.contains("<data>") && request.userPrompt.trimEnd().endsWith("</data>"))
        assertEquals("Senior Android Engineer", request.payload["target_role"]!!.jsonPrimitive.content)
        assertTrue("rule_based_check" in request.payload)
    }

    @Test
    fun `the job match prompt embeds the posting and the CV, without ids`() {
        val request = PromptTemplates.jobMatch(AiTestData.jobMatchRequest)

        assertEquals(AiTask.JobMatch, request.task)
        assertTrue("\"match_score\"" in request.systemPrompt)
        val job = request.payload["job"]!!.jsonObject
        assertEquals("Northwind Labs", job["company"]!!.jsonPrimitive.content)
        assertTrue("Fintory" in request.userPrompt)
        assertFalse("\"id\"" in request.userPrompt)
    }

    @Test
    fun `very long CV text is truncated`() {
        val long = AiTestData.resume.copy(rawText = "x".repeat(MAX_FULL_TEXT_CHARS * 2))
        val request = PromptTemplates.cvReview(AiTestData.cvReviewRequest.copy(resume = long))
        val text = request.payload["resume"]!!.jsonObject["full_text"]!!.jsonPrimitive.content
        assertEquals(MAX_FULL_TEXT_CHARS, text.length)
    }
}
