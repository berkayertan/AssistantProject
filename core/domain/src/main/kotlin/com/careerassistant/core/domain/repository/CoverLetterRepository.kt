package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.CoverLetter
import kotlinx.coroutines.flow.Flow

interface CoverLetterRepository {
    /** Most recently edited first. */
    fun observeCoverLetters(): Flow<List<CoverLetter>>

    fun observeCoverLetter(id: Long): Flow<CoverLetter?>

    /** Inserts when [CoverLetter.id] is 0, otherwise updates. Returns the id. */
    suspend fun saveCoverLetter(letter: CoverLetter): Long

    suspend fun deleteCoverLetter(id: Long)
}
