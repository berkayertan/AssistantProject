package com.careerassistant.core.domain.cv

import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.model.UserProfile

/** The role a CV is measured against when no job posting is given. */
object TargetRole {
    const val DEFAULT = "Software Engineer"

    /** First preferred position, else the profile headline, else the CV's most recent job title. */
    fun resolve(profile: UserProfile, resume: Resume): String {
        val info = profile.personalInfo
        return info.preferredPositions.firstOrNull { it.isNotBlank() }
            ?: info.headline.takeIf { it.isNotBlank() }
            ?: resume.content.experiences.firstOrNull()?.title?.takeIf { it.isNotBlank() }
            ?: DEFAULT
    }
}
