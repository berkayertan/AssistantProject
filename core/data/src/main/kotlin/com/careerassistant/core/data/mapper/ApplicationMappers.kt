package com.careerassistant.core.data.mapper

import com.careerassistant.core.database.entity.JobApplicationEntity
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.JobApplication
import java.time.Instant

internal fun JobApplicationEntity.toDomain() = JobApplication(
    id = id,
    details = ApplicationDetails(
        company = company,
        position = position,
        location = location,
        jobUrl = jobUrl,
        status = status.toApplicationStatus(),
        appliedDate = appliedDate,
        interviewDate = interviewDate,
        notes = notes,
        jobDescriptionId = jobDescriptionId,
    ),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

/** Builds the row for [details]; [id] 0 inserts a new application. */
internal fun ApplicationDetails.toEntity(
    id: Long,
    createdAt: Instant,
    updatedAt: Instant,
    jobDescriptionId: Long? = this.jobDescriptionId,
) = JobApplicationEntity(
    id = id,
    company = company,
    position = position,
    location = location,
    jobUrl = jobUrl,
    status = status.name,
    appliedDate = appliedDate,
    interviewDate = interviewDate,
    notes = notes,
    jobDescriptionId = jobDescriptionId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

/** Statuses are stored by name; an unknown value falls back to the first stage. */
internal fun String.toApplicationStatus(): ApplicationStatus =
    ApplicationStatus.entries.firstOrNull { it.name == this } ?: ApplicationStatus.Interested
