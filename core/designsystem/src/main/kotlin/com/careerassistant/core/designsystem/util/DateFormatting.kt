package com.careerassistant.core.designsystem.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** "5 Nov 2026" in the user's locale. */
fun formatMediumDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)

/** "Nov 2026" — for CV-style periods where the day is irrelevant. */
fun formatMonthYear(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern("MMM yyyy", locale).format(date)
