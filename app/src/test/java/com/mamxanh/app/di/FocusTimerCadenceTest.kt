package com.mamxanh.app.di

import com.mamxanh.app.feature.tasks.presentation.timer.nextBoundaryDelayMs
import com.mamxanh.app.feature.tasks.presentation.timer.remainingSecondsUntil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerCadenceTest {
    @Test
    fun transitionsOccurAtUniform1000msIntervalsAcrossPersistBoundary() {
        val startElapsed = 10_637L
        val targetSeconds = 60L
        val deadline = startElapsed + targetSeconds * 1_000L

        // Simulate starting 73ms after DB write (typical IO latency)
        var now = startElapsed + 73L
        assertEquals(60, remainingSecondsUntil(deadline, now))

        val transitionTimes = mutableListOf<Long>()
        var lastShown = 60
        repeat(10) {
            val wait = nextBoundaryDelayMs(deadline, now)
            now += wait
            val shown = remainingSecondsUntil(deadline, now)
            assertEquals(lastShown - 1, shown)
            transitionTimes += now
            lastShown = shown

            // Simulate 5-second persist refresh: PhaseOneEngine advances tick by 5000ms and seconds by 5,
            // leaving deadline invariant to the exact millisecond.
            if (shown == 55) {
                val persistedTick = startElapsed + 5_000L
                val persistedSeconds = 5L
                val refreshedDeadline = persistedTick + (targetSeconds - persistedSeconds) * 1_000L
                assertEquals(deadline, refreshedDeadline)
                // Even if refresh completes 120ms later, displayed second MUST still be 55 (never jump early to 54).
                assertEquals(55, remainingSecondsUntil(refreshedDeadline, now + 120L))
            }
        }

        // Every consecutive transition interval must be 1000ms +/- 5ms (including 55 -> 54).
        for (i in 1 until transitionTimes.size) {
            val interval = transitionTimes[i] - transitionTimes[i - 1]
            assertTrue("Expected ~1000ms interval at step $i, got ${interval}ms", interval in 995L..1005L)
        }
    }
}
