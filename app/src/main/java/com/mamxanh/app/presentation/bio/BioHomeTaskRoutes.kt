package com.mamxanh.app.presentation.bio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.mamxanh.app.core.components.design.*
import com.mamxanh.app.feature.home.domain.model.HomeTaskSummary
import com.mamxanh.app.feature.home.presentation.navigation.HomeRouteContent
import com.mamxanh.app.feature.home.presentation.ui.home.HomeAction
import com.mamxanh.app.feature.home.presentation.ui.home.HomeEvent
import com.mamxanh.app.feature.home.presentation.ui.home.HomeReward
import com.mamxanh.app.feature.home.presentation.ui.home.HomeScreenAction
import com.mamxanh.app.feature.home.presentation.ui.home.HomeScreenState
import com.mamxanh.app.feature.home.presentation.ui.home.HomeState
import com.mamxanh.app.feature.home.presentation.ui.home.HomeViewModel
import com.mamxanh.app.feature.tasks.presentation.ui.list.TaskListAction
import com.mamxanh.app.feature.tasks.presentation.ui.list.TaskListEvent
import com.mamxanh.app.feature.tasks.presentation.ui.list.TaskListItem
import com.mamxanh.app.feature.tasks.presentation.ui.list.TaskListRow
import com.mamxanh.app.feature.tasks.presentation.ui.list.TaskListViewModel
import com.mamxanh.app.feature.tree.domain.repository.AccessorySnapshot
import com.mamxanh.app.feature.tree.presentation.ui.detail.TreeAction
import com.mamxanh.app.feature.tree.presentation.ui.detail.TreeEvent
import com.mamxanh.app.feature.tree.presentation.ui.detail.TreeViewModel
import com.mamxanh.app.feature.tree.presentation.ui.detail.component.TreeHero
import com.mamxanh.app.feature.tree.presentation.ui.detail.component.TreeHeroAction
import com.mamxanh.app.feature.tree.presentation.ui.detail.component.TreeHeroState
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import com.mamxanh.shared.model.lifecycleProfiles
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

internal class LiveHome(
    val state: HomeState,
    val dispatch: (HomeAction) -> Unit,
)

@Composable
internal fun BindLiveHome(
    ui: BioController,
    viewModel: HomeViewModel,
) {
    val tasks = koinViewModel<TaskListViewModel>(key = "home-task-work")
    val trees = koinViewModel<TreeViewModel>(key = "home-tree-care")
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, tasks, trees, lifecycle, ui) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                tasks.events.collect { event ->
                    if (ui.route == "home" && event is TaskListEvent.Feedback) ui.message = event.message
                }
            }
            launch {
                trees.events.collect { event ->
                    if (ui.route == "home" && event is TreeEvent.Feedback) ui.message = event.message
                }
            }
            viewModel.events.collect { event ->
                if (event is HomeEvent.TreeSelected) {
                    if (event.fromPicker && ui.route == "home" && ui.modal == "tree-picker") ui.modal = ""
                } else if (ui.route == "home") {
                    ui.handleHomeEvent(event, tasks, trees)
                }
            }
        }
    }
}

private fun BioController.handleHomeEvent(
    event: HomeEvent,
    tasks: TaskListViewModel,
    trees: TreeViewModel,
) {
    when (event) {
        is HomeEvent.Shortcut -> openHomeShortcut(event.action)
        HomeEvent.ChooseTree -> show("tree-picker")
        is HomeEvent.TreeSelected -> Unit
        HomeEvent.ClaimReward -> tasks.dispatch(TaskListAction.ClaimReward)
        is HomeEvent.OpenTree -> go("tree", event.id.toString())
        is HomeEvent.OpenTask -> go(if (event.startTimer) "focus" else "task", event.id)
        is HomeEvent.CompleteTask -> tasks.dispatch(TaskListAction.Complete(event.id, timer = false))
        is HomeEvent.DecorateTree -> go("tree", event.id.toString(), treeTab = "decor")
        is HomeEvent.WaterTree -> trees.dispatch(TreeAction.Water(event.id))
        is HomeEvent.FertilizeTree -> show("fertilizer-help", event.id.toString())
        is HomeEvent.Feedback -> message = event.message
        HomeEvent.OpenTasks -> go("tasks")
        HomeEvent.OpenGarden -> go("garden")
        HomeEvent.OpenShop -> go("shop")
    }
}

private fun BioController.openHomeShortcut(action: HomeScreenAction) {
    when (action) {
        HomeScreenAction.PickSeed -> show("seed-picker")
        HomeScreenAction.ViewTasks -> go("tasks")
        HomeScreenAction.AddTask -> go("task-new")
        HomeScreenAction.BrowseSeeds -> openSeedPicker(null)
        HomeScreenAction.BrowseAccessories -> openAccessoryShop()
        HomeScreenAction.Review -> go("review")
    }
}

internal fun previewHomeRouteContent(
    world: BioWorld,
    ui: BioController,
    short: Boolean,
): HomeRouteContent {
    val tree = world.tree(ui.selectedHomeTreeId)
    val next =
        world.tasks.firstOrNull {
            !it.b("done") && !it.b("finished") && it.s("lifecycle", "ACTIVE") == "ACTIVE" && it.b("scheduledToday", true)
        }
    val phase = world.data.o("phase")
    return HomeRouteContent(
        state =
            HomeScreenState(
                date = homeDate(world.date),
                completed = phase.i("completed"),
                required = phase.i("required"),
                earned = world.state.i("earned"),
                streak = phase.i("streak"),
            ),
        onAction = ui::openHomeShortcut,
        tree = tree?.let { { BioHero(world, ui, it, true, short) } },
        nextTask = next?.let { { BioTaskRow(it, ui) } },
        reward = if (phase.b("canClaim") && !world.state.b("claimed")) ({ BioReward(world, ui) }) else null,
    )
}

