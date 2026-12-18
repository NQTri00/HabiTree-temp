package com.mamxanh.app.presentation.bio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.mamxanh.app.BuildConfig
import com.mamxanh.app.core.components.design.*
import com.mamxanh.app.core.components.localization.AppLanguageController
import com.mamxanh.app.feature.shop.presentation.ui.shop.CoinStoreScreen
import com.mamxanh.app.core.presentation.navigation.HabiTreeRouteRegistry
import com.mamxanh.app.di.previewRouteRegistry
import com.mamxanh.shared.localization.AppLanguage
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey

@Composable internal fun BioApplication(
    world: BioWorld,
    ui: BioController =
        remember {
            BioController()
        },
    modifier: Modifier = Modifier,
    routes: HabiTreeRouteRegistry = previewRouteRegistry,
    refreshWorld: suspend () -> Unit = {},
    home: LiveHome? = null,
    initialHomeSpecies: String = "",
) {
    ui.isNativeHost = world.native
    val liveDataVersion = world.liveDataVersion
    val livePlanting = if (world.native) bindLivePlanting(liveDataVersion, ui) else null
    val accessoryCatalog =
        if (world.native && ui.route in setOf("home", "shop", "inventory", "tree")) {
            bindLiveAccessoryCatalog(liveDataVersion, ui.modal)
        } else {
            null
        }
    val liveCatalog = if (world.native) bindLiveCatalog(liveDataVersion, ui) else null
    val liveShop = if (world.native) bindLiveShop(liveDataVersion, ui) else null
    val liveTree = if (world.native) bindLiveTree(liveDataVersion, ui) else null
    val liveInsights = if (world.native) bindLiveInsights(liveDataVersion, ui) else null
    val liveRest = if (world.native) bindLiveRest(liveDataVersion, ui) else null
    val liveJournal = if (world.native) bindLiveJournal(ui, liveDataVersion) else null
    val liveForm = if (world.native && ui.route == "task-new") bindLiveTaskForm(ui) else null
    val liveTemplates = if (world.native && ui.route == "templates") bindLiveTemplates(ui) else null
    val liveFocus = if (world.native && ui.route == "focus") bindLiveFocus(ui) else null
    val holders = rememberSaveableStateHolder()
    val primary = ui.route in listOf("home", "tasks", "garden", "shop", "stats")
    val inspection = LocalInspectionMode.current
    LaunchedEffect(ui.message) {
        if (ui.message.isNotBlank()) {
            kotlinx.coroutines.delay(BioShellTokens.FEEDBACK_DURATION_MILLIS)
            ui.message = ""
        }
    }
    val liveHome = if (world.native) requireNotNull(home) else null
    val homeSpecies =
        if (world.native) {
            liveHome?.state?.selectedTreeSpecies?.ifBlank { initialHomeSpecies } ?: initialHomeSpecies
        } else {
            world.treeSpecies(ui.selectedHomeTreeId).orEmpty()
        }
    val viewedTreeSpecies =
        if (ui.route == "tree") {
            if (world.native) {
                val id = ui.param.toLongOrNull()
                val detail =
                    id?.let { liveTree?.state?.detailsById?.get(it) }
                        ?: liveTree?.state?.detail?.takeIf { it.id.toString() == ui.param }
                detail?.speciesId.orEmpty()
            } else {
                world.treeSpecies(ui.param).orEmpty()
            }
        } else {
            ""
        }
    val themeSpecies = viewedTreeSpecies.ifBlank { homeSpecies }
    val hasFocusSession =
        if (world.native) {
            liveFocus?.hasSession == true
        } else {
            val focus = world.state.o("focus")
            focus.s("id").isNotBlank()
        }
    CompositionLocalProvider(
        LocalPlantReviewEnabled provides (BuildConfig.FULL_ACCESS_REVIEW_CONTROLS && !inspection),
    ) {
        BioTheme(themeSpecies) {
            BoxWithConstraints(modifier.fillMaxSize().background(bp.bg)) {
                val gutter =
                    when {
                        maxWidth < BioShellTokens.NarrowWidth -> BioShellTokens.NarrowGutter
                        maxWidth >= BioShellTokens.WideWidth -> BioShellTokens.WideGutter
                        else -> BioShellTokens.StandardGutter
                    }
                val compactScreen = maxHeight < BioShellTokens.CompactHeight
                val shortScreen = maxHeight < BioShellTokens.ShortHeight
                val inlineLandscapeFocus =
                    compactScreen &&
                        maxWidth >= BioShellTokens.FocusSideBySideWidth &&
                        ui.route == "focus" &&
                        !hasFocusSession
                val topInset =
                    when {
                        inlineLandscapeFocus -> BioShellTokens.CompactFocusTopInset
                        compactScreen -> BioShellTokens.CompactTopInset
                        maxWidth < BioShellTokens.NarrowWidth -> BioShellTokens.NarrowTopInset
                        else -> BioShellTokens.StandardTopInset
                    }
                val compactActions = compactScreen && ui.route in listOf("task-new", "templates", "focus")
                val actionDockVisible = compactActions && !inlineLandscapeFocus
                val navigationVisible = ui.route !in listOf("onboard", "data") && !compactActions
                BioRouteBindings(
                    world = world,
                    ui = ui,
                    liveDataVersion = liveDataVersion,
                    liveHome = liveHome,
                    liveCatalog = liveCatalog,
                    liveShop = liveShop,
                    liveJournal = liveJournal,
                    liveTree = liveTree,
                    liveInsights = liveInsights,
                    liveRest = liveRest,
                    liveForm = liveForm,
                    liveTemplates = liveTemplates,
                    liveFocus = liveFocus,
                    accessoryCatalog = accessoryCatalog,
                    gutter = gutter,
                    compactScreen = compactScreen,
                    shortScreen = shortScreen,
                    actionDockVisible = actionDockVisible,
                    refreshWorld = refreshWorld,
                ) {
                    var coinStoreOpen by remember { mutableStateOf(false) }
                    val headerCoins =
                        if (!world.native || !world.loading) {
                            world.coins
                        } else {
                            liveHome
                                ?.state
                                ?.takeUnless { it.isLoading }
                                ?.dashboard
                                ?.coins
                                ?: liveShop
                                    ?.state
                                    ?.takeUnless { it.isLoading }
                                    ?.wallet
                                    ?.coins
                                ?: world.coins
                        }
                    val screenSemantics = if (ui.modal.isBlank() && !coinStoreOpen) Modifier else Modifier.clearAndSetSemantics { }
                    Column(Modifier.fillMaxSize().then(screenSemantics)) {
                        val title =
                            if (ui.route ==
                                "task-new"
                            ) {
                                if (ui.param.isBlank()) {
                                    AppText.text(TextKey.CopyThemViecC371c2)
                                } else {
                                    AppText.text(TextKey.CopySuaViec55ba70)
                                }
                            } else {
                                bioRoutes[ui.route]
                                    ?: AppText.text(TextKey.CopyMamXanh7d3324)
                            }
                        val headerContext = LocalContext.current
                        val onboardTrailing: (@Composable () -> Unit)? =
                            if (ui.route == "onboard") {
                                {
                                    val isEnglish = AppLanguageController.activeLanguage == AppLanguage.English
                                    val pillShape = RoundedCornerShape(AppDimensions.Dp30)
                                    Row(
                                        Modifier
                                            .heightIn(min = AppDimensions.Dp36)
                                            .background(bp.surface, pillShape)
                                            .border(AppDimensions.Dp1, bp.line, pillShape)
                                            .clickable {
                                                val next = if (isEnglish) AppLanguage.Vietnamese.tag else AppLanguage.English.tag
                                                AppLanguageController.select(headerContext, next)
                                            }.padding(AppDimensions.Dp3),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp2),
                                    ) {
                                        Box(
                                            Modifier
                                                .background(if (!isEnglish) bp.accent else AppColors.Transparent, pillShape)
                                                .padding(horizontal = AppDimensions.Dp8, vertical = AppDimensions.Dp4),
                                        ) {
                                            Bt(
                                                "VI",
                                                size = AppTypography.SIZE_11,
                                                semi = true,
                                                tint = if (!isEnglish) bp.deep else bp.muted,
                                            )
                                        }
                                        Box(
                                            Modifier
                                                .background(if (isEnglish) bp.accent else AppColors.Transparent, pillShape)
                                                .padding(horizontal = AppDimensions.Dp8, vertical = AppDimensions.Dp4),
                                        ) {
                                            Bt("EN", size = AppTypography.SIZE_11, semi = true, tint = if (isEnglish) bp.deep else bp.muted)
                                        }
                                    }
                                }
                            } else {
                                null
                            }
                        BioHeader(
                            title,
                            headerCoins,
                            primary,
                            { ui.back() },
                            { ui.go("more") },
                            showWallet = ui.route != "onboard",
                            onOpenCoinStore = if (ui.route != "onboard") ({ coinStoreOpen = true }) else null,
                            trailing = onboardTrailing,
                        )
                        if (ui.busy)LinearProgressIndicator(Modifier.fillMaxWidth(), color = bp.deep, trackColor = bp.soft)
                        BioRouteDisplay(
                            world,
                            ui,
                            routes,
                            holders,
                            gutter,
                            topInset,
                            Modifier.weight(1f).fillMaxWidth(),
                            focusSetupGap = if (inlineLandscapeFocus) BioShellTokens.CompactFocusSectionGap else null,
                        )
                        if (actionDockVisible) {
                            BioActionDock {
                                when (ui.route) {
                                    "task-new" -> if (world.native) requireNotNull(liveForm).Actions() else BioTaskFormActions(world, ui)
                                    "templates" -> if (world.native) requireNotNull(liveTemplates).Actions() else BioTemplateActions(ui)
                                    "focus" ->
                                        if (world.native) {
                                            requireNotNull(liveFocus).Actions(liveDataVersion.loading)
                                        } else {
                                            BioFocusActions(world, ui)
                                        }
                                    else -> Unit
                                }
                            }
                        }
                        if (navigationVisible) {
                            BioNav(ui.route) {
                                if (it == "shop") {
                                    ui.resetShopContext()
                                }
                                ui.go(it, root = true)
                            }
                        }
                    }
                    if (ui.message.isNotBlank() && ui.modal.isBlank()) {
                        val bottom =
                            if (actionDockVisible ||
                                navigationVisible
                            ) {
                                BioShellTokens.FeedbackAboveDockInset
                            } else {
                                BioShellTokens.FeedbackBottomInset
                            }
                        BioToast(
                            ui.message,
                            { ui.message = "" },
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(start = BioShellTokens.FeedbackSideInset, end = BioShellTokens.FeedbackSideInset, bottom = bottom),
                        )
                    }
                    if (ui.modal.isNotBlank()) {
                        CompositionLocalProvider(LocalBioButtonSize provides AppTypography.SIZE_13) {
                            BioModal(world, ui, livePlanting, liveShop, liveHome, activeFocus = liveFocus)
                        }
                    }
                    if (coinStoreOpen) {
                        CoinStoreScreen(
                            coins = headerCoins,
                            onClose = { coinStoreOpen = false },
                        )
                        if (!inspection) {
                            BackHandler(enabled = true) { coinStoreOpen = false }
                        }
                    }
                }
            }
        }
    }
    if (!inspection)BackHandler(enabled = ui.modal.isNotBlank() || ui.route != "home") { ui.back() }
}

@Preview(name = "Application shell", widthDp = 375, heightDp = 812)
@Preview(name = "Application shell landscape", widthDp = 844, heightDp = 390)
@Composable
private fun BioApplicationShellPreview() {
    BioReferenceSurface("home")
}
