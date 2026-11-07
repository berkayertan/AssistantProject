package com.careerassistant.core.database

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Guards the schema history. Every version from 1 up must migrate to [CareerDatabase.VERSION]
 * with the registered migrations, end up matching the exported schema exactly, and keep data.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        CareerDatabase::class.java,
    )

    @Test
    fun everyVersionMigratesToTheCurrentSchema() {
        for (version in 1..CareerDatabase.VERSION) {
            val name = "migration-test-v$version"
            helper.createDatabase(name, version).close()
            helper.runMigrationsAndValidate(name, CareerDatabase.VERSION, true, *DatabaseMigrations.ALL)
        }
    }

    @Test
    fun version1DataSurvivesTheUpgradeAndGainsAnalyses() = runTest {
        val name = "migration-test-data"
        helper.createDatabase(name, 1).apply {
            insert(
                "resumes",
                SQLiteDatabase.CONFLICT_FAIL,
                ContentValues().apply {
                    put("id", 7L)
                    put("title", "My CV")
                    put("raw_text", "text")
                    put("full_name", "Deniz Kaya")
                    put("email", "")
                    put("phone", "")
                    put("summary", "")
                    put("projects", "[]")
                    put("certifications", "[]")
                    put("languages", "[]")
                    put("is_primary", 1)
                    put("created_at", 0L)
                    put("updated_at", 0L)
                },
            )
            close()
        }
        helper.runMigrationsAndValidate(name, CareerDatabase.VERSION, true, *DatabaseMigrations.ALL).close()

        val db = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            CareerDatabase::class.java,
            name,
        ).addMigrations(*DatabaseMigrations.ALL).build()
        try {
            val overview = db.resumeDao().observeResumeOverviews().first().single()
            assertEquals("Deniz Kaya", overview.resume.fullName)
            assertNull(overview.latestScore)
        } finally {
            db.close()
        }
    }

    @Test
    fun version2AnalysesAndMatchesGainTheVersion3Columns() = runTest {
        val name = "migration-test-v2-data"
        helper.createDatabase(name, 2).apply {
            insert("resumes", SQLiteDatabase.CONFLICT_FAIL, resumeRow(id = 1L))
            insert(
                "cv_analyses",
                SQLiteDatabase.CONFLICT_FAIL,
                ContentValues().apply {
                    put("id", 5L)
                    put("resume_id", 1L)
                    put("overall_score", 72)
                    put("category_scores_json", "[]")
                    put("target_role", "Android Engineer")
                    put("matched_keywords", "[]")
                    put("missing_keywords", "[]")
                    put("findings_json", "[]")
                    put("source", "OnDevice")
                    put("created_at", 0L)
                },
            )
            insert(
                "job_descriptions",
                SQLiteDatabase.CONFLICT_FAIL,
                ContentValues().apply {
                    put("id", 3L)
                    put("title", "Android Engineer")
                    put("company", "Acme")
                    put("location", "")
                    put("description", "Kotlin")
                    put("created_at", 0L)
                },
            )
            insert(
                "job_matches",
                SQLiteDatabase.CONFLICT_FAIL,
                ContentValues().apply {
                    put("id", 4L)
                    put("job_description_id", 3L)
                    put("resume_id", 1L)
                    put("match_score", 80)
                    listOf(
                        "matching_skills", "missing_skills", "relevant_experience",
                        "missing_qualifications", "recommended_improvements", "interview_topics",
                    ).forEach { put(it, "[]") }
                    put("explanation", "Good fit")
                    put("created_at", 0L)
                },
            )
            close()
        }
        helper.runMigrationsAndValidate(name, CareerDatabase.VERSION, true, *DatabaseMigrations.ALL).close()

        val db = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            CareerDatabase::class.java,
            name,
        ).addMigrations(*DatabaseMigrations.ALL).build()
        try {
            val analysis = db.resumeDao().observeLatestAnalysis(1L).first()!!
            assertNull(analysis.summary)
            assertEquals(emptyList<String>(), analysis.strengths)
            val match = db.jobMatchDao().observeMatch(4L).first()!!
            assertEquals("Ai", match.match.source)
            assertEquals("Good fit", match.match.explanation)
        } finally {
            db.close()
        }
    }

    private fun resumeRow(id: Long) = ContentValues().apply {
        put("id", id)
        put("title", "My CV")
        put("raw_text", "text")
        put("full_name", "Deniz Kaya")
        put("email", "")
        put("phone", "")
        put("summary", "")
        put("projects", "[]")
        put("certifications", "[]")
        put("languages", "[]")
        put("is_primary", 1)
        put("created_at", 0L)
        put("updated_at", 0L)
    }
}
