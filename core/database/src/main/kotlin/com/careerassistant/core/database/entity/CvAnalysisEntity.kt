@file:UseSerializers(InstantSerializer::class, LocalDateSerializer::class)

package com.careerassistant.core.database.entity

import com.careerassistant.core.database.converter.InstantSerializer
import com.careerassistant.core.database.converter.LocalDateSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

/**
 * A stored review of a resume (added in schema version 2; AI summary and strengths in 3). Category scores and findings
 * are JSON written by the data layer, so new finding types need no schema change.
 */
@Serializable
@Entity(
    tableName = "cv_analyses",
    foreignKeys = [
        ForeignKey(ResumeEntity::class, ["id"], ["resume_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("resume_id"), Index("created_at")],
)
data class CvAnalysisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "resume_id") val resumeId: Long,
    @ColumnInfo(name = "overall_score") val overallScore: Int,
    @ColumnInfo(name = "category_scores_json") val categoryScoresJson: String,
    @ColumnInfo(name = "target_role") val targetRole: String,
    @ColumnInfo(name = "matched_keywords") val matchedKeywords: List<String>,
    @ColumnInfo(name = "missing_keywords") val missingKeywords: List<String>,
    @ColumnInfo(name = "findings_json") val findingsJson: String,
    /** Name of the analysis source (on-device rules, AI, or the demo AI). */
    val source: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    /** The AI's overall verdict (added in version 3). */
    val summary: String? = null,
    /** What the AI found the CV does well, as a JSON array (added in version 3). */
    @ColumnInfo(defaultValue = "[]") val strengths: List<String> = emptyList(),
)
