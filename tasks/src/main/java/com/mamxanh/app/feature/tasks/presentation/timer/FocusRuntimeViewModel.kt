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

    init {
        viewModelScope.launch {
            recover()
            repository.changes.collect { refresh() }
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
                if (active) advanceOneSecond()
            }
        }
    }

    fun foreground(value: Boolean) {
        if (active == value) return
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

    private suspend fun refresh() {
        operations.withLock { snapshot.value = withContext(Dispatchers.IO) { repository.load() } }
    }

    private suspend fun recover() {
        operations.withLock {
            snapshot.value =
                withContext(Dispatchers.IO) {
                    commands.recover()
                    repository.load()
                }
        }
    }

    private suspend fun pauseAndRecover() {
        operations.withLock {
            snapshot.value =
                withContext(Dispatchers.IO) {
                    commands.pauseIfRunning()
                    commands.recover()
                    repository.load()
                }
        }
    }

    private fun advanceOneSecond() {
        val current = snapshot.value ?: return
        val hasRunning = current.active.any { it.session.state == ActiveFocusState.Running }
        if (!hasRunning) return

        var reachedZero = false
        val updatedActive =
            current.active.map { item ->
                if (item.session.state == ActiveFocusState.Running) {
                    val nextRemaining = (item.remainingSeconds - 1).coerceAtLeast(0)
                    if (nextRemaining == 0) reachedZero = true
                    item.copy(remainingSeconds = nextRemaining)
                } else {
                    item
                }
            }
        snapshot.value = current.copy(active = updatedActive)

        ticksSincePersist += 1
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
                snapshot.value = withContext(Dispatchers.IO) { repository.load() }
            }
        }
    }

    private companion object {
        const val PERSIST_EVERY_SECONDS = 5
    }
}
