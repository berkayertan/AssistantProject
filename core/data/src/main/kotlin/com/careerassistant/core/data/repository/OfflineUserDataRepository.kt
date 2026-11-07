package com.careerassistant.core.data.repository

import com.careerassistant.core.data.demo.DemoContent
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.data.mapper.toProfileEntity
import com.careerassistant.core.database.dao.CoverLetterDao
import com.careerassistant.core.database.dao.InterviewDao
import com.careerassistant.core.database.dao.JobApplicationDao
import com.careerassistant.core.database.dao.JobDescriptionDao
import com.careerassistant.core.database.dao.ResumeDao
import com.careerassistant.core.database.dao.UserProfileDao
import com.careerassistant.core.database.transaction.TransactionRunner
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.repository.UserDataRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

internal class OfflineUserDataRepository @Inject constructor(
    private val transaction: TransactionRunner,
    private val profileDao: UserProfileDao,
    private val applicationDao: JobApplicationDao,
    private val resumeDao: ResumeDao,
    private val jobDescriptionDao: JobDescriptionDao,
    private val interviewDao: InterviewDao,
    private val coverLetterDao: CoverLetterDao,
    private val clock: Clock,
) : UserDataRepository {

    /**
     * The profile row doubles as the "already launched" marker: it is created here and
     * never removed for good (deleting all data leaves an empty profile behind). The
     * check and the inserts share one transaction, so the sample data lands at most once.
     */
    override suspend fun seedSampleDataIfFirstLaunch() = transaction {
        if (profileDao.profileExists()) return@transaction
        val now = clock.instant()
        val today = LocalDate.now(clock)
        val profile = DemoContent.profile
        profileDao.upsertProfile(profile.personalInfo.toEntity(updatedAt = now))
        profileDao.upsertExperiences(profile.experiences.map { it.toProfileEntity() })
        profileDao.upsertEducationList(profile.education.map { it.toProfileEntity() })
        profileDao.upsertSkills(profile.skills.map { it.toProfileEntity() })
        applicationDao.upsertApplications(
            DemoContent.applications(today).map { sample ->
                val createdAt = now.minus(sample.age)
                sample.details.toEntity(id = 0, createdAt = createdAt, updatedAt = createdAt)
            },
        )
    }

    override suspend fun deleteAllUserData() = transaction {
        applicationDao.deleteAll()
        coverLetterDao.deleteAll()
        interviewDao.deleteAll()
        jobDescriptionDao.deleteAll()
        resumeDao.deleteAll()
        profileDao.deleteProfile()
        // Keep an empty profile so the sample data is not seeded again on next launch.
        profileDao.upsertProfile(PersonalInfo().toEntity(updatedAt = clock.instant()))
    }

    override fun sampleCvText(): String = DemoContent.sampleCvText

    override fun sampleJobPosting(): JobPosting = DemoContent.sampleJobPosting
}
