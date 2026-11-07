package com.careerassistant.app.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.careerassistant.core.domain.repository.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Runs [ReminderWorker] once a day, shortly after [CHECK_TIME] local time. */
class WorkManagerReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
) : ReminderScheduler {

    private val workManager get() = WorkManager.getInstance(context)

    override fun setEnabled(enabled: Boolean) {
        if (!enabled) {
            workManager.cancelUniqueWork(DAILY_WORK)
            return
        }
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntilNextCheck().toMinutes(), TimeUnit.MINUTES)
            .build()
        // KEEP: re-enabling on every app start must not push the next run further away.
        workManager.enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun checkNow() {
        workManager.enqueueUniqueWork(ONE_OFF_WORK, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<ReminderWorker>().build())
    }

    private fun delayUntilNextCheck(): Duration {
        val now = ZonedDateTime.now(clock)
        var next = now.with(CHECK_TIME)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    private companion object {
        const val DAILY_WORK = "daily-reminders"
        const val ONE_OFF_WORK = "reminders-now"
        val CHECK_TIME: LocalTime = LocalTime.of(9, 0)
    }
}
