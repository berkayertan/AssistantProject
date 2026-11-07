package com.careerassistant.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.careerassistant.core.database.entity.CoverLetterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CoverLetterDao {

    @Query("SELECT * FROM cover_letters ORDER BY updated_at DESC")
    fun observeCoverLetters(): Flow<List<CoverLetterEntity>>

    @Query("SELECT * FROM cover_letters WHERE id = :id")
    fun observeCoverLetter(id: Long): Flow<CoverLetterEntity?>

    @Upsert
    suspend fun upsertCoverLetter(coverLetter: CoverLetterEntity): Long

    @Query("DELETE FROM cover_letters WHERE id = :id")
    suspend fun deleteCoverLetter(id: Long)

    @Query("DELETE FROM cover_letters")
    suspend fun deleteAll()
}
