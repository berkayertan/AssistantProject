package com.careerassistant.core.network.ai

import com.careerassistant.core.network.BuildConfig

/**
 * Build-time AI settings, from Gradle properties (see `gradle.properties`):
 * `careerAssistant.aiMode` is `demo` (default, no network) or `proxy`.
 */
object AiConfig {
    val useProxy: Boolean = BuildConfig.AI_MODE.equals("proxy", ignoreCase = true)
}
