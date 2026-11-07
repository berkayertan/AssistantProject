@file:UseSerializers(InstantSerializer::class, LocalDateSerializer::class)

package com.careerassistant.core.database.entity

import com.careerassistant.core.database.converter.InstantSerializer
import com.careerassistant.core.database.converter.LocalDateSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

/** A CV imported from a PDF, with the fields extracted from it (filled in Phase 3). */
@Serializable
@Entity(tableName = "resumes")
data class ResumeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "source_file_name") val sourceFileName: String?,
    @ColumnInfo(name = "raw_text") val rawText: String,
    @ColumnInfo(name = "full_name") val fullName: String,
    val email: String,
    val phone: String,
    val summary: String,
    val projects: List<String>,
    val certifications: List<String>,
    val languages: List<String>,
    @ColumnInfo(name = "is_primary") val isPrimary: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant,
)
