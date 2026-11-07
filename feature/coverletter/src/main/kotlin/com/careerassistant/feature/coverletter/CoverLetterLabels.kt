package com.careerassistant.feature.coverletter

import androidx.annotation.StringRes
import com.careerassistant.core.domain.model.CoverLetterTone

@get:StringRes
internal val CoverLetterTone.labelRes: Int
    get() = when (this) {
        CoverLetterTone.Professional -> R.string.feature_coverletter_tone_professional
        CoverLetterTone.Confident -> R.string.feature_coverletter_tone_confident
        CoverLetterTone.Concise -> R.string.feature_coverletter_tone_concise
        CoverLetterTone.Enthusiastic -> R.string.feature_coverletter_tone_enthusiastic
    }

@get:StringRes
internal val CoverLetterTone.descriptionRes: Int
    get() = when (this) {
        CoverLetterTone.Professional -> R.string.feature_coverletter_tone_professional_description
        CoverLetterTone.Confident -> R.string.feature_coverletter_tone_confident_description
        CoverLetterTone.Concise -> R.string.feature_coverletter_tone_concise_description
        CoverLetterTone.Enthusiastic -> R.string.feature_coverletter_tone_enthusiastic_description
    }
