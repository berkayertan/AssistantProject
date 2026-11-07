package com.careerassistant.core.ui

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.SkillLevel

@get:StringRes
val ApplicationStatus.labelRes: Int
    get() = when (this) {
        ApplicationStatus.Interested -> R.string.core_ui_status_interested
        ApplicationStatus.Applied -> R.string.core_ui_status_applied
        ApplicationStatus.Assessment -> R.string.core_ui_status_assessment
        ApplicationStatus.Interview -> R.string.core_ui_status_interview
        ApplicationStatus.Offer -> R.string.core_ui_status_offer
        ApplicationStatus.Rejected -> R.string.core_ui_status_rejected
    }

val ApplicationStatus.color: Color
    @Composable
    @ReadOnlyComposable
    get() {
        val colors = CareerTheme.extendedColors
        return when (this) {
            ApplicationStatus.Interested -> MaterialTheme.colorScheme.outline
            ApplicationStatus.Applied -> MaterialTheme.colorScheme.primary
            ApplicationStatus.Assessment -> colors.info
            ApplicationStatus.Interview -> colors.warning
            ApplicationStatus.Offer -> colors.success
            ApplicationStatus.Rejected -> MaterialTheme.colorScheme.error
        }
    }

@get:StringRes
val CvScoreCategory.labelRes: Int
    get() = when (this) {
        CvScoreCategory.AtsCompatibility -> R.string.core_ui_category_ats
        CvScoreCategory.Formatting -> R.string.core_ui_category_formatting
        CvScoreCategory.Keywords -> R.string.core_ui_category_keywords
        CvScoreCategory.ExperiencePresentation -> R.string.core_ui_category_experience
        CvScoreCategory.SkillsRelevance -> R.string.core_ui_category_skills
    }

@get:StringRes
val SkillLevel.labelRes: Int
    get() = when (this) {
        SkillLevel.Beginner -> R.string.core_ui_skill_beginner
        SkillLevel.Intermediate -> R.string.core_ui_skill_intermediate
        SkillLevel.Advanced -> R.string.core_ui_skill_advanced
        SkillLevel.Expert -> R.string.core_ui_skill_expert
    }

@get:StringRes
val FieldError.messageRes: Int
    get() = when (this) {
        FieldError.Required -> R.string.core_ui_error_required
        FieldError.InvalidEmail -> R.string.core_ui_error_invalid_email
        FieldError.InvalidUrl -> R.string.core_ui_error_invalid_url
        FieldError.EndBeforeStart -> R.string.core_ui_error_end_before_start
        FieldError.Duplicate -> R.string.core_ui_error_duplicate
        FieldError.TooLong -> R.string.core_ui_error_too_long
        FieldError.TooShort -> R.string.core_ui_error_too_short
    }
