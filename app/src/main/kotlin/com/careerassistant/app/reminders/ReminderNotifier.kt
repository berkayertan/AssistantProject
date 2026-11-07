package com.careerassistant.app.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.careerassistant.app.MainActivity
import com.careerassistant.app.R
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.Reminder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Posts reminder notifications; tapping one opens the matching screen. */
@Singleton
class ReminderNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun show(reminder: Reminder) {
        if (!canNotify()) return
        ensureChannel()
        val (title, text, target) = when (reminder) {
            is Reminder.UpcomingInterview -> Triple(
                context.getString(
                    if (reminder.isToday) R.string.reminder_interview_today_title else R.string.reminder_interview_tomorrow_title,
                    reminder.company,
                ),
                context.getString(R.string.reminder_interview_text, reminder.position, formatMediumDate(reminder.date)),
                OpenTarget.Application(reminder.applicationId),
            )
            is Reminder.FollowUp -> Triple(
                context.getString(R.string.reminder_follow_up_title, reminder.company),
                context.getString(R.string.reminder_follow_up_text, reminder.daysSinceApplied, reminder.position),
                OpenTarget.Application(reminder.applicationId),
            )
            is Reminder.PracticeGoal -> Triple(
                context.getString(R.string.reminder_practice_title),
                context.getString(R.string.reminder_practice_text, reminder.done, reminder.goal),
                OpenTarget.Interview,
            )
        }
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(OpenTarget.EXTRA, target.encode())
        val pendingIntent = PendingIntent.getActivity(
            context,
            reminder.key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        @Suppress("MissingPermission") // Checked in canNotify().
        NotificationManagerCompat.from(context).notify(reminder.key.hashCode(), notification)
    }

    fun canNotify(): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun ensureChannel() {
        val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = context.getString(R.string.reminder_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "reminders"
    }
}
