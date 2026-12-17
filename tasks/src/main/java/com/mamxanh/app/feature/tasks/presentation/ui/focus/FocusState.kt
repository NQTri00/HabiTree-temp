package com.mamxanh.app.feature.tasks.presentation.ui.focus

import com.mamxanh.app.core.presentation.UiState
import com.mamxanh.app.feature.tasks.domain.repository.ActiveFocusState
import com.mamxanh.app.feature.tasks.domain.repository.FocusSnapshot
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey

internal const val DEFAULT_FOCUS_MINUTES = 25
internal val FreeFocusMinutes = 5..120

data class FocusState(
    val taskId: String,
    val minutes: String,
    val busy: Boolean = false,
    val lastValidMinutes: Int = DEFAULT_FOCUS_MINUTES,
    val endError: String = "",
) : UiState {
    fun display(
        snapshot: FocusSnapshot,
        date: String,
    ): FocusDisplay {
        val selectedTaskId = taskId.toLongOrNull() ?: 0L
        val current =
            if (selectedTaskId != 0L) {
                snapshot.active.firstOrNull { it.title.taskId == selectedTaskId }
            } else {
                snapshot.active.firstOrNull { it.title.taskId == 0L }
                    ?: snapshot.active.firstOrNull {
                        it.session.state == ActiveFocusState.Running || it.session.state == ActiveFocusState.Break
                    }
            }
        val eligibleTasks =
            snapshot.eligibleTasks.map { FocusTaskChoice(it.id.toString(), it.title, it.minutes) }
        val task = eligibleTasks.firstOrNull { it.id == taskId }
        return FocusDisplay(
            title =
                current?.title?.let { focusSessionTitle(it.taskId, it.title) }
                    ?: AppText.text(TextKey.CopyMotKhoangRiengMinh9ead0d),
            present = current != null,
            running = current?.session?.state == ActiveFocusState.Running,
            onBreak = current?.session?.state == ActiveFocusState.Break,
            remaining = current?.remainingSeconds ?: lastValidMinutes * 60,
            date = date,
            minutes = task?.minutes?.toString() ?: minutes,
            task = task?.id ?: "0",
            eligibleTasks = eligibleTasks,
            history = snapshot.history.map { focusSessionTitle(it.taskId, it.title) },
        )
    }
}
