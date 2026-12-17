package com.mamxanh.app.presentation.bio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.mamxanh.app.feature.tasks.domain.repository.FocusSnapshot
import com.mamxanh.app.feature.tasks.presentation.timer.FocusRuntimeViewModel
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusAction
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusDock
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusDockAction
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusDockState
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusEvent
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusState
import com.mamxanh.app.feature.tasks.presentation.ui.focus.FocusViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun bindLiveFocus(ui: BioController): LiveFocus {
    val argument = ui.param
    val model =
        koinViewModel<FocusViewModel>(
            key = "focus:" + argument,
            parameters = { parametersOf(argument) },
        )
    val state by model.state.collectAsStateWithLifecycle()
    val snapshot by koinViewModel<FocusRuntimeViewModel>().state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(ui, model) {
        val leave: () -> Unit = { model.dispatch(FocusAction.Leave) }
        ui.onLeaveFocus = leave
        onDispose { if (ui.onLeaveFocus === leave) ui.onLeaveFocus = null }
    }
    LaunchedEffect(model, lifecycle, ui) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.events.collect { event ->
                if (ui.route != "focus" || ui.param != argument) return@collect
                when (event) {
                    FocusEvent.ConfirmEnd -> ui.show("focus-end")
                    is FocusEvent.Feedback -> {
                        if (event.ended && ui.modal == "focus-end") ui.modal = ""
                        ui.message = event.message
                    }
                }
            }
        }
    }
    return LiveFocus(state, snapshot) { action ->
        val activeModal = if (action == FocusAction.End) "focus-end" else ""
        if (ui.route == "focus" && ui.param == argument && ui.modal == activeModal) model.dispatch(action)
    }
}

internal class LiveFocus(
    private val state: FocusState,
    private val snapshot: FocusSnapshot?,
    private val dispatch: (FocusAction) -> Unit,
) {
    val busy: Boolean get() = state.busy
    val endError: String get() = state.endError
    val hasSession: Boolean get() = display("").present

    fun end() = dispatch(FocusAction.End)

    fun display(date: String) = state.display(snapshot ?: FocusSnapshot(), date)

    fun selectTask(id: String) = dispatch(FocusAction.SelectTask(id))

    fun setMinutes(value: String) = dispatch(FocusAction.SetMinutes(value))

    @Composable
    fun Actions(loading: Boolean) {
        val display = display("")
        val start = display.startAction()?.takeUnless { loading || snapshot == null }
        FocusDock(
            FocusDockState(
                hasSession = display.present,
                running = display.running,
                canStart = start != null,
                busy = state.busy,
            ),
        ) { action ->
            when (action) {
                FocusDockAction.Start -> start?.let(dispatch)
                FocusDockAction.Toggle -> dispatch(FocusAction.Toggle)
                FocusDockAction.End -> dispatch(FocusAction.RequestEnd)
            }
        }
    }
}