internal fun liveHomeRouteContent(
    date: String,
    short: Boolean,
    busy: Boolean,
    state: HomeState,
    dispatch: (HomeAction) -> Unit,
    accessories: AccessorySnapshot?,
): HomeRouteContent {
    val dashboard = state.dashboard
    val selected = dashboard.trees.firstOrNull { it.id.toString() == state.selectedTreeId }
    return HomeRouteContent(
        state =
            HomeScreenState(
                date = homeDate(date),
                completed = dashboard.completedTasks,
                required = dashboard.totalTasks,
                earned = dashboard.earnedToday,
                streak = dashboard.streak,
                isLoading = state.isLoading,
            ),
        onAction = { dispatch(HomeAction.Shortcut(it)) },
        tree =
            selected?.let {
                {
                    val id = selected.id.toString()
                    val care = selected.status
                    val stageLabel =
                        when {
                            !care.alive -> TextKey.CopyDaKhoHeoA9c1b9
                            care.mature -> TextKey.CopyTruongThanh8c14d7
                            else -> TextKey.CopyDangLon40daab
                        }
                    val caption =
                        when {
                            !care.alive -> TextKey.CopyMamXanhDaDungLai6dabc6
                            care.mature -> TextKey.CopyDaTruongThanh54f165
                            else -> TextKey.CopyDangLonCungBan6913c2
                        }
                    val decoration = accessories?.trees?.firstOrNull { it.id == id }?.decoration
                    TreeHero(
                        TreeHeroState(
                            species = selected.speciesId,
                            name = AppText.plantName(selected.speciesId, selected.name),
                            stageLabel = AppText.text(stageLabel),
                            growthCaption = AppText.text(caption),
                            stage = care.stageIndex + 1,
                            stages = lifecycleProfiles.firstOrNull { it.id == selected.speciesId }?.stageCount ?: 6,
                            progress = care.percentage,
                            home = true,
                            compact = short,
                            dead = !care.alive,
                            watered = care.waterActive,
                            busy = busy,
                            selectedOnHome = true,
                            canBrowseTrees = dashboard.trees.size > 1,
                            accessoryIcon = decoration?.takeIf { accessories?.owns(it) == true }?.let(::accessoryIcon),
                            wateredUntil = care.wateredUntil,
                            fertilizerEndsAt = care.fertilizerEndsAt,
                            activeFertilizerLabel = care.fertilizerLabel,
                            activeBoosterCount = care.activeBoosterCount,
                            boosterEndsAt = care.boosterEndsAt,
                            activeBoosterExpiries = care.activeBoosterExpiries,
                            baseGrowthRateMillis = care.baseGrowthRateMillis,
                            growthMultiplierLabel = care.growthMultiplierLabel,
                            liveGrowth =
                                if (care.sampledAt > 0L) {
                                    com.mamxanh.shared.model.LiveTreeGrowthAnchor(
                                        speciesId = selected.speciesId,
                                        sampledAt = care.sampledAt,
                                        growthUnits = care.growthUnits,
                                        dayUnits = care.dayUnits,
                                        creditedDays = care.creditedDays,
                                        plantedAt = care.plantedAt,
                                        zone = care.zone,
                                        day = care.day,
                                        state =
                                            when {
                                                !care.alive -> com.mamxanh.shared.model.TreeGrowthState.DEAD
                                                care.mature -> com.mamxanh.shared.model.TreeGrowthState.MATURE
                                                else -> com.mamxanh.shared.model.TreeGrowthState.GROWING
                                            },
                                        wateredUntil = care.wateredUntil,
                                        fertilizerId = care.fertilizerId,
                                        fertilizerEndsAt = care.fertilizerEndsAt,
                                        boosterEndsAt = care.activeBoosterExpiries,
                                        stageIndex = care.stageIndex,
                                        stageCount = care.stageCount,
                                        stageProgress = care.stageProgress,
                                        maturedAt = care.maturedAt,
                                        deathAt = care.deathAt,
                                    )
                                } else {
                                    null
                                },
                        ),
                    ) { action ->
                        when (action) {
                            TreeHeroAction.ChooseTree -> dispatch(HomeAction.ChooseTree)
                            TreeHeroAction.OpenTree -> dispatch(HomeAction.OpenTree(selected.id))
                            TreeHeroAction.Water -> dispatch(HomeAction.WaterTree(selected.id))
                            TreeHeroAction.Decorate -> dispatch(HomeAction.DecorateTree(id))
                            TreeHeroAction.PinTree, TreeHeroAction.PreviousTree, TreeHeroAction.NextTree -> Unit
                        }
                    }
                }
            },
        nextTask =
            dashboard.nextTasks.firstOrNull()?.let { task ->
                {
                    val item = task.toTaskListItem()
                    TaskListRow(item, busy, { dispatch(HomeAction.OpenTask(item.id)) }, {
                        dispatch(if (item.timer) HomeAction.OpenTask(item.id, startTimer = true) else HomeAction.CompleteTask(item.id))
                    })
                }
            },
        reward = if (dashboard.canClaimReward) ({ HomeReward(false, true) { dispatch(HomeAction.ClaimReward) } }) else null,
    )
}

private fun homeDate(date: String): String =
    date
        .split('-')
        .takeLast(2)
        .reversed()
        .joinToString("-")

private fun HomeTaskSummary.toTaskListItem(): TaskListItem =
    TaskListItem(
        id = id.toString(),
        title = title,
        category = category,
        minutes = minutes,
        reward =
            when {
                !timer -> 8
                minutes >= 45 -> 20
                minutes >= 20 -> 15
                else -> 10
            },
        done = false,
        timer = timer,
        active = true,
    )
