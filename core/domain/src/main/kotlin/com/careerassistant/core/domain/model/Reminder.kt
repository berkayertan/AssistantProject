package com.careerassistant.core.domain.model

import java.time.LocalDate

/** Something worth a notification today. */
sealed interface Reminder {
    /** Stable id, so a reminder replaces rather than duplicates its notification. */
    val key: String

    data class UpcomingInterview(
        val applicationId: Long,
        val company: String,
        val position: String,
        val date: LocalDate,
        val isToday: Boolean,
    ) : Reminder {
        override val key: String get() = "interview:$applicationId"
    }

    /** An application with no update for a while: a good moment to follow up. */
    data class FollowUp(
        val applicationId: Long,
        val company: String,
        val position: String,
        val daysSinceApplied: Int,
    ) : Reminder {
        override val key: String get() = "follow-up:$applicationId"
    }

    data class PracticeGoal(val done: Int, val goal: Int) : Reminder {
        override val key: String get() = "practice-goal"
    }
}
