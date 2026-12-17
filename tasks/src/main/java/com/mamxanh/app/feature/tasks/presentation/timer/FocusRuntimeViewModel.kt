package com.mamxanh.app.feature.tasks.presentation.timer

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mamxanh.app.feature.tasks.domain.repository.ActiveFocusState
import com.mamxanh.app.feature.tasks.domain.repository.FocusSessionCommands
import com.mamxanh.app.feature.tasks.domain.repository.FocusSnapshot
import com.mamxanh.app.feature.tasks.domain.repository.FocusSnapshotRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class FocusRuntimeViewModel(
    private val repository: FocusSnapshotRepository,
    private val commands: FocusSessionCommands,
) : ViewModel() {
    private val operations = Mutex()
    private val snapshot = MutableStateFlow<FocusSnapshot?>(null)
    val state = snapshot.asStateFlow()
    private var active = false
    private var ticksSincePersist = 0
    private var deadlineById: Map<String, Long> = emptyMap()

    init {
        viewModelScope.launch {
            recover()
            repository.changes.collect { refresh() }
        }
        viewModelScope.launch {
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                val nextDelay = computeNextWakeupDelayMs(now)
                delay(nextDelay)
                if (active) advanceTick()
            }
        }
    }

    fun foreground(value: Boolean) {
        if (active == value) {
            if (value) {
                advanceTick()
                viewModelScope.launch { persistTick(forceRefresh = true) }
            }
            return
        }
        active = value
        ticksSincePersist = 0
        viewModelScope.launch {
            if (value) {
                persistTick(forceRefresh = true)
            } else {
                pauseAndRecover()
            }
        }
    }

    private fun computeNextWakeupDelayMs(nowElapsedMs: Long): Long {
        if (!active || deadlineById.isEmpty()) return IDLE_POLL_MS
        var minDelay = 1_000L
        for (deadline in deadlineById.values) {
            val candidate = nextBoundaryDelayMs(deadline, nowElapsedMs)
            if (candidate < minDelay) minDelay = candidate
        }
        return minDelay.coerceIn(MIN_WAKEUP_DELAY_MS, 1_005L)
    }

    private fun publishLoadedSnapshot(loaded: FocusSnapshot) {
        val now = SystemClock.elapsedRealtime()
        val nextDeadlines =
            loaded.active
                .filter { it.session.state == ActiveFocusState.Running }
                .associate { item ->
                    val deadline =
                        if (item.deadlineElapsedMs > 0L) {
                            item.deadlineElapsedMs
                        } else {
                            now + item.remainingSeconds * 1_000L
                        }
                    item.session.id to deadline
                }
        deadlineById = nextDeadlines
        val alignedActive =
            loaded.active.map { item ->
                val deadline = nextDeadlines[item.session.id]
                if (deadline != null) {
                    item.copy(remainingSeconds = remainingSecondsUntil(deadline, now))
                } else {
                    item
                }
            }
        snapshot.value = loaded.copy(active = alignedActive)
    }

    private suspend fun refresh() {
        operations.withLock {
            val loaded = withContext(Dispatchers.IO) { repository.load() }
            publishLoadedSnapshot(loaded)
        }
    }

    private suspend fun recover() {
        operations.withLock {
            val loaded =
                withContext(Dispatchers.IO) {
                    commands.recover()
                    repository.load()
                }
            publishLoadedSnapshot(loaded)
        }
    }

    private suspend fun pauseAndRecover() {
        operations.withLock {
            val loaded =
                withContext(Dispatchers.IO) {
                    commands.pauseIfRunning()
                    commands.recover()
                    repository.load()
                }
            publishLoadedSnapshot(loaded)
        }
    }

    private fun advanceTick() {
        val current = snapshot.value ?: return
        if (deadlineById.isEmpty()) return

        val now = SystemClock.elapsedRealtime()
        var reachedZero = false
        var decremented = false
        val updatedActive =
            current.active.map { item ->
                val deadline = deadlineById[item.session.id]
                if (item.session.state == ActiveFocusState.Running && deadline != null) {
                    val nextRemaining = remainingSecondsUntil(deadline, now)
                    if (nextRemaining < item.remainingSeconds) decremented = true
                    if (nextRemaining == 0) reachedZero = true
                    item.copy(remainingSeconds = nextRemaining)
                } else {
                    item
                }
            }
        if (decremented || reachedZero) {
            snapshot.value = current.copy(active = updatedActive)
        }

        if (decremented) {
            ticksSincePersist += 1
        }
        if (reachedZero || ticksSincePersist >= PERSIST_EVERY_SECONDS) {
            ticksSincePersist = 0
            viewModelScope.launch { persistTick(forceRefresh = reachedZero) }
        }
    }

    private suspend fun persistTick(forceRefresh: Boolean) {
        operations.withLock {
            val running =
                snapshot.value
                    ?.active
                    .orEmpty()
                    .filter { it.session.state == ActiveFocusState.Running }
            if (running.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    running.forEach { commands.tick(it.session.id) }
                }
            }
            if (forceRefresh) {
                val loaded = withContext(Dispatchers.IO) { repository.load() }
                publishLoadedSnapshot(loaded)
            }
        }
    }

    private companion object {
        const val PERSIST_EVERY_SECONDS = 5
        const val IDLE_POLL_MS = 250L
        const val MIN_WAKEUP_DELAY_MS = 16L
    }
}

fun remainingSecondsUntil(
    deadlineElapsedMs: Long,
    nowElapsedMs: Long,
): Int {
    val remainingMs = (deadlineElapsedMs - nowElapsedMs).coerceAtLeast(0L)
    return if (remainingMs == 0L) 0 else ((remainingMs + 999L) / 1_000L).toInt()
}

fun nextBoundaryDelayMs(
    deadlineElapsedMs: Long,
    nowElapsedMs: Long,
): Long {
    val remainingMs = (deadlineElapsedMs - nowElapsedMs).coerceAtLeast(0L)
    if (remainingMs == 0L) return 1_000L
    // Wake up 4ms past the exact integer-second boundary so remainingSecondsUntil strictly transitions.
    return ((remainingMs - 1L) % 1_000L) + 5L
}
