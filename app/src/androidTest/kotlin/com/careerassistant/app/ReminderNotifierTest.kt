package com.careerassistant.app

import android.Manifest
import android.app.NotificationManager
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import com.careerassistant.app.reminders.ReminderNotifier
import com.careerassistant.core.domain.model.Reminder
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import javax.inject.Inject

@HiltAndroidTest
class ReminderNotifierTest {

    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var notifier: ReminderNotifier

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        hilt.inject()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @Test
    fun anUpcomingInterviewIsPostedWithItsCompany() {
        notifier.show(Reminder.UpcomingInterview(42, "Northwind Labs", "Senior Android Engineer", LocalDate.now().plusDays(1), isToday = false))

        val manager = context.getSystemService(NotificationManager::class.java)
        val posted = manager.activeNotifications.map { it.notification.extras.getString("android.title").orEmpty() }
        assertTrue(posted.toString(), posted.any { "Northwind Labs" in it })
        manager.cancelAll()
    }
}
