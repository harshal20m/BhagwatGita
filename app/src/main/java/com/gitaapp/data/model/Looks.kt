package com.gitaapp.data.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth

/** Looks of the verse widget. The names are stored, so don't rename them. */
enum class VerseWidgetLook { SUNRISE, BOOK, FEATHER }

/** Looks of the life widget. The names are stored, so don't rename them. */
enum class LifeWidgetLook { SUN_PATH, CHARIOT_ROAD, TIME_WHEEL }

/** Everything besides the verse itself that changes what the widgets look like. */
@Immutable
data class WidgetSettings(
    val verseLook: VerseWidgetLook = VerseWidgetLook.SUNRISE,
    val lifeLook: LifeWidgetLook = LifeWidgetLook.SUN_PATH,
    val theme: AppTheme = AppTheme.SAFFRON,
    val language: AppLanguage = AppLanguage.HINDI,
    val profile: UserProfile = UserProfile(),
    val maxYears: Int = 90
) {
    /** Null until a date of birth was entered, so no widget shows a made-up age. */
    fun lifeSpan(today: LocalDate = LocalDate.now()): LifeSpan? =
        if (profile.isSetup) LifeSpan.of(profile.birthDate, today, maxYears) else null
}

/** The age in whole years and months, as part of a life of [maxYears]. */
@Immutable
data class LifeSpan(val years: Int, val months: Int, val maxYears: Int) {
    val fraction: Float get() = ((years + months / 12f) / maxYears).coerceIn(0f, 1f)
    val percent: Int get() = (fraction * 100).toInt()

    companion object {
        fun of(birth: LocalDate, today: LocalDate, maxYears: Int): LifeSpan {
            val age = if (birth.isAfter(today)) Period.ZERO else Period.between(birth, today)
            return LifeSpan(age.years, age.months, maxYears)
        }
    }
}

/** A day the month doesn't have, like 31 February, becomes the last one it has. */
val UserProfile.birthDate: LocalDate
    get() = YearMonth.of(dobYear, dobMonth.coerceIn(1, 12)).let { it.atDay(dobDay.coerceIn(1, it.lengthOfMonth())) }
