package com.mamxanh.app.presentation.bio

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.mamxanh.app.core.components.localization.AppLanguageController
import com.mamxanh.app.core.presentation.navigation.HabiTreeRouteRegistry
import com.mamxanh.app.data.TaskReminders
import com.mamxanh.app.feature.home.presentation.ui.home.HomeAction
import com.mamxanh.app.feature.home.presentation.ui.home.HomeViewModel
import com.mamxanh.app.feature.settings.presentation.ui.backup.BackupAction
import com.mamxanh.shared.data.GameStorage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable fun BioNativeHost(
    storage: GameStorage,
    externalTree: Long? = null,
    externalRoute: String = "",
    externalTask: Long = 0,
    onExternalHandled: () -> Unit = {},
) {
    val home = koinViewModel<HomeViewModel>()
    val homeState by home.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cachedHomeSpecies = remember(context) { StartupThemePrefs.readLastHomeSpecies(context) }
    val initiallyOnboarded = remember(storage) { storage.gameStatus().onboarded }
    val ui =
        rememberSaveable(saver = BioController.Saver) {
            BioController(initialRoute = resolveInitialRoute(initiallyOnboarded))
        }
    var world by remember {
        mutableStateOf(loadingNativeWorld(onboarded = initiallyOnboarded))
    }
    val backupModel = backupViewModel()
    val backupState by backupModel.state.collectAsStateWithLifecycle()
    ui.backupWorking = { backupState.working }
    LaunchedEffect(ui.route, backupModel) {
        if (ui.route == "data") backupModel.dispatch(BackupAction.RefreshMetadata)
    }
    ui.nativeHomeSelection = { homeState.selectedTreeId }
    val homeSpecies = homeState.selectedTreeSpecies
    LaunchedEffect(homeSpecies, world.loading, homeState.isLoading) {
        if (!world.loading &&
            !homeState.isLoading
        ) {
            if (homeSpecies.isNotBlank()) {
                StartupThemePrefs.writeLastHomeSpecies(context, homeSpecies)
            }
            withContext(Dispatchers.IO) { HabiTreeLauncherIcon.update(context.applicationContext, homeSpecies) }
        }
    }

    suspend fun refresh() {
        world = withContext(Dispatchers.IO) { nativeWorld(storage) }
        home.dispatch(HomeAction.Refresh)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val activeLanguage = AppLanguageController.activeLanguage
    var previousLanguage by remember { mutableStateOf(activeLanguage) }
    LaunchedEffect(activeLanguage, storage) {
        if (previousLanguage != activeLanguage) {
            previousLanguage = activeLanguage
            storage.notifyLocaleChanged()
        } else if (!world.loading) {
            try {
                refresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.util.Log.w("BioNativeHost", "Language refresh failed", failure)
            }
        }
    }
    LaunchedEffect(storage, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            merge(
                storage.changes.map { Unit },
                flow {
                    while (currentCoroutineContext().isActive) {
                        delay(60_000)
                        emit(Unit)
                    }
                },
            ).conflate()
                .collect {
                    try {
                        refresh()
                        if (!world.onboarded && ui.route == "home") ui.go("onboard", root = true)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        android.util.Log.w("BioNativeHost", "Display refresh failed", failure)
                    }
                }
        }
    }
    LaunchedEffect(storage, lifecycleOwner, context) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            storage.changes.collectLatest {
                try {
                    delay(500)
                    withContext(Dispatchers.IO) {
                        TaskReminders.schedule(context.applicationContext, onlyIfChanged = true)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    android.util.Log.w("BioNativeHost", "Reminder scheduling failed", failure)
                }
            }
        }
    }
    LaunchedEffect(externalTree) {
        externalTree?.let {
            ui.go("tree", it.toString())
            onExternalHandled()
        }
    }
    LaunchedEffect(externalRoute, externalTask) {
        if (externalTask > 0 &&
            externalRoute in listOf("FOCUS", "INSIGHTS")
        ) {
            ui.go(externalRoute.lowercase(), externalTask.toString())
            onExternalHandled()
        }
    }

    BindAndroidBackup(ui, backupModel, backupState, ::refresh)
    BindAndroidSettings(ui, settingsViewModel())
    BindLiveHome(ui, home)
    BioApplication(
        world,
        ui,
        Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        koinInject<HabiTreeRouteRegistry>(),
        refreshWorld = ::refresh,
        home = LiveHome(homeState, home::dispatch),
        initialHomeSpecies = cachedHomeSpecies,
    )
}
