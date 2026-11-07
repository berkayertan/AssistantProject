package com.careerassistant.core.testing.repository

import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [ProfileRepository]. Ids are assigned on insert like Room would. */
class FakeProfileRepository(initial: UserProfile = UserProfile.Empty) : ProfileRepository {

    val profile = MutableStateFlow(initial)
    private var nextId = 1_000L

    /** When set, every write throws it, to exercise error handling. */
    var failWrites: Exception? = null

    override fun observeProfile(): Flow<UserProfile> = profile

    override suspend fun savePersonalInfo(info: PersonalInfo) = write {
        profile.update { it.copy(personalInfo = info) }
    }

    override suspend fun saveExperience(experience: WorkExperience) = write {
        profile.update { it.copy(experiences = it.experiences.upsert(experience, { e -> e.id }) { e -> e.copy(id = nextId++) }) }
    }

    override suspend fun deleteExperience(id: Long) = write {
        profile.update { p -> p.copy(experiences = p.experiences.filterNot { it.id == id }) }
    }

    override suspend fun saveEducation(education: Education) = write {
        profile.update { it.copy(education = it.education.upsert(education, { e -> e.id }) { e -> e.copy(id = nextId++) }) }
    }

    override suspend fun deleteEducation(id: Long) = write {
        profile.update { p -> p.copy(education = p.education.filterNot { it.id == id }) }
    }

    override suspend fun saveSkill(skill: Skill) = write {
        profile.update { it.copy(skills = it.skills.upsert(skill, { s -> s.id }) { s -> s.copy(id = nextId++) }) }
    }

    override suspend fun deleteSkill(id: Long) = write {
        profile.update { p -> p.copy(skills = p.skills.filterNot { it.id == id }) }
    }

    private inline fun write(block: () -> Unit) {
        failWrites?.let { throw it }
        block()
    }

    private inline fun <T> List<T>.upsert(item: T, id: (T) -> Long, assignId: (T) -> T): List<T> =
        if (id(item) == 0L) this + assignId(item) else map { if (id(it) == id(item)) item else it }
}
