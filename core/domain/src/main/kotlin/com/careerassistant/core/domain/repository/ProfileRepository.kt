package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import kotlinx.coroutines.flow.Flow

/** The user's profile. Writes are validated by the use cases before they get here. */
interface ProfileRepository {
    /** Emits [UserProfile.Empty] while no profile has been stored. */
    fun observeProfile(): Flow<UserProfile>

    suspend fun savePersonalInfo(info: PersonalInfo)

    /** Inserts when [WorkExperience.id] is 0, otherwise updates. */
    suspend fun saveExperience(experience: WorkExperience)
    suspend fun deleteExperience(id: Long)

    suspend fun saveEducation(education: Education)
    suspend fun deleteEducation(id: Long)

    suspend fun saveSkill(skill: Skill)
    suspend fun deleteSkill(id: Long)
}
