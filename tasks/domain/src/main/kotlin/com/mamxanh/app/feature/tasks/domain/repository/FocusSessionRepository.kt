package com.mamxanh.app.feature.tasks.domain.repository

import com.mamxanh.app.core.domain.RepositoryResult

enum class ActiveFocusState { Running, Paused, Break }

data class ActiveFocusSession(
    val id: String,
    val state: ActiveFocusState,
    val taskId: Long = 0L,
)

enum class FocusControl { Pause, Resume, End, Tick }

interface FocusSessionRepository {
    fun activeSessions(): List<ActiveFocusSession>

    fun start(
        taskId: Long,
        minutes: Int,
        key: String,
    ): RepositoryResult<String>

    fun control(
        sessionId: String,
        control: FocusControl,
    ): RepositoryResult<String>

    fun recover(): RepositoryResult<String>
}

sealed interface FocusCommandResult {
    data object NoActiveSession : FocusCommandResult

    data class Handled(
        val result: RepositoryResult<String>,
    ) : FocusCommandResult
}

class FocusSessionCommands(
    private val repository: FocusSessionRepository,
) {
    fun start(
        taskId: Long,
        minutes: Int,
        key: String,
    ) = repository.start(taskId, minutes, key)

    fun tick(sessionId: String) = repository.control(sessionId, FocusControl.Tick)

    fun recover() = repository.recover()

    fun pauseIfRunning(): RepositoryResult<String> {
        val session =
            repository.activeSessions().firstOrNull { it.state == ActiveFocusState.Running }
                ?: return RepositoryResult.Success("")
        return when (val result = repository.control(session.id, FocusControl.Pause)) {
            is RepositoryResult.Success -> RepositoryResult.Success("")
            is RepositoryResult.Error -> result
        }
    }

    fun toggle(taskId: Long? = null): FocusCommandResult {
        val session = selectSession(repository.activeSessions(), taskId) ?: return FocusCommandResult.NoActiveSession
        val action = if (session.state == ActiveFocusState.Running) FocusControl.Pause else FocusControl.Resume
        return FocusCommandResult.Handled(repository.control(session.id, action))
    }

    fun end(taskId: Long? = null): FocusCommandResult {
        val session = selectSession(repository.activeSessions(), taskId) ?: return FocusCommandResult.NoActiveSession
        return FocusCommandResult.Handled(repository.control(session.id, FocusControl.End))
    }

    private fun selectSession(
        sessions: List<ActiveFocusSession>,
        taskId: Long?,
    ): ActiveFocusSession? =
        when {
            taskId == null -> sessions.firstOrNull()
            taskId != 0L -> sessions.firstOrNull { it.taskId == taskId }
            else ->
                sessions.firstOrNull { it.taskId == 0L }
                    ?: sessions.firstOrNull { it.state == ActiveFocusState.Running || it.state == ActiveFocusState.Break }
        }
}
