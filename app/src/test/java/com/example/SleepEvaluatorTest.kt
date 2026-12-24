package com.example

import com.example.data.local.AppPreferences
import com.example.data.local.DayScheduleEntity
import com.example.domain.SleepEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepEvaluatorTest {

    @Test
    fun overnightWindow_handlesMidnightWrapAround() {
        // 11:30 PM (1410) to 7:00 AM (420)
        assertTrue(SleepEvaluator.isMinuteInWindow(1420, 1410, 420))
        assertTrue(SleepEvaluator.isMinuteInWindow(10, 1410, 420))
        assertFalse(SleepEvaluator.isMinuteInWindow(420, 1410, 420))
        assertFalse(SleepEvaluator.isMinuteInWindow(900, 1410, 420))
    }

    @Test
    fun bufferWindow_triggersBeforeCoreBedtime() {
        val prefs = AppPreferences(
            sleepModeEnabled = true,
            defaultBedtimeMinutes = 45, // 12:45 AM
            defaultWakeMinutes = 480,   // 8:00 AM
            sleepBufferMinutes = 30
        )
        val schedules = listOf(DayScheduleEntity(dayOfWeek = 1, enabled = true))
        val status = SleepEvaluator.evaluatePlatformLock(
            prefs = prefs,
            schedules = schedules,
            rule = null,
            nowMinutes = 25, // 12:25 AM (inside 30m buffer)
            todayDow = 1
        )
        assertTrue(status.isLocked)
        assertTrue(status.isInBufferWindow)
    }

    @Test
    fun formatDurationShort_formatsCleanly() {
        assertEquals("0m", SleepEvaluator.formatDurationShort(0))
        assertEquals("<1m", SleepEvaluator.formatDurationShort(42))
        assertEquals("15m", SleepEvaluator.formatDurationShort(900))
        assertEquals("2h 5m", SleepEvaluator.formatDurationShort(7500))
    }
}
