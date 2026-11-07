package com.careerassistant.core.data.repository

import app.cash.turbine.test
import com.careerassistant.core.data.PassThroughTransactionRunner
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.data.mapper.toJobDescriptionEntity
import com.careerassistant.core.database.dao.JobDescriptionDao
import com.careerassistant.core.database.dao.JobMatchDao
import com.careerassistant.core.database.entity.JobDescriptionEntity
import com.careerassistant.core.database.entity.JobMatchEntity
import com.careerassistant.core.database.model.JobMatchWithJobDescription
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.testing.testJobMatch
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineJobMatchRepositoryTest {

    private val descriptions = mockk<JobDescriptionDao>(relaxed = true)
    private val matches = mockk<JobMatchDao>(relaxed = true)
    private val repository = OfflineJobMatchRepository(descriptions, matches, PassThroughTransactionRunner)
    private val match = testJobMatch(id = 0)

    @Test
    fun `a match round-trips through its rows`() = runTest {
        val row = JobMatchWithJobDescription(match.toEntity(jobDescriptionId = 4).copy(id = 9), match.toJobDescriptionEntity().copy(id = 4))
        every { matches.observeMatches() } returns flowOf(listOf(row))

        repository.observeMatches().test {
            assertEquals(listOf(match.copy(id = 9, jobDescriptionId = 4)), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `saving stores the posting first and links the match to it`() = runTest {
        val description = slot<JobDescriptionEntity>()
        val entity = slot<JobMatchEntity>()
        coEvery { descriptions.upsertJobDescription(capture(description)) } returns 4L
        coEvery { matches.upsertMatch(capture(entity)) } returns 9L

        val id = repository.saveMatch(match.copy(id = 77))

        assertEquals(9L, id)
        assertEquals("Northwind Labs", description.captured.company)
        assertEquals(0L, description.captured.id)
        assertEquals(4L, entity.captured.jobDescriptionId)
        // Always a new row, never an overwrite of an existing match.
        assertEquals(0L, entity.captured.id)
        assertEquals(AnalysisSource.DemoAi.name, entity.captured.source)
    }

    @Test
    fun `deleting a match deletes its posting, and unknown ids are ignored`() = runTest {
        coEvery { matches.getMatch(9) } returns match.toEntity(jobDescriptionId = 4).copy(id = 9)
        coEvery { matches.getMatch(10) } returns null

        repository.deleteMatch(9)
        repository.deleteMatch(10)

        coVerify(exactly = 1) { descriptions.deleteJobDescription(4) }
    }

    @Test
    fun `rows written before the source column default to AI`() = runTest {
        val legacy = match.toEntity(jobDescriptionId = 4).copy(id = 1, source = "Something new")
        every { matches.observeMatch(1) } returns flowOf(JobMatchWithJobDescription(legacy, match.toJobDescriptionEntity().copy(id = 4)))

        repository.observeMatch(1).test {
            assertEquals(AnalysisSource.Ai, awaitItem()!!.source)
            awaitComplete()
        }
    }
}
