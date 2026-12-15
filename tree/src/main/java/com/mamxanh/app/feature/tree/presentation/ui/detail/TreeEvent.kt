package com.mamxanh.app.feature.tree.presentation.ui.detail

import com.mamxanh.app.core.presentation.UiEvent

sealed interface TreeEvent : UiEvent {
    data class BrowseTo(
        val fromId: Long,
        val treeId: Long,
        val direction: Int = 1,
    ) : TreeEvent

    data object Back : TreeEvent

    data object OpenAccessoryShop : TreeEvent

    data class OpenAccessory(
        val sku: String,
    ) : TreeEvent

    data object OpenFertilizerShop : TreeEvent

    data class Feedback(
        val message: String,
    ) : TreeEvent

    data class ConfirmDisposition(
        val id: Long,
        val sell: Boolean,
    ) : TreeEvent

    data class Disposed(
        val treeId: Long,
        val message: String,
    ) : TreeEvent
}
