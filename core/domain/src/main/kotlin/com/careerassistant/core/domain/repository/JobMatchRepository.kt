package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.JobMatch
import kotlinx.coroutines.flow.Flow

/** Saved job postings and the result of matching a CV against each. */
interface JobMatchRepository {
    /** Most recent first. */
    fun observeMatches(): Flow<List<JobMatch>>

    fun observeMatch(id: Long): Flow<JobMatch?>

    /** Stores the posting and its match result together; returns the match id. */
    suspend fun saveMatch(match: JobMatch): Long

    /** The newest match made for a stored posting, if any. */
    suspend fun findMatchForJob(jobDescriptionId: Long): JobMatch?

    /** Deletes the match and the job posting it was made for. */
    suspend fun deleteMatch(id: Long)
}
