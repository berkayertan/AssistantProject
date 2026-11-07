package com.careerassistant.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.careerassistant.core.database.entity.EducationEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.database.model.ProfileWithDetails
import kotlinx.coroutines.flow.Flow

/** The user's own profile and the experience, education and skill rows attached to it. */
@Dao
interface UserProfileDao {

    @Transaction
    @Query("SELECT * FROM user_profile WHERE id = :id")
    fun observeProfile(id: Long = UserProfileEntity.SINGLE_PROFILE_ID): Flow<ProfileWithDetails?>

    @Query("SELECT EXISTS(SELECT 1 FROM user_profile WHERE id = :id)")
    suspend fun profileExists(id: Long = UserProfileEntity.SINGLE_PROFILE_ID): Boolean

    @Upsert
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Upsert
    suspend fun upsertExperience(experience: WorkExperienceEntity): Long

    @Upsert
    suspend fun upsertExperiences(experiences: List<WorkExperienceEntity>)

    @Query("DELETE FROM work_experiences WHERE id = :id AND profile_id IS NOT NULL")
    suspend fun deleteExperience(id: Long)

    @Upsert
    suspend fun upsertEducation(education: EducationEntity): Long

    @Upsert
    suspend fun upsertEducationList(education: List<EducationEntity>)

    @Query("DELETE FROM education WHERE id = :id AND profile_id IS NOT NULL")
    suspend fun deleteEducation(id: Long)

    @Upsert
    suspend fun upsertSkill(skill: SkillEntity): Long

    @Upsert
    suspend fun upsertSkills(skills: List<SkillEntity>)

    @Query("DELETE FROM skills WHERE id = :id AND profile_id IS NOT NULL")
    suspend fun deleteSkill(id: Long)

    /** Removes the profile row; its experience, education and skills cascade with it. */
    @Query("DELETE FROM user_profile WHERE id = :id")
    suspend fun deleteProfile(id: Long = UserProfileEntity.SINGLE_PROFILE_ID)
}
