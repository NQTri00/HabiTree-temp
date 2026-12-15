package com.mamxanh.app.presentation.ui

import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mamxanh.app.core.components.localization.ProvideAppLanguage
import com.mamxanh.app.feature.tasks.domain.usecase.ResolveTaskReminderUseCase
import com.mamxanh.app.feature.tasks.domain.usecase.TaskReminderDestination
import com.mamxanh.app.feature.tasks.presentation.timer.FocusRuntimeViewModel
import com.mamxanh.app.feature.tasks.presentation.timer.TaskTimerViewModel
import com.mamxanh.app.presentation.bio.BioNativeHost
import com.mamxanh.shared.data.GameStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Connects native navigation and timer lifecycle to the Android host. */
@Composable
fun MamXanhApp(
    taskTimers: TaskTimerViewModel,
    focusRuntime: FocusRuntimeViewModel,
    incomingEntity: Long? = null,
    onIncomingHandled: (Long) -> Unit = {},
) {
    val resolveReminder = org.koin.compose.koinInject<ResolveTaskReminderUseCase>()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val powerManager = remember(context) { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    val storage = org.koin.compose.koinInject<GameStorage>()
    DisposableEffect(lifecycleOwner, taskTimers, focusRuntime, powerManager) {
        fun foreground(active: Boolean) {
            taskTimers.foreground(active)
            focusRuntime.foreground(active)
        }
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_START) foreground(true)
                if (event == Lifecycle.Event.ON_STOP) {
                    val screenStillOn = powerManager?.isInteractive ?: true
                    if (screenStillOn) foreground(false)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        foreground(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            foreground(false)
        }
    }
    val incomingTask = incomingEntity?.takeIf { it > 0 }
    var reminderDestination by remember(incomingTask) { mutableStateOf<TaskReminderDestination?>(null) }
    val currentOnIncomingHandled by rememberUpdatedState(onIncomingHandled)
    LaunchedEffect(incomingTask, resolveReminder) {
        val id = incomingTask ?: return@LaunchedEffect
        val destination = withContext(Dispatchers.IO) { resolveReminder(id) }
        if (destination == null) currentOnIncomingHandled(id) else reminderDestination = destination
    }

    ProvideAppLanguage {
        BioNativeHost(
            storage,
            externalTree = incomingEntity?.takeIf { it < 0 }?.let { -it },
            externalRoute =
                when (reminderDestination) {
                    TaskReminderDestination.Focus -> "FOCUS"
                    TaskReminderDestination.Insights -> "INSIGHTS"
                    null -> ""
                },
            externalTask = incomingTask ?: 0,
            onExternalHandled = { incomingEntity?.let(currentOnIncomingHandled) },
        )
    }
}
