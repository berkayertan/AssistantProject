package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationField
import com.careerassistant.core.domain.model.ApplicationFilter
import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.ApplicationValidator
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.core.domain.model.upcomingInterviews
import com.careerassistant.core.domain.repository.ApplicationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** What the tracker screen shows for a given filter. */
data class ApplicationTracker(
    /** Statistics over all applications, independent of the filter. */
    val stats: ApplicationStats,
    val nextInterview: JobApplication?,
    val filtered: List<JobApplication>,
    val hasAnyApplications: Boolean,
)

class ObserveApplicationTrackerUseCase @Inject constructor(
    private val repository: ApplicationRepository,
    private val clock: Clock,
) {
    /** Re-filters in memory when [filter] changes, without re-querying the database. */
    operator fun invoke(filter: Flow<ApplicationFilter>): Flow<ApplicationTracker> =
        combine(repository.observeApplications(), filter) { applications, currentFilter ->
            ApplicationTracker(
                stats = ApplicationStats.from(applications, clock),
                nextInterview = applications.upcomingInterviews(LocalDate.now(clock)).firstOrNull(),
                filtered = applications.filter(currentFilter::matches),
                hasAnyApplications = applications.isNotEmpty(),
            )
        }
}

class ObserveApplicationStatsUseCase @Inject constructor(
    private val repository: ApplicationRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<ApplicationStats> =
        repository.observeApplications().map { ApplicationStats.from(it, clock) }
}

class ObserveApplicationUseCase @Inject constructor(
    private val repository: ApplicationRepository,
) {
    operator fun invoke(id: Long): Flow<JobApplication?> = repository.observeApplication(id)
}

/** The application created from a saved job posting, if the user tracks one. */
class ObserveApplicationForJobUseCase @Inject constructor(
    private val repository: ApplicationRepository,
) {
    operator fun invoke(jobDescriptionId: Long): Flow<JobApplication?> =
        repository.observeApplications().map { list -> list.firstOrNull { it.details.jobDescriptionId == jobDescriptionId } }
}

/** Result of [SaveApplicationUseCase]: the stored id, or field errors. */
sealed interface SaveApplicationResult {
    data class Saved(val id: Long) : SaveApplicationResult
    data class Invalid(val errors: Map<ApplicationField, FieldError>) : SaveApplicationResult
}

class SaveApplicationUseCase @Inject constructor(
    private val repository: ApplicationRepository,
) {
    suspend operator fun invoke(id: Long?, details: ApplicationDetails): SaveApplicationResult {
        val errors = ApplicationValidator.validate(details)
        if (errors.isNotEmpty()) return SaveApplicationResult.Invalid(errors)
        val savedId = repository.saveApplication(
            id = id,
            details = details.copy(
                company = details.company.trim(),
                position = details.position.trim(),
                location = details.location.trim(),
                jobUrl = details.jobUrl.trim(),
                notes = details.notes.trim(),
            ),
        )
        return SaveApplicationResult.Saved(savedId)
    }
}

class DeleteApplicationUseCase @Inject constructor(
    private val repository: ApplicationRepository,
) {
    suspend operator fun invoke(id: Long) = repository.deleteApplication(id)
}
