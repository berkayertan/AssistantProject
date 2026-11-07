package com.careerassistant.core.data.repository

import com.careerassistant.core.data.PassThroughTransactionRunner
import com.careerassistant.core.database.dao.CoverLetterDao
import com.careerassistant.core.database.dao.InterviewDao
import com.careerassistant.core.database.dao.JobApplicationDao
import com.careerassistant.core.database.dao.JobDescriptionDao
import com.careerassistant.core.database.dao.ResumeDao
import com.careerassistant.core.database.dao.UserProfileDao
import com.careerassistant.core.database.entity.JobApplicationEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class OfflineUserDataRepositoryTest {

    private val now = Instant.parse("2026-11-05T10:00:00Z")
    private val profileDao = mockk<UserProfileDao>(relaxed = true)
    private val applicationDao = mockk<JobApplicationDao>(relaxed = true)
    private val resumeDao = mockk<ResumeDao>(relaxed = true)
    private val jobDescriptionDao = mockk<JobDescriptionDao>(relaxed = true)
    private val interviewDao = mockk<InterviewDao>(relaxed = true)
    private val coverLetterDao = mockk<CoverLetterDao>(relaxed = true)

    private val repository = OfflineUserDataRepository(
        PassThroughTransactionRunner,
        profileDao,
        applicationDao,
        resumeDao,
        jobDescriptionDao,
        interviewDao,
        coverLetterDao,
        Clock.fixed(now, ZoneOffset.UTC),
    )

    @Test
    fun `first launch seeds a profile and applications dated in the past`() = runTest {
        coEvery { profileDao.profileExists() } returns false
        val profile = slot<UserProfileEntity>()
        coEvery { profileDao.upsertProfile(capture(profile)) } returns Unit
        val applications = slot<List<JobApplicationEntity>>()
        coEvery { applicationDao.upsertApplications(capture(applications)) } returns Unit

        repository.seedSampleDataIfFirstLaunch()

        assertTrue(profile.captured.fullName.isNotBlank())
        assertTrue(applications.captured.isNotEmpty())
        assertTrue(applications.captured.all { it.id == 0L && it.createdAt <= now })
        // Every pipeline stage is represented so the tracker and charts have something to show.
        assertEquals(6, applications.captured.map { it.status }.distinct().size)
        coVerify { profileDao.upsertExperiences(match { it.isNotEmpty() }) }
        coVerify { profileDao.upsertSkills(match { it.isNotEmpty() }) }
    }

    @Test
    fun `later launches leave the data alone`() = runTest {
        coEvery { profileDao.profileExists() } returns true

        repository.seedSampleDataIfFirstLaunch()

        coVerify(exactly = 0) { profileDao.upsertProfile(any()) }
        coVerify(exactly = 0) { applicationDao.upsertApplications(any()) }
    }

    @Test
    fun `deleting all data leaves an empty profile so sample data is not seeded again`() = runTest {
        val profile = slot<UserProfileEntity>()
        coEvery { profileDao.upsertProfile(capture(profile)) } returns Unit

        repository.deleteAllUserData()

        coVerifyOrder {
            applicationDao.deleteAll()
            profileDao.deleteProfile()
            profileDao.upsertProfile(any())
        }
        coVerify { resumeDao.deleteAll() }
        coVerify { jobDescriptionDao.deleteAll() }
        coVerify { interviewDao.deleteAll() }
        coVerify { coverLetterDao.deleteAll() }
        assertEquals("", profile.captured.fullName)
    }
}
