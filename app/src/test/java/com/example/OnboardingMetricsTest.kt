package com.example

import com.example.domain.AgeRange
import com.example.domain.OnboardingMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingMetricsTest {

    @Test
    fun calculatesRealisticStatsForTypicalUser() {
        val stats = OnboardingMetrics.calculate(
            dailyScrollHours = 4f,
            ageRange = AgeRange.YOUNG_18_22,
            dailyGoalMinutes = 60
        )

        assertEquals(25, stats.wakingPercentGone)
        assertEquals(60, stats.remainingYears)
        assertEquals(10.0f, stats.lifetimeYearsLost, 0.05f)
        assertEquals(75, stats.reductionPercent)
        assertEquals(21.0f, stats.weeklyHoursReclaimed, 0.1f)
        assertEquals(46, stats.daysBackPerYear)

        val totalFraction = stats.livedLifeFraction + stats.sleepLifeFraction +
            stats.scrollLifeFraction + stats.reclaimLifeFraction
        assertTrue("Life grid fractions must not exceed 1.0 (was $totalFraction)", totalFraction <= 1.001f)
    }

    @Test
    fun clampsOutOfRangeInputsSafely() {
        val low = OnboardingMetrics.calculate(
            dailyScrollHours = 0f,
            ageRange = AgeRange.ADULT_30_PLUS,
            dailyGoalMinutes = 120
        )
        assertTrue(low.wakingPercentGone in 1..99)
        assertTrue(low.weeklyHoursReclaimed >= 0f)
        assertTrue(low.daysBackPerYear >= 0)
        assertEquals(0, low.reductionPercent)

        val high = OnboardingMetrics.calculate(
            dailyScrollHours = 20f,
            ageRange = AgeRange.TEEN_13_17,
            dailyGoalMinutes = 5
        )
        assertTrue(high.wakingPercentGone in 1..99)
        assertTrue(high.reductionPercent in 0..95)
        val totalFraction = high.livedLifeFraction + high.sleepLifeFraction +
            high.scrollLifeFraction + high.reclaimLifeFraction
        assertTrue("High-clamp fractions must stay <= 1.0 (was $totalFraction)", totalFraction <= 1.001f)
    }

    @Test
    fun formatsMinutesAndHoursCleanly() {
        assertEquals("4h", OnboardingMetrics.formatHours(4.0f))
        assertEquals("3.5h", OnboardingMetrics.formatHours(3.5f))
        assertEquals("1,234,567", OnboardingMetrics.formatMinutesWithCommas(1234567L))
    }
}
