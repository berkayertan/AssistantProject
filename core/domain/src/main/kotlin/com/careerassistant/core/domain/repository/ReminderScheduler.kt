package com.careerassistant.core.domain.repository

/** Schedules the daily reminder check. Implemented by the app with WorkManager. */
interface ReminderScheduler {
    /** Starts or stops the daily check. */
    fun setEnabled(enabled: Boolean)

    /** Runs the check once, right away (e.g. after turning reminders on). */
    fun checkNow()
}
