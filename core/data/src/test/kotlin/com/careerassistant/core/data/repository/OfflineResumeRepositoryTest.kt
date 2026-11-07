package com.careerassistant.core.data.repository

import com.careerassistant.core.data.PassThroughTransactionRunner
import com.careerassistant.core.database.dao.ResumeDao
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.WorkExperience
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class OfflineResumeRepositoryTest {

    private val created = Instant.parse("2026-11-01T10:00:00Z")
    private val now = Instant.parse("2026-11-06T10:00:00Z")
    private val dao = mockk<ResumeDao>(relaxed = true)
    private val repository = OfflineResumeRepository(dao, PassThroughTransactionRunner, Clock.fixed(now, ZoneOffset.UTC))

    private val content = ResumeContent(fullName = "Ada", experiences = listOf(WorkExperience(title = "Dev", company = "Acme")))

    private fun row(id: Long, isPrimary: Boolean) = ResumeEntity(
        id = id, title = "CV", sourceFileName = null, rawText = "raw", fullName = "", email = "", phone = "",
        summary = "", projects = emptyList(), certifications = emptyList(), languages = emptyList(),
        isPrimary = isPrimary, createdAt = created, updatedAt = created,
    )

    @Test
    fun `the first CV becomes primary and its entries are linked to it`() = runTest {
        coEvery { dao.hasPrimary() } returns false
        val resume = slot<ResumeEntity>()
        coEvery { dao.upsertResume(capture(resume)) } returns 5L
        val experiences = slot<List<WorkExperienceEntity>>()
        coEvery { dao.insertExperiences(capture(experiences)) } returns Unit

        val id = repository.createResume("CV", "cv.pdf", "raw", content)

        assertEquals(5L, id)
        assertTrue(resume.captured.isPrimary)
        assertEquals("Ada", resume.captured.fullName)
        assertEquals(now, resume.captured.createdAt)
        assertEquals(5L, experiences.captured.single().resumeId)
    }

    @Test
    fun `later CVs are not primary`() = runTest {
        coEvery { dao.hasPrimary() } returns true
        val resume = slot<ResumeEntity>()
        coEvery { dao.upsertResume(capture(resume)) } returns 6L

        repository.createResume("CV 2", null, "raw", content)

        assertFalse(resume.captured.isPrimary)
    }

    @Test
    fun `update replaces all entries and keeps creation time and raw text`() = runTest {
        coEvery { dao.getResume(5) } returns row(5, isPrimary = true)
        val resume = slot<ResumeEntity>()
        coEvery { dao.upsertResume(capture(resume)) } returns -1L

        repository.updateResume(5, "Edited", content)

        assertEquals("Edited", resume.captured.title)
        assertEquals(created, resume.captured.createdAt)
        assertEquals(now, resume.captured.updatedAt)
        assertEquals("raw", resume.captured.rawText)
        coVerifyOrder {
            dao.deleteExperiences(5)
            dao.insertExperiences(any())
        }
    }

    @Test
    fun `deleting the primary CV promotes the most recent remaining one`() = runTest {
        coEvery { dao.getResume(5) } returns row(5, isPrimary = true)
        coEvery { dao.mostRecentId() } returns 8L

        repository.deleteResume(5)

        coVerifyOrder {
            dao.deleteResume(5)
            dao.setPrimary(8)
        }
    }

    @Test
    fun `deleting another CV leaves the primary alone`() = runTest {
        coEvery { dao.getResume(6) } returns row(6, isPrimary = false)

        repository.deleteResume(6)

        coVerify(exactly = 0) { dao.setPrimary(any()) }
    }
}
