package com.careerassistant.core.domain.model

import com.careerassistant.core.testing.testJobMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JobPostingValidatorTest {

    private val longEnough = "x".repeat(JobPostingValidator.MIN_DESCRIPTION_LENGTH)

    @Test
    fun `description is required and bounded`() {
        assertEquals(mapOf(JobPostingField.Description to FieldError.Required), JobPostingValidator.validate(JobPosting(description = "  ")))
        assertEquals(FieldError.TooShort, JobPostingValidator.validate(JobPosting(description = "short"))[JobPostingField.Description])
        assertEquals(
            FieldError.TooLong,
            JobPostingValidator.validate(JobPosting(description = "x".repeat(JobPostingValidator.MAX_DESCRIPTION_LENGTH + 1)))[JobPostingField.Description],
        )
        assertTrue(JobPostingValidator.validate(JobPosting(description = longEnough)).isEmpty())
    }

    @Test
    fun `an optional link must be a web address`() {
        assertTrue(JobPostingValidator.validate(JobPosting(description = longEnough, sourceUrl = "https://jobs.example.com/42")).isEmpty())
        assertEquals(
            FieldError.InvalidUrl,
            JobPostingValidator.validate(JobPosting(description = longEnough, sourceUrl = "jobs page"))[JobPostingField.SourceUrl],
        )
    }

    @Test
    fun `a match converts to its dashboard preview`() {
        val match = testJobMatch(id = 5, score = 64)
        val preview = match.toPreview()
        assertEquals(JobMatchPreview(5, "Senior Android Engineer", "Northwind Labs", "Remote", 64, match.createdAt), preview)
    }
}
