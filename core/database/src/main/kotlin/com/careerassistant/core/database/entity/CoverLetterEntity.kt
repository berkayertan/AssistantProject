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

@Serializable
@Entity(
    tableName = "cover_letters",
    foreignKeys = [
        ForeignKey(JobDescriptionEntity::class, ["id"], ["job_description_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("job_description_id"), Index("updated_at")],
)
data class CoverLetterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "job_description_id") val jobDescriptionId: Long?,
    @ColumnInfo(name = "company_name") val companyName: String,
    @ColumnInfo(name = "position_title") val positionTitle: String,
    val tone: String,
    val content: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant,
)
