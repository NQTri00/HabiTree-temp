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
    private var anchorElapsedMs = 0L
    private var anchorRemainingById: Map<String, Int> = emptyMap()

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

    private fun publishLoadedSnapshot(loaded: FocusSnapshot) {
        anchorElapsedMs = SystemClock.elapsedRealtime()
        anchorRemainingById =
            loaded.active
                .filter { it.session.state == ActiveFocusState.Running }
                .associate { it.session.id to it.remainingSeconds }
        snapshot.value = loaded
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
        val hasRunning = current.active.any { it.session.state == ActiveFocusState.Running }
        if (!hasRunning) return

        val now = SystemClock.elapsedRealtime()
        val elapsedSec = ((now - anchorElapsedMs) / 1_000L).toInt().coerceAtLeast(0)
        var reachedZero = false
        val updatedActive =
            current.active.map { item ->
                if (item.session.state == ActiveFocusState.Running) {
                    val base = anchorRemainingById[item.session.id] ?: item.remainingSeconds
                    val nextRemaining = (base - elapsedSec).coerceAtLeast(0)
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
                val loaded = withContext(Dispatchers.IO) { repository.load() }
                publishLoadedSnapshot(loaded)
            }
        }
    }

    private companion object {
        const val PERSIST_EVERY_SECONDS = 5
    }
}
