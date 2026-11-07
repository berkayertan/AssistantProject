package com.careerassistant.core.testing.repository

import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.core.domain.repository.ApplicationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant

/** In-memory [ApplicationRepository] that orders like the real one (most recently updated first). */
class FakeApplicationRepository(
    initial: List<JobApplication> = emptyList(),
    private val now: () -> Instant = { Instant.parse("2026-11-05T10:00:00Z") },
) : ApplicationRepository {

    val applications = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    /** When set, every write throws it, to exercise error handling. */
    var failWrites: Exception? = null

    override fun observeApplications(): Flow<List<JobApplication>> =
        applications.map { list -> list.sortedWith(compareByDescending<JobApplication> { it.updatedAt }.thenByDescending { it.id }) }

    override fun observeApplication(id: Long): Flow<JobApplication?> =
        applications.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun saveApplication(id: Long?, details: ApplicationDetails): Long {
        failWrites?.let { throw it }
        val existing = id?.let { wanted -> applications.value.firstOrNull { it.id == wanted } }
        val time = now()
        return if (existing == null) {
            val created = JobApplication(id = nextId++, details = details, createdAt = time, updatedAt = time)
            applications.update { it + created }
            created.id
        } else {
            applications.update { list ->
                list.map { if (it.id == existing.id) it.copy(details = details, updatedAt = time) else it }
            }
            existing.id
        }
    }

    override suspend fun deleteApplication(id: Long) {
        failWrites?.let { throw it }
        applications.update { list -> list.filterNot { it.id == id } }
    }
}
