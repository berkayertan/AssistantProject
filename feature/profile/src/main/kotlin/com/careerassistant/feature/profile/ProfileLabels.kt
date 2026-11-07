package com.careerassistant.feature.profile

import androidx.annotation.StringRes
import com.careerassistant.core.domain.model.CompletionCheck

/** Short call to action for the next empty profile section. */
@get:StringRes
internal val CompletionCheck.hintRes: Int
    get() = when (this) {
        CompletionCheck.Name -> R.string.feature_profile_hint_name
        CompletionCheck.Headline -> R.string.feature_profile_hint_headline
        CompletionCheck.Contact -> R.string.feature_profile_hint_contact
        CompletionCheck.Location -> R.string.feature_profile_hint_location
        CompletionCheck.Summary -> R.string.feature_profile_hint_summary
        CompletionCheck.Experience -> R.string.feature_profile_hint_experience
        CompletionCheck.Education -> R.string.feature_profile_hint_education
        CompletionCheck.Skills -> R.string.feature_profile_hint_skills
        CompletionCheck.PreferredPositions -> R.string.feature_profile_hint_positions
        CompletionCheck.CareerGoals -> R.string.feature_profile_hint_goals
    }
