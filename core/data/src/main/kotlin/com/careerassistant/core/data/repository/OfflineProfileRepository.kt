package com.careerassistant.core.data.repository

import com.careerassistant.core.data.mapper.toDomain
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.data.mapper.toProfileEntity
import com.careerassistant.core.database.dao.UserProfileDao
import com.careerassistant.core.database.transaction.TransactionRunner
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

/** Room is the single source of truth for the profile; the UI observes it directly. */
internal class OfflineProfileRepository @Inject constructor(
    private val dao: UserProfileDao,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : ProfileRepository {

    override fun observeProfile(): Flow<UserProfile> =
        dao.observeProfile().map { it?.toDomain() ?: UserProfile.Empty }

    override suspend fun savePersonalInfo(info: PersonalInfo) {
        dao.upsertProfile(info.toEntity(updatedAt = clock.instant()))
    }

    override suspend fun saveExperience(experience: WorkExperience) = withProfile {
        dao.upsertExperience(experience.toProfileEntity())
    }

    override suspend fun deleteExperience(id: Long) = dao.deleteExperience(id)

    override suspend fun saveEducation(education: Education) = withProfile {
        dao.upsertEducation(education.toProfileEntity())
    }

    override suspend fun deleteEducation(id: Long) = dao.deleteEducation(id)

    override suspend fun saveSkill(skill: Skill) = withProfile {
        dao.upsertSkill(skill.toProfileEntity())
    }

    override suspend fun deleteSkill(id: Long) = dao.deleteSkill(id)

    /**
     * Child rows reference the profile row through a foreign key, so make sure it
     * exists (it may not, if the user adds a skill before entering their name).
     */
    private suspend fun withProfile(block: suspend () -> Unit) = transaction {
        if (!dao.profileExists()) dao.upsertProfile(PersonalInfo().toEntity(updatedAt = clock.instant()))
        block()
    }
}
