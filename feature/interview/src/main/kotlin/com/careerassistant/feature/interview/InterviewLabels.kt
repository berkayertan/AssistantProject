package com.careerassistant.feature.interview

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewType

@get:StringRes
internal val InterviewType.labelRes: Int
    get() = when (this) {
        InterviewType.AndroidDeveloper -> R.string.feature_interview_type_android
        InterviewType.KotlinDeveloper -> R.string.feature_interview_type_kotlin
        InterviewType.JavaDeveloper -> R.string.feature_interview_type_java
        InterviewType.GeneralSoftwareEngineer -> R.string.feature_interview_type_general
        InterviewType.Behavioral -> R.string.feature_interview_type_behavioral
    }

@get:StringRes
internal val InterviewType.descriptionRes: Int
    get() = when (this) {
        InterviewType.AndroidDeveloper -> R.string.feature_interview_type_android_description
        InterviewType.KotlinDeveloper -> R.string.feature_interview_type_kotlin_description
        InterviewType.JavaDeveloper -> R.string.feature_interview_type_java_description
        InterviewType.GeneralSoftwareEngineer -> R.string.feature_interview_type_general_description
        InterviewType.Behavioral -> R.string.feature_interview_type_behavioral_description
    }

internal val InterviewType.icon: ImageVector
    get() = when (this) {
        InterviewType.AndroidDeveloper -> CareerIcons.Jobs
        InterviewType.KotlinDeveloper -> CareerIcons.Skill
        InterviewType.JavaDeveloper -> CareerIcons.Skill
        InterviewType.GeneralSoftwareEngineer -> CareerIcons.Insight
        InterviewType.Behavioral -> CareerIcons.Profile
    }

@get:StringRes
internal val InterviewDifficulty.labelRes: Int
    get() = when (this) {
        InterviewDifficulty.Junior -> R.string.feature_interview_level_junior
        InterviewDifficulty.MidLevel -> R.string.feature_interview_level_mid
        InterviewDifficulty.Senior -> R.string.feature_interview_level_senior
    }
