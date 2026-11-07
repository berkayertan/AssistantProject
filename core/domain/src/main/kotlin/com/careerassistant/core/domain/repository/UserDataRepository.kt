package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.JobPosting

/** Lifecycle of everything the app stores on the device. */
interface UserDataRepository {
    /**
     * On first launch, fills the database with a realistic sample profile and
     * applications so the app can be explored right away. Does nothing afterwards.
     */
    suspend fun seedSampleDataIfFirstLaunch()

    /** Deletes the profile, applications and every other stored record. */
    suspend fun deleteAllUserData()

    /** Text of a realistic sample CV, so the CV features can be tried without a PDF. */
    fun sampleCvText(): String

    /** A realistic sample job posting, so job matching can be tried without finding one. */
    fun sampleJobPosting(): JobPosting
}
