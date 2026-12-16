package com.mamxanh.app.feature.tasks.presentation.timer

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mamxanh.app.feature.tasks.domain.repository.FocusSnapshotRepository
import com.mamxanh.app.feature.tasks.domain.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Maintains persisted task timers from earlier installations. Focus sessions have their own owner. */
class TaskTimerViewModel(
    private val repository: TaskRepository,
    private val focusSnapshots: FocusSnapshotRepository,
) : ViewModel() {
    private val operations = Mutex()
    private var active = false
    private var hasRunningTimer = false

    init {
        viewModelScope.launch {
            pauseRunningTimers()
            repository.changes.collect {
                hasRunningTimer =
                    withContext(Dispatchers.IO) {
                        val focusOwned = focusOwnedTaskIds()
                        repository.snapshot().sessions.any { it.running && it.taskId !in focusOwned }
                    }
            }
        }
        viewModelScope.launch {
            var nextTickAt = 0L
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                if (nextTickAt == 0L || now - nextTickAt > 2_000L) {
                    nextTickAt = now + 1_000L
                }
                delay((nextTickAt - now).coerceAtLeast(16L))
                nextTickAt += 1_000L
                if (active && hasRunningTimer) tickRunningTimers()
            }
        }
    }

    fun foreground(value: Boolean) {
        if (active == value) return
        active = value
        if (!value) viewModelScope.launch { pauseRunningTimers() }
    }

    private fun focusOwnedTaskIds(): Set<Long> =
        focusSnapshots
            .load()
            .active
            .mapNotNull { it.title.taskId.takeIf { id -> id != 0L } }
            .toSet()

    private suspend fun pauseRunningTimers() {
        operations.withLock {
            withContext(Dispatchers.IO) {
                val focusOwned = focusOwnedTaskIds()
                val running = repository.snapshot().sessions.filter { it.running && it.taskId !in focusOwned }
                for (session in running) repository.timer(session.taskId, "PAUSE")
            }
        }
    }

    private suspend fun tickRunningTimers() {
        operations.withLock {
            if (!active) return
            withContext(Dispatchers.IO) {
                val focusOwned = focusOwnedTaskIds()
                for (session in repository.snapshot().sessions.filter { it.running && it.taskId !in focusOwned }) {
                    repository.timer(session.taskId, "TICK")
                    val updated = repository.snapshot().sessions.firstOrNull { it.id == session.id }
                    if (updated?.running == true && updated.activeSeconds >= updated.requiredSeconds) {
                        repository.completeResult(session.taskId)
                    }
                }
            }
        }
    }
}
