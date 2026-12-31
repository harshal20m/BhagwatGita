package com.gitaapp.data.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** One day in the week row on the home screen. */
@Immutable
data class DayMark(val date: LocalDate, val isRead: Boolean, val isToday: Boolean)

/**
 * Days in a row with at least one verse opened. A day that isn't over yet doesn't break the streak:
 * if nothing was read today, it counts up to yesterday.
 *
 * @param days epoch days on which something was read
 */
fun readingStreak(days: Set<Long>, today: LocalDate): Int {
    var day = today.toEpochDay()
    if (day !in days) day--
    var count = 0
    while (day in days) { count++; day-- }
    return count
}

/** Monday to Sunday of the current week. */
fun readingWeek(days: Set<Long>, today: LocalDate): List<DayMark> {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0L..6L).map { offset ->
        val date = monday.plusDays(offset)
        DayMark(date, isRead = date.toEpochDay() in days, isToday = date == today)
    }
}
