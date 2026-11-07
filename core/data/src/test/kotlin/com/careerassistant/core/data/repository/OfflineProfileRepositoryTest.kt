package com.careerassistant.core.data.repository

import app.cash.turbine.test
import com.careerassistant.core.data.PassThroughTransactionRunner
import com.careerassistant.core.database.dao.UserProfileDao
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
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

class OfflineProfileRepositoryTest {

    private val now = Instant.parse("2026-11-05T10:00:00Z")
    private val dao = mockk<UserProfileDao>(relaxed = true)
    private val repository = OfflineProfileRepository(dao, PassThroughTransactionRunner, Clock.fixed(now, ZoneOffset.UTC))

    @Test
    fun `missing profile row is observed as the empty profile`() = runTest {
        every { dao.observeProfile() } returns flowOf(null)
        repository.observeProfile().test {
            assertEquals(UserProfile.Empty, awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `adding experience creates the profile row first when it is missing`() = runTest {
        coEvery { dao.profileExists() } returns false
        val profileRow = slot<UserProfileEntity>()
        coEvery { dao.upsertProfile(capture(profileRow)) } returns Unit
        val experienceRow = slot<WorkExperienceEntity>()
        coEvery { dao.upsertExperience(capture(experienceRow)) } returns 1L

        repository.saveExperience(WorkExperience(title = "Dev", company = "Acme"))

        assertEquals(PersonalInfo().fullName, profileRow.captured.fullName)
        assertEquals(UserProfileEntity.SINGLE_PROFILE_ID, experienceRow.captured.profileId)
    }

    @Test
    fun `existing profile row is not overwritten when adding entries`() = runTest {
        coEvery { dao.profileExists() } returns true

        repository.saveExperience(WorkExperience(title = "Dev", company = "Acme"))

        coVerify(exactly = 0) { dao.upsertProfile(any()) }
        coVerify(exactly = 1) { dao.upsertExperience(any()) }
    }

    @Test
    fun `personal info is stamped with the current time`() = runTest {
        val row = slot<UserProfileEntity>()
        coEvery { dao.upsertProfile(capture(row)) } returns Unit

        repository.savePersonalInfo(PersonalInfo(fullName = "Deniz"))

        assertEquals("Deniz", row.captured.fullName)
        assertEquals(now, row.captured.updatedAt)
    }
}
