package com.careerassistant.feature.profile.component

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi

/** Languages the app is translated into. [tag] null means "follow the device". */
internal enum class AppLanguage(val tag: String?) {
    System(null),
    English("en"),
    Turkish("tr"),
    ;

    companion object {
        /** Per-app languages are a platform feature from Android 13; earlier versions follow the device. */
        @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
        val isSelectable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

        fun current(context: Context): AppLanguage {
            if (!isSelectable) return System
            val tag = Api33.get(context)?.takeIf { !it.isEmpty }?.get(0)?.language
            return entries.firstOrNull { it.tag != null && it.tag == tag } ?: System
        }

        /** Applies [language]; the system recreates the activity in the new language. */
        fun apply(context: Context, language: AppLanguage) {
            if (!isSelectable) return
            Api33.set(context, language.tag?.let(LocaleList::forLanguageTags) ?: LocaleList.getEmptyLocaleList())
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private object Api33 {
        fun get(context: Context): LocaleList? = context.getSystemService(LocaleManager::class.java)?.applicationLocales

        fun set(context: Context, locales: LocaleList) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales = locales
        }
    }
}
