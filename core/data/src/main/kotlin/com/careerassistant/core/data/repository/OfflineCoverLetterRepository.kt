package com.careerassistant.core.data.repository

import com.careerassistant.core.data.mapper.toDomain
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.database.dao.CoverLetterDao
import com.careerassistant.core.domain.model.CoverLetter
import com.careerassistant.core.domain.repository.CoverLetterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class OfflineCoverLetterRepository @Inject constructor(
    private val dao: CoverLetterDao,
) : CoverLetterRepository {

    override fun observeCoverLetters(): Flow<List<CoverLetter>> =
        dao.observeCoverLetters().map { rows -> rows.map { it.toDomain() } }

    override fun observeCoverLetter(id: Long): Flow<CoverLetter?> =
        dao.observeCoverLetter(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun saveCoverLetter(letter: CoverLetter): Long {
        val id = dao.upsertCoverLetter(letter.toEntity())
        // @Upsert returns -1 when it updated an existing row.
        return if (id == -1L) letter.id else id
    }

    override suspend fun deleteCoverLetter(id: Long) = dao.deleteCoverLetter(id)
}
