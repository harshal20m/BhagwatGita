package com.gitaapp.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReadingStreakTest {
    private val thursday = LocalDate.of(2026, 12, 31)
    private fun daysAgo(vararg n: Long) = n.map { thursday.minusDays(it).toEpochDay() }.toSet()

    @Test fun nothingReadIsNoStreak() = assertEquals(0, readingStreak(emptySet(), thursday))

    @Test fun countsTodayAndTheDaysBefore() = assertEquals(3, readingStreak(daysAgo(0, 1, 2), thursday))

    @Test fun anUnfinishedTodayDoesNotBreakTheStreak() = assertEquals(2, readingStreak(daysAgo(1, 2), thursday))

    @Test fun aMissedDayEndsTheStreak() {
        assertEquals(1, readingStreak(daysAgo(0, 2, 3), thursday))
        assertEquals(0, readingStreak(daysAgo(2, 3), thursday))
    }

    @Test fun streakRunsAcrossNewYear() =
        assertEquals(2, readingStreak(daysAgo(0, -1), thursday.plusDays(1)))

    @Test fun weekStartsOnMondayAndMarksToday() {
        val week = readingWeek(daysAgo(0, 3, 4), thursday)
        assertEquals(LocalDate.of(2026, 12, 28), week.first().date)
        assertEquals(listOf(true, false, false, true, false, false, false), week.map { it.isRead })
        assertEquals(listOf(3), week.indices.filter { week[it].isToday })
    }
}
