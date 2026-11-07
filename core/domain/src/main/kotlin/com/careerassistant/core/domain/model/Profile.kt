package com.careerassistant.core.domain.model

import java.time.LocalDate

/** The user's career profile. The AI uses it as context for every analysis. */
data class UserProfile(
    val personalInfo: PersonalInfo,
    val experiences: List<WorkExperience>,
    val education: List<Education>,
    val skills: List<Skill>,
) {
    /** 0-100: share of [CompletionCheck]s that pass. */
    val completion: Int
        get() = CompletionCheck.entries.count { it.isMet(this) } * 100 / CompletionCheck.entries.size

    /** Sections still empty, in the order the user is asked to fill them in. */
    val missingSections: List<CompletionCheck>
        get() = CompletionCheck.entries.filterNot { it.isMet(this) }

    fun toSummary() = UserSummary(
        fullName = personalInfo.fullName,
        headline = personalInfo.headline,
        location = personalInfo.location,
        profileCompletion = completion,
    )

    companion object {
        val Empty = UserProfile(PersonalInfo(), emptyList(), emptyList(), emptyList())
    }
}

data class PersonalInfo(
    val fullName: String = "",
    val headline: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val summary: String = "",
    val preferredPositions: List<String> = emptyList(),
    val careerGoals: String = "",
)

data class WorkExperience(
    val id: Long = 0,
    val title: String = "",
    val company: String = "",
    val location: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val isCurrent: Boolean = false,
    val description: String = "",
) {
    companion object {
        /** Current roles first, then the most recently started. */
        val MostRecentFirst: Comparator<WorkExperience> =
            compareByDescending<WorkExperience> { it.isCurrent }
                .thenByDescending { it.endDate ?: LocalDate.MAX }
                .thenByDescending { it.startDate ?: LocalDate.MIN }
    }
}

data class Education(
    val id: Long = 0,
    val institution: String = "",
    val degree: String = "",
    val fieldOfStudy: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val description: String = "",
) {
    companion object {
        val MostRecentFirst: Comparator<Education> =
            compareByDescending<Education> { it.endDate ?: LocalDate.MAX }
                .thenByDescending { it.startDate ?: LocalDate.MIN }
    }
}

data class Skill(
    val id: Long = 0,
    val name: String = "",
    val level: SkillLevel? = null,
)

enum class SkillLevel {
    Beginner,
    Intermediate,
    Advanced,
    Expert,
}

/** The profile sections that count towards [UserProfile.completion]. */
enum class CompletionCheck(val isMet: (UserProfile) -> Boolean) {
    Name({ it.personalInfo.fullName.isNotBlank() }),
    Headline({ it.personalInfo.headline.isNotBlank() }),
    Contact({ it.personalInfo.email.isNotBlank() || it.personalInfo.phone.isNotBlank() }),
    Location({ it.personalInfo.location.isNotBlank() }),
    Summary({ it.personalInfo.summary.isNotBlank() }),
    Experience({ it.experiences.isNotEmpty() }),
    Education({ it.education.isNotEmpty() }),
    Skills({ it.skills.size >= MIN_SKILLS }),
    PreferredPositions({ it.personalInfo.preferredPositions.isNotEmpty() }),
    CareerGoals({ it.personalInfo.careerGoals.isNotBlank() }),
}

/** A profile lists at least this many skills before the section counts as complete. */
const val MIN_SKILLS = 3
