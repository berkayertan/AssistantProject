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
import java.time.LocalDate

@Serializable
@Entity(
    tableName = "job_applications",
    foreignKeys = [
        ForeignKey(JobDescriptionEntity::class, ["id"], ["job_description_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("status"), Index("updated_at"), Index("created_at"), Index("job_description_id")],
)
data class JobApplicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val company: String,
    val position: String,
    val location: String,
    @ColumnInfo(name = "job_url") val jobUrl: String,
    /** Name of the pipeline status; mapped to the domain enum in the data layer. */
    val status: String,
    @ColumnInfo(name = "applied_date") val appliedDate: LocalDate?,
    @ColumnInfo(name = "interview_date") val interviewDate: LocalDate?,
    val notes: String,
    @ColumnInfo(name = "job_description_id") val jobDescriptionId: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant,
)
