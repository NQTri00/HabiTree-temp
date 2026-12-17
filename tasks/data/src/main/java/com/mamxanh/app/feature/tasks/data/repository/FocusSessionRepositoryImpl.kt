package com.mamxanh.app.feature.tasks.data.repository

import com.mamxanh.app.core.domain.RepositoryResult
import com.mamxanh.app.feature.tasks.domain.repository.ActiveFocusSession
import com.mamxanh.app.feature.tasks.domain.repository.ActiveFocusState
import com.mamxanh.app.feature.tasks.domain.repository.FocusActiveSession
import com.mamxanh.app.feature.tasks.domain.repository.FocusControl
import com.mamxanh.app.feature.tasks.domain.repository.FocusEligibleTask
import com.mamxanh.app.feature.tasks.domain.repository.FocusSessionRepository
import com.mamxanh.app.feature.tasks.domain.repository.FocusSessionTitle
import com.mamxanh.app.feature.tasks.domain.repository.FocusSnapshot
import com.mamxanh.app.feature.tasks.domain.repository.FocusSnapshotRepository
import com.mamxanh.shared.data.GameStorage
import com.mamxanh.shared.model.ActionResult
import com.mamxanh.shared.model.EngagementAction
import org.koin.dsl.module

class FocusSessionRepositoryImpl(
    private val storage: GameStorage,
) : FocusSessionRepository,
    FocusSnapshotRepository {
    override val changes get() = storage.changes

    override fun load(): FocusSnapshot {
        val sessions = storage.engagementSnapshot().focus
        return FocusSnapshot(
            active =
                sessions.mapNotNull { session ->
                    val state = activeState(session.state) ?: return@mapNotNull null
                    FocusActiveSession(
                        ActiveFocusSession(session.id, state, session.taskId),
                        FocusSessionTitle(session.taskId, session.title),
                        session.remaining.toInt(),
                        session.deadlineElapsedMs,
                    )
                },
            eligibleTasks =
                storage
                    .tasks()
                    .filter {
                        it.config.verification == "TIMER" && !it.doneToday && it.available && it.lifecycle == "ACTIVE"
                    }.map { FocusEligibleTask(it.id, it.title, it.config.minutes) },
            history = sessions.filter { it.state == "COMPLETE" }.map { FocusSessionTitle(it.taskId, it.title) },
        )
    }

    override fun activeSessions(): List<ActiveFocusSession> =
        storage.engagementSnapshot().focus.mapNotNull { session ->
            val state = activeState(session.state) ?: return@mapNotNull null
            ActiveFocusSession(session.id, state, session.taskId)
        }

    private fun activeState(state: String): ActiveFocusState? =
        when (state) {
            "RUNNING" -> ActiveFocusState.Running
            "PAUSED" -> ActiveFocusState.Paused
            "BREAK" -> ActiveFocusState.Break
            else -> null
        }

    override fun start(
        taskId: Long,
        minutes: Int,
        key: String,
    ): RepositoryResult<String> = storage.engage(EngagementAction.StartFocus(taskId, minutes, key)).asResult()

    override fun recover(): RepositoryResult<String> = storage.engage(EngagementAction.Focus("", "RECOVER")).asResult()

    override fun control(
        sessionId: String,
        control: FocusControl,
    ): RepositoryResult<String> {
        val action =
            when (control) {
                FocusControl.Pause -> "PAUSE"
                FocusControl.Resume -> "RESUME"
                FocusControl.End -> "END"
                FocusControl.Tick -> "TICK"
            }
        return storage.engage(EngagementAction.Focus(sessionId, action)).asResult()
    }

    private fun ActionResult.asResult(): RepositoryResult<String> =
        if (success) RepositoryResult.Success(message) else RepositoryResult.Error(message)
}

val focusSessionDataModule =
    module {
        single { FocusSessionRepositoryImpl(get()) }
        single<FocusSessionRepository> { get<FocusSessionRepositoryImpl>() }
        single<FocusSnapshotRepository> { get<FocusSessionRepositoryImpl>() }
    }
