package com.mamxanh.app.presentation.bio

import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.mamxanh.app.feature.garden.presentation.navigation.GardenRouteContent
import com.mamxanh.app.feature.garden.presentation.ui.garden.GardenAction
import com.mamxanh.app.feature.garden.presentation.ui.garden.GardenEvent
import com.mamxanh.app.feature.garden.presentation.ui.garden.GardenIntent
import com.mamxanh.app.feature.garden.presentation.ui.garden.GardenViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun liveGardenRouteContent(
    refresh: LiveDataVersion,
    ui: BioController,
): GardenRouteContent {
    val model = koinViewModel<GardenViewModel>()
    val state by model.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var lastSyncedRevision by remember(model) { mutableStateOf<Long?>(null) }
    var lastCollectionSyncRevision by remember(model) { mutableStateOf<Long?>(null) }
    val active = ui.route == "garden"
    LaunchedEffect(model, refresh, active) {
        if (!refresh.loading && (lastSyncedRevision == null || (active && lastSyncedRevision != refresh.revision))) {
            lastSyncedRevision = refresh.revision
            model.dispatch(GardenIntent.Refresh)
        }
    }
    LaunchedEffect(model, ui.route, refresh.revision, refresh.loading) {
        if (ui.route == "garden" && !refresh.loading && lastCollectionSyncRevision != refresh.revision) {
            lastCollectionSyncRevision = refresh.revision
            model.dispatch(GardenIntent.SynchronizeCollection)
        }
    }
    LaunchedEffect(model, lifecycle, ui) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.events.collect { event ->
                if (ui.route != "garden") return@collect
                when (event) {
                    GardenEvent.OpenInventory -> ui.go("inventory")
                    GardenEvent.OpenCatalog -> ui.go("encyclopedia")
                    GardenEvent.OpenShop -> ui.go("shop")
                    GardenEvent.ConfirmWaterAll -> ui.show("water-all")
                    is GardenEvent.ConfirmUnlock -> ui.show("unlock", event.plotId.toString())
                    is GardenEvent.OpenTree -> ui.go("tree", event.id.toString())
                    is GardenEvent.PickSeed -> {
                        ui.openSeedPicker(event.plotId)
                    }
                    is GardenEvent.MutationFinished -> {
                        val matchesConfirmation =
                            when (val action = event.action) {
                                is GardenIntent.UnlockPlot -> ui.modal == "unlock" && ui.modalId == action.plotId.toString()
                                is GardenIntent.WaterAll -> ui.modal == "water-all"
                                else -> false
                            }
                        if (matchesConfirmation && event.success) ui.modal = ""
                        ui.message = event.message
                    }
                    GardenEvent.DataChanged -> Unit
                }
            }
        }
    }
    if (state.isLoading && ui.route == "garden") LinearProgressIndicator()
    return GardenRouteContent(
        state.display(),
    ) gardenAction@{ action ->
        if (ui.route != "garden" || ui.modal.isNotBlank()) return@gardenAction
        model.dispatch(
            when (action) {
                GardenAction.Inventory -> GardenIntent.OpenInventory
                GardenAction.Encyclopedia -> GardenIntent.OpenCatalog
                GardenAction.WaterAll -> GardenIntent.ConfirmWaterAll
                GardenAction.PickSeed -> GardenIntent.PickSeed
                is GardenAction.Filter -> GardenIntent.Filter(action.value)
                is GardenAction.Plot -> GardenIntent.SelectPlot(action.value.number)
            },
        )
    }
}
