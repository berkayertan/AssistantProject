package com.careerassistant.core.data.ai

import java.util.Locale
import javax.inject.Inject

/** Languages AI answers are written in: the app's language when supported, else English. */
internal enum class AiLanguage(val code: String, val englishName: String) {
    English("en", "English"),
    Turkish("tr", "Turkish"),
    ;

    companion object {
        fun fromCode(code: String?): AiLanguage = entries.firstOrNull { it.code == code } ?: English
    }
}

/** Reads the language the user sees the app in (per-app language on Android 13+, else the device's). */
internal class AiLanguageProvider(private val locale: () -> Locale) {
    @Inject
    constructor() : this(Locale::getDefault)

    fun current(): AiLanguage = AiLanguage.fromCode(locale().language)
}
