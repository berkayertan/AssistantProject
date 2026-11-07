package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.core.domain.model.Reminder
import com.careerassistant.core.domain.repository.ApplicationRepository
import com.careerassistant.core.domain.repository.InterviewRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Decides which reminders are due on a given day. Each rule fires on one specific day,
 * so a daily check never repeats the same reminder:
 * - interviews the day before and on the day,
 * - a follow-up exactly [FOLLOW_UP_AFTER_DAYS] days after applying, if nothing happened since,
 * - the weekly practice goal on [PRACTICE_NUDGE_DAY] when it isn't met yet.
 */
object ReminderPlanner {
    const val FOLLOW_UP_AFTER_DAYS = 10
    val PRACTICE_NUDGE_DAY: DayOfWeek = DayOfWeek.THURSDAY

    fun plan(applications: List<JobApplication>, progress: InterviewProgress, today: LocalDate): List<Reminder> = buildList {
        applications.forEach { application ->
            val details = application.details
            val interview = details.interviewDate
            if (interview != null && (interview == today || interview == today.plusDays(1))) {
                add(Reminder.UpcomingInterview(application.id, details.company, details.position, interview, isToday = interview == today))
            }
            val applied = details.appliedDate
            if (details.status == ApplicationStatus.Applied && applied != null && interview == null) {
                val days = ChronoUnit.DAYS.between(applied, today).toInt()
                if (days == FOLLOW_UP_AFTER_DAYS) add(Reminder.FollowUp(application.id, details.company, details.position, days))
            }
        }
        if (today.dayOfWeek == PRACTICE_NUDGE_DAY && progress.sessionsThisWeek < progress.weeklyGoal) {
            add(Reminder.PracticeGoal(progress.sessionsThisWeek, progress.weeklyGoal))
        }
    }
}

/** Today's reminders from the tracker and interview practice. */
class CollectRemindersUseCase @Inject constructor(
    private val applications: ApplicationRepository,
    private val interviews: InterviewRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(): List<Reminder> = ReminderPlanner.plan(
        applications = applications.observeApplications().first(),
        progress = interviews.observeProgress().first(),
        today = LocalDate.now(clock),
    )
}
