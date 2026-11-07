package com.careerassistant.feature.applications.list

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** How an interview date relates to today, for wording like "Interview in 3 days". */
sealed interface InterviewTiming {
    data object Today : InterviewTiming
    data object Tomorrow : InterviewTiming
    data class InDays(val days: Int) : InterviewTiming
    data class Past(val date: LocalDate) : InterviewTiming

    companion object {
        fun of(date: LocalDate, today: LocalDate): InterviewTiming {
            val days = ChronoUnit.DAYS.between(today, date)
            return when {
                days < 0 -> Past(date)
                days == 0L -> Today
                days == 1L -> Tomorrow
                else -> InDays(days.toInt())
            }
        }
    }
}
