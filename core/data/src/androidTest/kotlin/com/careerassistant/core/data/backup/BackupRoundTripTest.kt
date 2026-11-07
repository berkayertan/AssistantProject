package com.careerassistant.core.data.backup

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.careerassistant.core.database.CareerDatabase
import com.careerassistant.core.database.entity.InterviewMessageEntity
import com.careerassistant.core.database.entity.InterviewSessionEntity
import com.careerassistant.core.database.entity.JobDescriptionEntity
import com.careerassistant.core.database.entity.JobMatchEntity
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.transaction.TransactionRunner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** A backup of a real (in-memory) database restores to exactly the same rows, links included. */
@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, CareerDatabase::class.java).build()
    private val now = Instant.parse("2026-11-06T10:00:00Z")
    private val repository = OfflineBackupRepository(
        context = context,
        dao = db.backupDao(),
        transaction = object : TransactionRunner {
            override suspend fun <R> invoke(block: suspend () -> R): R = block()
        },
        clock = Clock.fixed(now, ZoneOffset.UTC),
        ioDispatcher = Dispatchers.IO,
    )

    @After
    fun close() = db.close()

    @Test
    fun exportedDataRestoresIdentically() = runTest {
        db.userProfileDao().upsertProfile(
            UserProfileEntity(fullName = "Ayşe", headline = "Android", email = "", phone = "", location = "", summary = "Özet",
                preferredPositions = listOf("Senior"), careerGoals = "", updatedAt = now),
        )
        val resumeId = db.resumeDao().upsertResume(
            ResumeEntity(title = "CV", sourceFileName = null, rawText = "text", fullName = "Ayşe", email = "", phone = "",
                summary = "", projects = emptyList(), certifications = emptyList(), languages = listOf("Türkçe"),
                isPrimary = true, createdAt = now, updatedAt = now),
        )
        db.resumeDao().insertSkills(listOf(SkillEntity(profileId = null, resumeId = resumeId, name = "Kotlin", level = null)))
        val jobId = db.jobDescriptionDao().upsertJobDescription(
            JobDescriptionEntity(title = "Android", company = "Acme", location = "", description = "Kotlin", sourceUrl = null, createdAt = now),
        )
        db.jobMatchDao().upsertMatch(
            JobMatchEntity(jobDescriptionId = jobId, resumeId = resumeId, matchScore = 80, matchingSkills = listOf("Kotlin"),
                missingSkills = emptyList(), relevantExperience = emptyList(), missingQualifications = emptyList(),
                recommendedImprovements = emptyList(), interviewTopics = emptyList(), explanation = "Good", createdAt = now, source = "DemoAi"),
        )
        val sessionId = db.interviewDao().upsertSession(
            InterviewSessionEntity(interviewType = "Behavioral", difficulty = "Senior", jobDescriptionId = jobId,
                startedAt = now, completedAt = null, overallScore = null),
        )
        db.interviewDao().insertMessage(
            InterviewMessageEntity(sessionId = sessionId, role = "Question", content = "Soru?", score = null,
                strengths = emptyList(), weaknesses = emptyList(), improvedAnswer = null, createdAt = now),
        )

        val before = repository.snapshot()
        val text = repository.encode(before)
        repository.replaceAll(BackupFile(schemaVersion = CareerDatabase.VERSION, exportedAt = ""))
        assertEquals(0, repository.snapshot().resumes.size)

        repository.replaceAll(checkNotNull(repository.parse(text)))
        val after = repository.snapshot()

        assertEquals(before.copy(exportedAt = ""), after.copy(exportedAt = ""))
        // The CV, the job match and the interview; the skill belongs to the CV, not the profile.
        assertEquals(3, after.itemCount)
    }

    @Test
    fun otherFilesAreNotBackups() {
        assertNull(repository.parse("""{"name": "something else"}"""))
        assertNull(repository.parse("not json"))
    }
}
