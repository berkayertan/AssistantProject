package com.careerassistant.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RelationsAndForeignKeysTest : DatabaseTest() {

    @Test
    fun deletingAJobDescriptionRemovesItsMatchesAndUnlinksApplications() = runTest {
        val jobId = db.jobDescriptionDao().upsertJobDescription(jobDescription())
        db.jobMatchDao().upsertMatch(match(jobId, resumeId = null))
        val appId = db.jobApplicationDao().upsertApplication(application("Acme", jobDescriptionId = jobId))

        assertEquals("Android Engineer", db.jobMatchDao().observeRecentMatches(10).first().single().jobDescription.title)

        db.jobDescriptionDao().deleteJobDescription(jobId)

        assertTrue(db.jobMatchDao().observeRecentMatches(10).first().isEmpty())
        val application = db.jobApplicationDao().getApplication(appId)!!
        assertNull(application.jobDescriptionId)
    }

    @Test
    fun deletingAResumeKeepsMatchesButClearsTheLink() = runTest {
        val jobId = db.jobDescriptionDao().upsertJobDescription(jobDescription())
        val resumeId = db.resumeDao().upsertResume(resume())
        db.jobMatchDao().upsertMatch(match(jobId, resumeId))

        db.resumeDao().deleteResume(resumeId)

        assertNull(db.jobMatchDao().observeRecentMatches(10).first().single().match.resumeId)
    }

    @Test
    fun matchesListNewestFirstWithTheirSourceAndCanBeFetchedById() = runTest {
        val jobId = db.jobDescriptionDao().upsertJobDescription(jobDescription())
        val older = db.jobMatchDao().upsertMatch(match(jobId, resumeId = null))
        val newer = db.jobMatchDao().upsertMatch(match(jobId, resumeId = null).copy(createdAt = T0.plusSeconds(60), source = "DemoAi"))

        val listed = db.jobMatchDao().observeMatches().first()
        assertEquals(listOf(newer, older), listed.map { it.match.id })
        assertEquals("DemoAi", listed.first().match.source)
        assertEquals("Ai", listed.last().match.source)
        assertEquals(jobId, db.jobMatchDao().getMatch(older)!!.jobDescriptionId)
        assertNull(db.jobMatchDao().getMatch(999))
    }

    @Test
    fun setPrimaryLeavesExactlyOnePrimaryResume() = runTest {
        val first = db.resumeDao().upsertResume(resume())
        val second = db.resumeDao().upsertResume(resume())

        db.resumeDao().setPrimary(first)
        db.resumeDao().setPrimary(second)

        assertEquals(second, db.resumeDao().observePrimaryResume().first()!!.resume.id)
        assertEquals(1, db.resumeDao().observeResumes().first().count { it.isPrimary })
    }
}
