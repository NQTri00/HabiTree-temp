package com.mamxanh.app.feature.tasks.domain.repository

import kotlinx.coroutines.flow.Flow

data class FocusEligibleTask(
    val id: Long,
    val title: String,
    val minutes: Int,
)

data class FocusSessionTitle(
    val taskId: Long,
    val title: String,
)

data class FocusActiveSession(
    val session: ActiveFocusSession,
    val title: FocusSessionTitle,
    val remainingSeconds: Int,
    val deadlineElapsedMs: Long = 0L,
)

data class FocusSnapshot(
    val active: List<FocusActiveSession> = emptyList(),
    val eligibleTasks: List<FocusEligibleTask> = emptyList(),
    val history: List<FocusSessionTitle> = emptyList(),
)

interface FocusSnapshotRepository {
    val changes: Flow<Long>

    fun load(): FocusSnapshot
}
