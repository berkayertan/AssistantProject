package com.careerassistant.core.ui

import androidx.annotation.StringRes
import com.careerassistant.core.domain.model.AiError

/** What to tell the user when an AI request fails. */
@get:StringRes
val AiError.messageRes: Int
    get() = when (this) {
        AiError.Network -> R.string.core_ui_ai_error_network
        AiError.Timeout -> R.string.core_ui_ai_error_timeout
        AiError.RateLimited -> R.string.core_ui_ai_error_rate_limited
        AiError.ServiceUnavailable -> R.string.core_ui_ai_error_unavailable
        AiError.InvalidResponse -> R.string.core_ui_ai_error_invalid_response
        AiError.Rejected -> R.string.core_ui_ai_error_rejected
    }
