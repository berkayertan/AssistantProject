package com.careerassistant.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.careerassistant.core.database.entity.WorkExperienceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class UserProfileDaoTest : DatabaseTest() {

    private val dao get() = db.userProfileDao()

    @Test
    fun profileIsObservedWithItsDetailsAndConvertedColumns() = runTest {
        assertNull(dao.observeProfile().first())

        dao.upsertProfile(profile())
        dao.upsertExperience(profileExperience("Android Developer", start = LocalDate.of(2022, 3, 1)))
        dao.upsertSkill(profileSkill("Kotlin"))

        dao.observeProfile().test {
            val loaded = awaitItem()!!
            assertEquals("Deniz Kaya", loaded.profile.fullName)
            // List and date converters round-trip.
            assertEquals(listOf("Android Lead", "Mobile Engineer"), loaded.profile.preferredPositions)
            assertEquals(LocalDate.of(2022, 3, 1), loaded.experiences.single().startDate)
            assertEquals("Kotlin", loaded.skills.single().name)
        }
    }

    @Test
    fun upsertUpdatesExistingRows() = runTest {
        dao.upsertProfile(profile())
        val id = dao.upsertExperience(profileExperience("Developer"))
        dao.upsertExperience(profileExperience("Senior Developer").copy(id = id))

        val experiences = dao.observeProfile().first()!!.experiences
        assertEquals(listOf("Senior Developer"), experiences.map { it.title })
    }

    @Test
    fun deletingTheProfileCascadesToItsEntries() = runTest {
        dao.upsertProfile(profile())
        dao.upsertExperience(profileExperience("Developer"))
        dao.upsertSkill(profileSkill("Kotlin"))
        assertTrue(dao.profileExists())

        dao.deleteProfile()

        assertFalse(dao.profileExists())
        dao.upsertProfile(profile())
        val reloaded = dao.observeProfile().first()!!
        assertTrue(reloaded.experiences.isEmpty())
        assertTrue(reloaded.skills.isEmpty())
    }

    @Test
    fun profileDeleteOnlyTouchesProfileOwnedEntries() = runTest {
        dao.upsertProfile(profile())
        val resumeId = db.resumeDao().upsertResume(resume())
        val resumeEntryId = dao.upsertExperience(
            WorkExperienceEntity(
                profileId = null, resumeId = resumeId, title = "From CV", company = "Acme", location = "",
                startDate = null, endDate = null, isCurrent = false, description = "",
            ),
        )

        // The profile-scoped delete must not remove an entry extracted from a resume.
        dao.deleteExperience(resumeEntryId)

        assertEquals(listOf("From CV"), db.resumeDao().observeResume(resumeId).first()!!.experiences.map { it.title })
    }

    @Test(expected = android.database.sqlite.SQLiteConstraintException::class)
    fun entriesCannotReferenceAMissingProfile() = runTest {
        dao.upsertExperience(profileExperience("Orphan"))
    }
}
