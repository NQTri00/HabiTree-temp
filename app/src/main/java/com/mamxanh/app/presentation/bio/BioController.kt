package com.mamxanh.app.presentation.bio

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import com.mamxanh.app.core.presentation.navigation.HabiTreeNavigator
import org.json.JSONObject

@Stable internal class BioController(
    initialRoute: String = "home",
    initialParam: String = "",
    initialModal: String = "",
) {
    private val destinations = mutableStateListOf(BioDestination(initialRoute, initialParam))
    private val navigator = HabiTreeNavigator(destinations)
    val backStack: List<BioDestination> get() = navigator.backStack
    val route: String get() = navigator.current.route.id
    var param: String
        get() = navigator.current.argument
        private set(value) {
            navigator.replaceCurrent(navigator.current.copy(argument = value))
        }
    private var currentModal by mutableStateOf(initialModal)
    var modal: String
        get() = currentModal
        set(value) {
            if (route != "shop" && currentModal.isPlantingDialog() && !value.isPlantingDialog()) {
                preferredPlantingPlot = null
            }
            currentModal = value
            if (value != "discard") pendingDiscard = null
        }
    var modalId by mutableStateOf("")
    var nativeHomeSelection: (() -> String)? = null
    val selectedHomeTreeId: String
        get() = if (isNativeHost) nativeHomeSelection?.invoke() ?: "0" else preview.homeTree.selectedId
    val preview by lazy(LazyThreadSafetyMode.NONE) { BioPreviewState() }
    var pendingTreeTab by mutableStateOf<String?>(null)
    var pendingShopTab by mutableStateOf<String?>(null)
    var message by mutableStateOf("")
    var backupWorking: (() -> Boolean)? = null
    val busy: Boolean get() = if (isNativeHost) backupWorking?.invoke() == true else preview.busy
    var preferredPlantingPlot by mutableStateOf<Int?>(null)
        private set
    var accessoryTargetArgument by mutableStateOf("")
        private set

    var pendingSlideDirection: Int? = null
        private set

    fun consumeSlideDirection(): Int? {
        val dir = pendingSlideDirection
        pendingSlideDirection = null
        return dir
    }

    fun browseTree(
        from: String,
        to: String,
        direction: Int = 1,
    ) {
        if (route == "tree" && param == from) {
            pendingSlideDirection = direction
            param = to
        }
    }

    fun openSeedPicker(plot: Int?) {
        preferredPlantingPlot = plot
        if (!isNativeHost) preview.plantingSelection.select(plot?.toString().orEmpty())
        show("seed-picker")
    }

    fun openSeedShop() {
        if (modal != "seed-picker") return
        val plot = preferredPlantingPlot
        requestShopTab("seeds")
        go("shop")
        if (route == "shop") preferredPlantingPlot = plot
    }

    private fun String.isPlantingDialog(): Boolean = this == "seed-picker" || this == "plant"

    fun openAccessory(
        sku: String,
        target: String,
    ) {
        if (isNativeHost) {
            accessoryTargetArgument = target.ifBlank { accessoryTargetArgument.ifBlank { selectedHomeTreeId } }
        } else {
            preview.shopSelection.targetTree = target.ifBlank { preview.shopSelection.targetTree.ifBlank { selectedHomeTreeId } }
        }
        show("accessory", sku)
    }

    fun resetShopContext() {
        preferredPlantingPlot = null
        accessoryTargetArgument = ""
        if (!isNativeHost) {
            preview.shopSelection.targetTree = ""
            preview.plantingSelection.clear()
        }
    }

    var plantingBusy: (() -> Boolean)? = null
    var shopBuying: (() -> Boolean)? = null
    var dismissModal: (() -> Unit)? = null
    var taskFormNavigation: TaskFormNavigation? = null
    private val taskFormDirty: Boolean
        get() = if (isNativeHost) taskFormNavigation?.isDirty?.invoke() == true else preview.taskDraft.isDirty
    private val taskFormBusy: Boolean get() = taskFormNavigation?.isBusy?.invoke() == true
    private var pendingDiscard: DiscardNavigation? = null
    var isNativeHost = false

    var onLeaveFocus: (() -> Unit)? = null

    private fun pauseFocus() {
        if (route == "focus") onLeaveFocus?.invoke()
    }

    private fun saved(): String {
        val deferred = pendingDiscard
        val open = deferred as? DiscardNavigation.Open
        return json(
            "route" to route,
            "param" to param,
            "modal" to modal,
            "modalId" to modalId,
            "treeTabRequest" to pendingTreeTab.orEmpty(),
            "shopTabRequest" to pendingShopTab.orEmpty(),
            "targetTree" to accessoryTargetArgument,
            "plot" to preferredPlantingPlot?.toString().orEmpty(),
            "pendingRoute" to
                deferred
                    ?.destination
                    ?.route
                    ?.id
                    .orEmpty(),
            "pendingParam" to deferred?.destination?.argument.orEmpty(),
            "pendingBack" to (deferred is DiscardNavigation.Back),
            "pendingRoot" to (open?.replaceStack == true),
            "pendingDiscardTreeTab" to open?.treeTab.orEmpty(),
            "history" to
                org.json.JSONArray().apply {
                    destinations
                        .dropLast(
                            1,
                        ).forEach { put(org.json.JSONArray(listOf(it.route.id, it.argument))) }
                },
        ).toString()
    }

    companion object {
        val Saver =
            Saver<BioController, String>(save = { it.saved() }, restore = { raw ->
                runCatching {
                    val s = JSONObject(raw)
                    BioController(s.s("route", "home"), s.s("param"), s.s("modal").takeUnless { it == "confirm-import" }.orEmpty()).apply {
                        modalId = s.s("modalId")
                        accessoryTargetArgument = s.s("targetTree")
                        preferredPlantingPlot = s.s("plot").toIntOrNull().takeIf { route == "shop" || modal.isPlantingDialog() }
                        if (modal == "discard") {
                            val destination = BioDestination(s.s("pendingRoute", "tasks"), s.s("pendingParam"))
                            pendingDiscard =
                                if (s.b("pendingBack")) {
                                    DiscardNavigation.Back(destination)
                                } else {
                                    DiscardNavigation.Open(destination, s.b("pendingRoot"), s.s("pendingDiscardTreeTab").ifBlank { null })
                                }
                        }
                        val savedTabs = s.o("tabs")
                        pendingTreeTab = s.s("treeTabRequest", savedTabs.s("tree")).ifBlank { null }
                        pendingShopTab = s.s("shopTabRequest", savedTabs.s("shop")).ifBlank { null }
                        val entries = s.a("history")
                        repeat(entries.length()) {
                            val entry = entries.getJSONArray(it)
                            destinations.add(it, BioDestination(entry.optString(0), entry.optString(1)))
                        }
                    }
                }.getOrElse { BioController() }
            })
    }

    fun openAccessoryShop(tree: String = "") {
        openTreeShop("accessories", tree.ifBlank { selectedHomeTreeId })
    }

    fun openCareShop(tree: String) {
        openTreeShop("care", tree)
    }

    private fun openTreeShop(
        tab: String,
        tree: String,
    ) {
        requestShopTab(tab)
        if (isNativeHost) accessoryTargetArgument = tree else preview.shopSelection.targetTree = tree
        go("shop", tree)
    }

    fun requestShopTab(tab: String) {
        if (isNativeHost) pendingShopTab = tab else preview.shopSelection.shopTab = tab
    }

    fun go(
        next: String,
        id: String = "",
        root: Boolean = false,
        treeTab: String? = null,
    ) {
        if (route == "task-new" && taskFormBusy) return
        if (route == "task-new" &&
            taskFormDirty &&
            (next != route || id != param)
        ) {
            pendingDiscard = DiscardNavigation.Open(BioDestination(next, id), root, treeTab)
            show("discard")
            return
        }
        if (next != route)pauseFocus()
        if (!isNativeHost && next == "focus" && id.isNotBlank() && (route != "focus" || id != param)) {
            preview.taskSelection.clearFocus()
        }
        navigator.goTo(BioDestination(next, id), replaceStack = root)
        preferredPlantingPlot = null
        modal = ""
        message = ""
        if (next == "tree") {
            if (isNativeHost) pendingTreeTab = treeTab ?: "care" else preview.treeDetail.open(treeTab)
        }
        if (!isNativeHost && next == "task-new") preview.clearFields()
    }

    fun back() {
        if (busy || (route == "task-new" && taskFormBusy) || plantingBusy?.invoke() == true || shopBuying?.invoke() == true) return
        if (modal.isNotBlank()) {
            val dismiss = dismissModal
            if (dismiss != null) dismiss() else modal = ""
            return
        }
        if (route == "task-new" && taskFormDirty) {
            pendingDiscard = DiscardNavigation.Back(navigator.previous ?: BioDestination(BioRoute.TASKS))
            show("discard")
            return
        }
        pauseFocus()
        preferredPlantingPlot = null
        navigator.goBack(BioDestination(BioRoute.HOME))
    }

    fun discard() {
        val deferred = pendingDiscard ?: return
        if (isNativeHost) {
            taskFormNavigation?.discard?.invoke()
        } else {
            preview.clearFields()
        }
        modal = ""
        when (deferred) {
            is DiscardNavigation.Back -> navigator.goBack(deferred.destination)
            is DiscardNavigation.Open -> {
                if (!deferred.replaceStack) navigator.goBack(BioDestination(BioRoute.HOME))
                go(deferred.destination.route.id, deferred.destination.argument, root = deferred.replaceStack, treeTab = deferred.treeTab)
            }
        }
    }

    fun show(
        type: String,
        id: String = "",
    ) {
        modal = type
        modalId = id
        if (!isNativeHost) {
            preview.modalMessage = ""
            preview.shopSelection.updateQuantity(1)
        }
        message = ""
    }

    fun result(result: BioResult) {
        if (!isNativeHost) {
            preview.busy = false
            preview.purchase = null
        }
        if (result.success) {
            modal = ""
            if (result.route.isNotBlank()) {
                if (!isNativeHost && route == "task-new") {
                    preview.clearFields()
                }
                go(result.route, result.param, root = result.route in listOf("home", "tasks", "garden", "shop", "stats"))
            }
            if (result.message.isNotBlank()) {
                message =
                    result.message
            }
        } else if (!isNativeHost && modal.isNotBlank()) {
            preview.modalMessage = result.message
        } else {
            message = result.message
        }
    }

    fun selectPreviewTree(id: String) {
        if (isNativeHost) return
        preview.homeTree.selectedId = id
        modal = ""
    }

    fun browsePreviewTree(
        ids: List<String>,
        forward: Boolean,
    ) {
        if (isNativeHost) return
        val current = ids.indexOf(param).coerceAtLeast(0)
        if (ids.isNotEmpty()) {
            param = ids[(current + (if (forward) 1 else ids.size - 1)) % ids.size]
        }
    }
}

private sealed interface DiscardNavigation {
    val destination: BioDestination

    data class Back(
        override val destination: BioDestination,
    ) : DiscardNavigation

    data class Open(
        override val destination: BioDestination,
        val replaceStack: Boolean,
        val treeTab: String?,
    ) : DiscardNavigation
}
