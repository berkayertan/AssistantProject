package com.careerassistant.app.reminders

/** Where a notification should take the user when tapped. */
sealed interface OpenTarget {
    data class Application(val id: Long) : OpenTarget
    data object Interview : OpenTarget

    fun encode(): String = when (this) {
        is Application -> "application:$id"
        Interview -> "interview"
    }

    companion object {
        const val EXTRA = "com.careerassistant.app.OPEN"

        fun decode(value: String?): OpenTarget? = when {
            value == null -> null
            value == "interview" -> Interview
            value.startsWith("application:") -> value.substringAfter(':').toLongOrNull()?.let(::Application)
            else -> null
        }
    }
}
