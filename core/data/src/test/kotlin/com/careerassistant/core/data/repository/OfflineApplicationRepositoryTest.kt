package com.careerassistant.core.data.repository

import app.cash.turbine.test
import com.careerassistant.core.data.PassThroughTransactionRunner
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.database.dao.JobApplicationDao
import com.careerassistant.core.database.entity.JobApplicationEntity
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class OfflineApplicationRepositoryTest {

    private val created = Instant.parse("2026-10-01T09:00:00Z")
    private val now = Instant.parse("2026-11-05T10:00:00Z")
    private val dao = mockk<JobApplicationDao>(relaxUnitFun = true)
    private val repository = OfflineApplicationRepository(dao, PassThroughTransactionRunner, Clock.fixed(now, ZoneOffset.UTC))

    private val details = ApplicationDetails(company = "Acme", position = "Android Lead", status = ApplicationStatus.Applied)

    @Test
    fun `new application is inserted with both timestamps set to now`() = runTest {
        val row = slot<JobApplicationEntity>()
        coEvery { dao.upsertApplication(capture(row)) } returns 42L

        val id = repository.saveApplication(id = null, details = details)

        assertEquals(42L, id)
        assertEquals(0L, row.captured.id)
        assertEquals(now, row.captured.createdAt)
        assertEquals(now, row.captured.updatedAt)
    }

    @Test
    fun `update keeps creation time and job link, bumps updatedAt`() = runTest {
        val existing = details.toEntity(id = 7, createdAt = created, updatedAt = created, jobDescriptionId = 3)
        coEvery { dao.getApplication(7) } returns existing
        val row = slot<JobApplicationEntity>()
        // Room's upsert returns -1 when it updates an existing row.
        coEvery { dao.upsertApplication(capture(row)) } returns -1L

        val id = repository.saveApplication(id = 7, details = details.copy(status = ApplicationStatus.Offer))

        assertEquals(7L, id)
        assertEquals(created, row.captured.createdAt)
        assertEquals(now, row.captured.updatedAt)
        assertEquals(3L, row.captured.jobDescriptionId)
        assertEquals("Offer", row.captured.status)
    }

    @Test
    fun `saving with an id that no longer exists creates a new application`() = runTest {
        coEvery { dao.getApplication(99) } returns null
        val row = slot<JobApplicationEntity>()
        coEvery { dao.upsertApplication(capture(row)) } returns 100L

        assertEquals(100L, repository.saveApplication(id = 99, details = details))
        assertEquals(0L, row.captured.id)
    }

    @Test
    fun `rows are mapped to domain applications`() = runTest {
        every { dao.observeApplications() } returns flowOf(listOf(details.toEntity(id = 1, createdAt = created, updatedAt = now)))

        repository.observeApplications().test {
            val app = awaitItem().single()
            assertEquals(1L, app.id)
            assertEquals(details, app.details)
            awaitComplete()
        }
    }

    @Test
    fun `delete goes straight to the dao`() = runTest {
        repository.deleteApplication(5)
        coVerify { dao.deleteApplication(5) }
    }
}
