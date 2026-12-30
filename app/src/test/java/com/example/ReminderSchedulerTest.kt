package com.example

import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReminderSchedulerTest {
    @Test
    fun schedulesSameDayWhenTargetTimeIsInFuture() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 29, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val trigger = ReminderScheduler.computeNextTriggerMillis(20, 30, nowMs = now.timeInMillis)
        val result = Calendar.getInstance().apply { timeInMillis = trigger }

        assertEquals(2026, result.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, result.get(Calendar.MONTH))
        assertEquals(29, result.get(Calendar.DAY_OF_MONTH))
        assertEquals(20, result.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, result.get(Calendar.MINUTE))
        assertTrue(trigger > now.timeInMillis)
    }

    @Test
    fun rollsOverToNextDayWhenTargetTimeHasPassed() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 29, 21, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val trigger = ReminderScheduler.computeNextTriggerMillis(20, 0, nowMs = now.timeInMillis)
        val result = Calendar.getInstance().apply { timeInMillis = trigger }

        assertEquals(30, result.get(Calendar.DAY_OF_MONTH))
        assertEquals(20, result.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, result.get(Calendar.MINUTE))
        assertTrue(trigger > now.timeInMillis)
    }
}
