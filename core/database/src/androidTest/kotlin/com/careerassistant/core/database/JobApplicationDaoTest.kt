package com.careerassistant.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class JobApplicationDaoTest : DatabaseTest() {

    private val dao get() = db.jobApplicationDao()

    @Test
    fun applicationsAreOrderedByLastUpdate() = runTest {
        dao.upsertApplications(
            listOf(
                application("Old", updatedAt = T0 - Duration.ofDays(3)),
                application("Newest", updatedAt = T0),
                application("Middle", updatedAt = T0 - Duration.ofDays(1)),
            ),
        )
        assertEquals(listOf("Newest", "Middle", "Old"), dao.observeApplications().first().map { it.company })
    }

    @Test
    fun observersSeeInsertUpdateAndDelete() = runTest {
        dao.observeApplications().test {
            assertTrue(awaitItem().isEmpty())

            val id = dao.upsertApplication(application("Acme"))
            assertEquals("Applied", awaitItem().single().status)

            dao.upsertApplication(application("Acme", status = "Offer").copy(id = id))
            assertEquals("Offer", awaitItem().single().status)

            dao.deleteApplication(id)
            assertTrue(awaitItem().isEmpty())
        }
        assertNull(dao.getApplication(1))
    }

    @Test
    fun deleteAllClearsTheTable() = runTest {
        dao.upsertApplications(listOf(application("A"), application("B")))
        dao.deleteAll()
        assertTrue(dao.observeApplications().first().isEmpty())
    }
}
