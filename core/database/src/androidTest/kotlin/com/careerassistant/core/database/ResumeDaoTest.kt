package com.careerassistant.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.careerassistant.core.database.entity.CvAnalysisEntity
import com.careerassistant.core.database.entity.SkillEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class ResumeDaoTest : DatabaseTest() {

    private val dao get() = db.resumeDao()

    private fun analysis(resumeId: Long, score: Int, minutesAgo: Long) = CvAnalysisEntity(
        resumeId = resumeId,
        overallScore = score,
        categoryScoresJson = "[]",
        targetRole = "Android Developer",
        matchedKeywords = listOf("Kotlin"),
        missingKeywords = emptyList(),
        findingsJson = "[]",
        source = "OnDevice",
        createdAt = T0 - Duration.ofMinutes(minutesAgo),
    )

    @Test
    fun overviewsListPrimaryFirstWithTheLatestScore() = runTest {
        val older = dao.upsertResume(resume().copy(title = "Older", updatedAt = T0 - Duration.ofDays(1)))
        val primary = dao.upsertResume(resume().copy(title = "Primary", updatedAt = T0 - Duration.ofDays(5)))
        dao.setPrimary(primary)
        dao.insertAnalysis(analysis(older, score = 55, minutesAgo = 60))
        dao.insertAnalysis(analysis(older, score = 71, minutesAgo = 1))

        val rows = dao.observeResumeOverviews().first()

        assertEquals(listOf("Primary", "Older"), rows.map { it.resume.title })
        assertNull(rows[0].latestScore)
        assertEquals(71, rows[1].latestScore)
        assertEquals(71, dao.observeLatestAnalysis(older).first()!!.overallScore)
    }

    @Test
    fun replacingEntriesOnlyTouchesThatResume() = runTest {
        val a = dao.upsertResume(resume())
        val b = dao.upsertResume(resume())
        dao.insertSkills(listOf(skill(a, "Kotlin"), skill(b, "Java")))

        dao.deleteSkills(a)
        dao.insertSkills(listOf(skill(a, "Compose")))

        assertEquals(listOf("Compose"), dao.observeResume(a).first()!!.skills.map { it.name })
        assertEquals(listOf("Java"), dao.observeResume(b).first()!!.skills.map { it.name })
    }

    @Test
    fun deletingAResumeRemovesItsAnalysesAndEntries() = runTest {
        val id = dao.upsertResume(resume())
        dao.insertSkills(listOf(skill(id, "Kotlin")))
        dao.insertAnalysis(analysis(id, score = 80, minutesAgo = 0))

        dao.deleteResume(id)

        assertNull(dao.observeLatestAnalysis(id).first())
        assertTrue(dao.observeResumeOverviews().first().isEmpty())
    }

    private fun skill(resumeId: Long, name: String) = SkillEntity(profileId = null, resumeId = resumeId, name = name, level = null)
}
