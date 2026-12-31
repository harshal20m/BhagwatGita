package com.gitaapp.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LifeSpanTest {
    private fun span(birth: String, today: String) = LifeSpan.of(LocalDate.parse(birth), LocalDate.parse(today), 90)

    @Test fun countsWholeYearsAndMonths() {
        assertEquals(LifeSpan(26, 4, 90), span("2000-08-15", "2026-12-31"))
        assertEquals(LifeSpan(25, 11, 90), span("2001-01-01", "2026-12-31"))
    }

    @Test fun birthdayCountsFromThatDayAlsoAroundLeapDays() {
        assertEquals(LifeSpan(25, 11, 90), span("2000-12-31", "2026-12-30"))
        assertEquals(LifeSpan(26, 0, 90), span("2000-12-31", "2026-12-31"))
        assertEquals(LifeSpan(24, 0, 90), span("2000-03-01", "2024-03-01"))
    }

    @Test fun staysWithinTheLife() {
        assertEquals(1f, span("1900-01-01", "2026-12-31").fraction)
        assertEquals(0f, span("2030-01-01", "2026-12-31").fraction)
    }

    @Test fun showsNoAgeWithoutADateOfBirth() {
        assertNull(WidgetSettings().lifeSpan())
        val profile = UserProfile(dobDay = 31, dobMonth = 2, dobYear = 2000, isSetup = true)
        assertEquals(LocalDate.of(2000, 2, 29), profile.birthDate)
    }
}
