package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.Reminder
import com.careerassistant.core.testing.testApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderPlannerTest {

    // A Thursday, the practice nudge day.
    private val today = LocalDate.of(2026, 11, 5)
    private val goalMet = InterviewProgress(3, 3, 3, emptyList())

    @Test
    fun `interviews are reminded the day before and on the day`() {
        val applications = listOf(
            testApplication(1, interviewDate = today.plusDays(1)),
            testApplication(2, interviewDate = today),
            testApplication(3, interviewDate = today.plusDays(2)),
        )
        val reminders = ReminderPlanner.plan(applications, goalMet, today)
        assertEquals(
            listOf(1L to false, 2L to true),
            reminders.filterIsInstance<Reminder.UpcomingInterview>().map { it.applicationId to it.isToday },
        )
    }

    @Test
    fun `a follow-up fires once, after the waiting period, only while still waiting`() {
        val applied = today.minusDays(ReminderPlanner.FOLLOW_UP_AFTER_DAYS.toLong())
        fun app(id: Long, status: ApplicationStatus, appliedOn: LocalDate) =
            testApplication(id, status = status).let { it.copy(details = it.details.copy(appliedDate = appliedOn)) }

        val reminders = ReminderPlanner.plan(
            listOf(
                app(1, ApplicationStatus.Applied, applied),
                app(2, ApplicationStatus.Applied, applied.minusDays(1)),
                app(3, ApplicationStatus.Interview, applied),
            ),
            goalMet,
            today,
        )
        assertEquals(listOf(1L), reminders.filterIsInstance<Reminder.FollowUp>().map { it.applicationId })
    }

    @Test
    fun `the practice goal is nudged on Thursday only when unmet`() {
        val behind = InterviewProgress(4, 1, 3, emptyList())
        assertEquals(listOf(Reminder.PracticeGoal(1, 3)), ReminderPlanner.plan(emptyList(), behind, today))
        assertTrue(ReminderPlanner.plan(emptyList(), behind, today.plusDays(1)).isEmpty())
        assertTrue(ReminderPlanner.plan(emptyList(), goalMet, today).isEmpty())
    }
}
