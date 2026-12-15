package com.mamxanh.app.presentation.bio

import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.mamxanh.app.core.components.design.*
import com.mamxanh.app.core.presentation.navigation.HabiTreeNavKey
import com.mamxanh.app.core.presentation.navigation.HabiTreeRouteRegistry
import kotlin.math.roundToInt

private const val ROUTE_SLIDE_DURATION_MS = 300
private const val ROUTE_FADE_DURATION_MS = 220
private const val ENTER_SLIDE_FRACTION = 0.90f
private const val EXIT_SLIDE_FRACTION = 0.35f
private const val ENTER_INITIAL_ALPHA = 0.25f

private class NavTransitionTracker(
    var lastKey: HabiTreeNavKey? = null,
    var lastStackSize: Int = 0,
    var direction: Int = 1,
    var navEpoch: Int = 0,
)

private fun primaryTabIndex(routeId: String?): Int =
    when (routeId) {
        BioRoute.HOME.id -> 0
        BioRoute.TASKS.id -> 1
        BioRoute.GARDEN.id -> 2
        BioRoute.SHOP.id -> 3
        BioRoute.STATS.id -> 4
        else -> -1
    }

private fun directionalSlideTransform(direction: Int): ContentTransform {
    val enterOffset: (Int) -> Int = { fullWidth ->
        (fullWidth * ENTER_SLIDE_FRACTION * direction).roundToInt()
    }
    val exitOffset: (Int) -> Int = { fullWidth ->
        -(fullWidth * EXIT_SLIDE_FRACTION * direction).roundToInt()
    }
    val enter =
        slideInHorizontally(
            animationSpec = tween(ROUTE_SLIDE_DURATION_MS, easing = FastOutSlowInEasing),
            initialOffsetX = enterOffset,
        ) + fadeIn(tween(ROUTE_FADE_DURATION_MS, easing = FastOutSlowInEasing), initialAlpha = ENTER_INITIAL_ALPHA)
    val exit =
        slideOutHorizontally(
            animationSpec = tween(ROUTE_SLIDE_DURATION_MS, easing = FastOutSlowInEasing),
            targetOffsetX = exitOffset,
        ) + fadeOut(tween(ROUTE_FADE_DURATION_MS, easing = FastOutSlowInEasing))
    return enter togetherWith exit
}

@Composable
internal fun BioRouteDisplay(
    world: BioWorld,
    ui: BioController,
    routes: HabiTreeRouteRegistry,
    holders: SaveableStateHolder,
    gutter: Dp,
    topInset: Dp,
    modifier: Modifier = Modifier,
    focusSetupGap: Dp? = null,
) {
    val backStack by remember(ui, routes) { derivedStateOf { ui.backStack.map(routes::keyFor) } }
    val currentKey = backStack.lastOrNull()
    val tracker = remember { NavTransitionTracker() }
    if (currentKey != null && currentKey != tracker.lastKey) {
        val prevKey = tracker.lastKey
        if (prevKey != null) {
            val fromTab = primaryTabIndex(prevKey.routeId)
            val toTab = primaryTabIndex(currentKey.routeId)
            val explicitDirection = ui.consumeSlideDirection()
            tracker.direction =
                when {
                    explicitDirection != null -> explicitDirection
                    fromTab >= 0 && toTab >= 0 && fromTab != toTab -> if (toTab > fromTab) 1 else -1
                    backStack.size < tracker.lastStackSize -> -1
                    else -> 1
                }
            tracker.navEpoch += 1
        }
        tracker.lastKey = currentKey
        tracker.lastStackSize = backStack.size
    }
    val transitionDirection = tracker.direction
    val navEpoch = tracker.navEpoch

    val context = LocalContext.current
    val reducedMotion =
        remember(context) {
            runCatching {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            }.getOrDefault(false)
        }
    val animateTransitions = world.native && !reducedMotion
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = ui::back,
        transitionSpec = {
            if (!animateTransitions) {
                EnterTransition.None togetherWith ExitTransition.None
            } else if ((initialState.key as? HabiTreeNavKey)?.routeId == BioRoute.ONBOARD.id ||
                (targetState.key as? HabiTreeNavKey)?.routeId == BioRoute.ONBOARD.id
            ) {
                fadeIn(tween(ROUTE_FADE_DURATION_MS, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(ROUTE_FADE_DURATION_MS, easing = FastOutSlowInEasing))
            } else {
                directionalSlideTransform(transitionDirection)
            }
        },
        popTransitionSpec = {
            if (animateTransitions) {
                directionalSlideTransform(transitionDirection)
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        predictivePopTransitionSpec = {
            if (animateTransitions) {
                directionalSlideTransform(direction = -1)
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        entryProvider = { destination ->
            NavEntry(destination) {
                holders.SaveableStateProvider(destination.routeId + ":" + destination.argument) {
                    Column(Modifier.fillMaxSize()) {
                        val registeredContent = routes.contentFor(destination)
                        if (destination.routeId == BioRoute.ONBOARD.id) {
                            registeredContent?.invoke(this)
                        } else {
                            val scrollState =
                                rememberScrollState(
                                    if (!world.native && ui.preview.scrollBottom) {
                                        Int.MAX_VALUE
                                    } else {
                                        0
                                    },
                                )
                            val isCurrent = currentKey == destination
                            LaunchedEffect(isCurrent, navEpoch) {
                                if (world.native && isCurrent) {
                                    scrollState.scrollTo(0)
                                }
                            }
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(
                                        start = gutter,
                                        end = gutter,
                                        top = topInset,
                                        bottom = BioShellTokens.ContentBottomInset,
                                    ),
                                verticalArrangement =
                                    Arrangement.spacedBy(
                                        if (destination.routeId == "focus") {
                                            focusSetupGap ?: BioShellTokens.ContentSectionGap
                                        } else {
                                            BioShellTokens.ContentSectionGap
                                        },
                                    ),
                            ) {
                                if (world.loading) {
                                    LinearProgressIndicator(
                                        Modifier.fillMaxWidth(),
                                        color = bp.deep,
                                        trackColor = bp.soft,
                                    )
                                }
                                if (registeredContent != null) {
                                    registeredContent(this)
                                } else if (destination.routeId == BioRoute.MORE.id) {
                                    BioMore(ui)
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}
