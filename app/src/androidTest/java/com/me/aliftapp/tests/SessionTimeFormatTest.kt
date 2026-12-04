package com.me.aliftapp.tests

import com.me.aliftapp.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SessionTimeFormatTest {

    @Test
    fun formatSessionTimeFormatsMinutesAndSecondsCorrectly() {
        val startTime = 0L
        val currentTime = 125000L // 2 minutes and 5 seconds

        val result = TimeUtils.formatTime(startTime, currentTime)

        assertEquals("02:05", result)
    }

    @Test
    fun formatSessionTimeFormatsHoursCorrectly() {
        val startTime = 0L
        val currentTime = 3665000L // 1 hour, 1 minute, 5 seconds

        val result = TimeUtils.formatTime(startTime, currentTime)

        assertEquals("01:01:05", result)
    }

    @Test
    fun formatSessionTimeThrowsExceptionWhenStartTimeIsGreaterThanCurrentTime() {
        val startTime = 5000L
        val currentTime = 0L

        // Verifies that the strict contract halts execution and throws the expected error
        val exception =
            assertThrows(IllegalArgumentException::class.java) {
                TimeUtils.formatTime(startTime, currentTime)
            }

        assertEquals(
            "Contract Violation: startTime (5000) cannot be greater than currentTime (0)",
            exception.message,
        )
    }

    @Test
    fun formatTimeReturnsZeroWhenTimestampsAreEqual() {
        assertEquals("00:00", TimeUtils.formatTime(5000L, 5000L))
    }

    @Test
    fun formatTimeTruncatesFractionalSecondsAndSwitchesFormatAtOneHour() {
        val start = 10_000L

        assertEquals("00:00", TimeUtils.formatTime(start, start + 999L))
        assertEquals("00:59", TimeUtils.formatTime(start, start + 59_999L))
        assertEquals("01:00", TimeUtils.formatTime(start, start + 60_000L))
        assertEquals("59:59", TimeUtils.formatTime(start, start + 3_599_999L))
        assertEquals("01:00:00", TimeUtils.formatTime(start, start + 3_600_000L))
    }

    @Test
    fun formatTimeKeepsHoursAboveTwentyFour() {
        assertEquals("100:00:00", TimeUtils.formatTime(0L, 360_000_000L))
    }
}
