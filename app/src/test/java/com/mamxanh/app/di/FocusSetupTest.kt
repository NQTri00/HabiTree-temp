package com.mamxanh.app.di

import com.mamxanh.app.feature.tasks.domain.repository.ActiveFocusSession
import com.mamxanh.app.feature.tasks.domain.repository.ActiveFocusState
import com.mamxanh.app.feature.tasks.domain.repository.FocusActiveSession
import com.mamxanh.app.feature.tasks.domain.repository.FocusEligibleTask
import com.mamxanh.app.feature.tasks.domain.repository.FocusSessionTitle
import com.mamxanh.app.feature.tasks.domain.repository.FocusSnapshot
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusAction
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusSetupTest {
    @Test
    fun restoredUnavailableTaskUsesTheVisibleFreeTimer() {
        val state = FocusState(taskId = "7", minutes = "45")
        val snapshot = FocusSnapshot()

        val display = state.display(snapshot, "")

        assertEquals("0", display.task)
        assertEquals("45", display.minutes)
        assertEquals(FocusAction.Start(0, 45), display.startAction())
        assertNull(state.copy(minutes = "2").display(snapshot, "").startAction())
    }

    @Test
    fun taskTimerStartsWithItsConfiguredDuration() {
        val display =
            FocusState(taskId = "7", minutes = "25")
                .display(FocusSnapshot(eligibleTasks = listOf(FocusEligibleTask(7, "Read", 150))), "")

        assertEquals(FocusAction.Start(7, 150), display.startAction())
    }

    @Test
    fun persistedBreakAndHistoryRenderFromFocusSnapshot() {
        val snapshot =
            FocusSnapshot(
                active =
                    listOf(
                        FocusActiveSession(
                            ActiveFocusSession("active", ActiveFocusState.Break),
                            FocusSessionTitle(7, "Read"),
                            remainingSeconds = 80,
                        ),
                    ),
                history = listOf(FocusSessionTitle(5, "Write")),
            )
        val display = FocusState(taskId = "0", minutes = "25").display(snapshot, "")

        assertTrue(display.present)
        assertTrue(display.onBreak)
        assertFalse(display.running)
        assertEquals(80, display.remaining)
        assertEquals("Read", display.title)
        assertEquals(listOf("Write"), display.history)
    }

    @Test
    fun eachTaskHasItsOwnIndependentTimerSession() {
        val snapshot =
            FocusSnapshot(
                active =
                    listOf(
                        FocusActiveSession(
                            ActiveFocusSession("s1", ActiveFocusState.Paused, taskId = 1L),
                            FocusSessionTitle(1L, "Read"),
                            remainingSeconds = 8,
                        ),
                    ),
                eligibleTasks =
                    listOf(
                        FocusEligibleTask(1L, "Read", 25),
                        FocusEligibleTask(2L, "Walk", 15),
                    ),
            )

        val task1Display = FocusState(taskId = "1", minutes = "25").display(snapshot, "")
        assertTrue(task1Display.present)
        assertEquals(8, task1Display.remaining)
        assertEquals("Read", task1Display.title)

        val task2Display = FocusState(taskId = "2", minutes = "25").display(snapshot, "")
        assertFalse(task2Display.present)
        assertEquals("2", task2Display.task)
        assertEquals("15", task2Display.minutes)
        assertEquals(FocusAction.Start(2L, 15), task2Display.startAction())

        val freeDisplay = FocusState(taskId = "0", minutes = "25").display(snapshot, "")
        assertFalse(freeDisplay.present)
    }
}
