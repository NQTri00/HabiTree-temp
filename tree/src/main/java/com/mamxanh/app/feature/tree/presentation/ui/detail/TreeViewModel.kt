package com.mamxanh.app.feature.tree.presentation.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mamxanh.app.core.domain.RepositoryResult
import com.mamxanh.app.core.presentation.BaseViewModel
import com.mamxanh.app.feature.tree.domain.repository.TreeCareReceipt
import com.mamxanh.app.feature.tree.domain.repository.TreeDetailRepository
import com.mamxanh.app.feature.tree.domain.repository.TreeRepository
import com.mamxanh.app.feature.tree.domain.repository.WateringOutcome
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TreeViewModel(
    private val repository: TreeRepository,
    private val savedState: SavedStateHandle,
    private val details: TreeDetailRepository,
) : BaseViewModel<TreeState, TreeEvent, TreeAction>(
        initialState = TreeState(tab = savedState["treeTab"] ?: "care"),
    ) {
    val uiState get() = state
    val effects get() = events

    private var loadJob: Job? = null

    override fun handleAction(action: TreeAction) {
        val intent = action
        when (intent) {
            is TreeAction.Browse -> {
                val current = state.value
                val detail = current.detailsById[intent.currentId] ?: current.detail?.takeIf { it.id == intent.currentId } ?: return
                val ids = detail.treeIds
                val index = ids.indexOf(intent.currentId)
                if (!current.isLoading && ids.size > 1 && index >= 0) {
                    val offset = if (intent.forward) 1 else ids.lastIndex
                    val direction = if (intent.forward) 1 else -1
                    viewModelScope.launch {
                        emitEvent(TreeEvent.BrowseTo(intent.currentId, ids[(index + offset) % ids.size], direction))
                    }
                }
                return
            }
            is TreeAction.Load -> {
                load(intent.id)
                return
            }
            is TreeAction.SelectTab -> {
                savedState["treeTab"] = intent.value
                mutableState.value = state.value.copy(tab = intent.value)
                return
            }
            TreeAction.Back -> {
                if (mutableState.value.isPanelExpanded) {
                    mutableState.value = mutableState.value.copy(isPanelExpanded = false)
                } else {
                    viewModelScope.launch { emitEvent(TreeEvent.Back) }
                }
                return
            }
            is TreeAction.SetPanelExpanded -> {
                mutableState.value = mutableState.value.copy(isPanelExpanded = intent.expanded)
                return
            }
            is TreeAction.DismissDisposition -> {
                val current = state.value
                if (!current.isLoading && current.dispositionId == intent.id && current.selling == intent.sell) {
                    mutableState.value = current.copy(dispositionId = null, quote = null, actionKey = "", dispositionError = "")
                }
                return
            }
            TreeAction.OpenAccessoryShop -> {
                viewModelScope.launch { emitEvent(TreeEvent.OpenAccessoryShop) }
                return
            }
            is TreeAction.OpenAccessory -> {
                viewModelScope.launch { emitEvent(TreeEvent.OpenAccessory(intent.sku)) }
                return
            }
            TreeAction.OpenFertilizerShop -> {
                viewModelScope.launch { emitEvent(TreeEvent.OpenFertilizerShop) }
                return
            }
            else -> Unit
        }
        if (mutableState.value.isLoading)return
        val pending = mutableState.value
        if (intent is TreeAction.Dispose &&
            (pending.dispositionId != intent.id || pending.selling != intent.sell || pending.quote == null || pending.actionKey.isBlank())
        ) {
            return
        }
        mutableState.value = pending.copy(isLoading = true, dispositionError = "")
        viewModelScope.launch {
            try {
                if (intent is TreeAction.AskDisposition) {
                    val quote =
                        if (intent.sell) {
                            withContext(Dispatchers.IO) { repository.saleQuote(intent.id) }
                        } else {
                            success(TextKey.CopyDonCayKhongHoanXuHoacHatCdff29)
                        }
                    when (quote) {
                        is RepositoryResult.Success -> {
                            mutableState.value =
                                mutableState.value.copy(
                                    dispositionId = intent.id,
                                    selling = intent.sell,
                                    quote = quote.value,
                                    actionKey =
                                        java.util.UUID
                                            .randomUUID()
                                            .toString(),
                                )
                            if (intent.openDialog) emitEvent(TreeEvent.ConfirmDisposition(intent.id, intent.sell))
                        }
                        is RepositoryResult.Error -> publishError(intent, quote.message)
                    }
                    return@launch
                }
                val result =
                    withContext(Dispatchers.IO) {
                        when (intent) {
                            is TreeAction.Water ->
                                when (repository.water(intent.id)) {
                                    WateringOutcome.Watered -> success(TextKey.CopyDaTuoiCayMienPhiC84ab7)
                                    WateringOutcome.AlreadyWatered -> failure(TextKey.CopyCayDaDuNuoc66849f)
                                    WateringOutcome.Dead -> failure(TextKey.CopyCayDaKhoHeo9c0717)
                                    WateringOutcome.ClockChanged,
                                    WateringOutcome.MissingTree,
                                    -> failure(TextKey.CopyChuaTheTuoiCayB8c05f)
                                }
                            is TreeAction.Fertilize -> repository.applyFertilizer(intent.id, intent.tier)
                            is TreeAction.Decorate -> {
                                repository.decorate(intent.id, intent.decoration)
                                success(TextKey.CopyDaCapNhatTrangTri472665)
                            }
                            is TreeAction.Unequip ->
                                when (val outcome = repository.unequipAccessory(intent.id)) {
                                    is RepositoryResult.Success -> RepositoryResult.Success(TreeCareReceipt(outcome.value))
                                    is RepositoryResult.Error -> outcome
                                }
                            is TreeAction.Dispose ->
                                repository.dispose(
                                    intent.id,
                                    intent.sell,
                                    pending.actionKey,
                                )
                            TreeAction.ConfirmDisposition ->
                                pending.dispositionId?.let {
                                    repository.dispose(it, pending.selling, pending.actionKey)
                                } ?: failure(TextKey.CopyChonCayTruoc84691e)
                            else -> failure(TextKey.CopyKhongCoThaoTac432536)
                        }
                    }
                when (result) {
                    is RepositoryResult.Success -> {
                        if (intent == TreeAction.ConfirmDisposition) {
                            mutableState.value = mutableState.value.copy(dispositionId = null, quote = null, isPanelExpanded = false)
                            emitEvent(TreeEvent.Back)
                        }
                        if (intent is TreeAction.Dispose) {
                            mutableState.value = state.value.copy(dispositionId = null, quote = null, actionKey = "")
                            emitEvent(TreeEvent.Disposed(intent.id, result.value.message))
                        } else {
                            emitEvent(TreeEvent.Feedback(result.value.message))
                        }
                    }
                    is RepositoryResult.Error -> publishError(intent, result.message)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                publishError(intent, AppText.text(TextKey.CopyChuaTheCapNhatVuiLongThuLai42c8ac))
            } finally {
                mutableState.value = mutableState.value.copy(isLoading = false)
            }
        }
    }

    private fun load(id: Long) {
        loadJob?.cancel()
        val cached = state.value.detailsById[id]
        if (cached != null) {
            mutableState.value = state.value.copy(detail = cached, loadingDetailId = null)
        } else {
            mutableState.value = state.value.copy(loadingDetailId = id)
        }
        loadJob =
            viewModelScope.launch {
                try {
                    val (all, detail) =
                        withContext(Dispatchers.IO) {
                            val loadedAll = details.loadAll()
                            if (loadedAll.isNotEmpty()) {
                                loadedAll to loadedAll[id]
                            } else {
                                emptyMap<Long, com.mamxanh.app.feature.tree.domain.repository.TreeDetailRecord>() to details.load(id)
                            }
                        }
                    val updatedMap =
                        when {
                            all.isNotEmpty() -> all
                            detail != null -> state.value.detailsById + (id to detail)
                            else -> state.value.detailsById - id
                        }
                    mutableState.value =
                        state.value.copy(
                            detail = detail,
                            detailsById = updatedMap,
                            loadedDetailIds = state.value.loadedDetailIds + updatedMap.keys + id,
                            loadingDetailId = if (state.value.loadingDetailId == id) null else state.value.loadingDetailId,
                        )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    mutableState.value =
                        state.value.copy(
                            loadingDetailId = if (state.value.loadingDetailId == id) null else state.value.loadingDetailId,
                        )
                    emitEvent(TreeEvent.Feedback(AppText.text(TextKey.CopyChuaTheCapNhatVuiLongThuLai42c8ac)))
                }
            }
    }

    private fun success(key: TextKey) = RepositoryResult.Success(TreeCareReceipt(AppText.text(key)))

    private suspend fun publishError(
        action: TreeAction,
        message: String,
    ) {
        when {
            action is TreeAction.Dispose -> mutableState.value = state.value.copy(dispositionError = message)
            action is TreeAction.AskDisposition && !action.openDialog ->
                mutableState.value =
                    state.value.copy(
                        dispositionId = action.id,
                        selling = action.sell,
                        quote = null,
                        actionKey = "",
                        dispositionError = message,
                    )
            else -> emitEvent(TreeEvent.Feedback(message))
        }
    }

    private fun failure(key: TextKey) = RepositoryResult.Error(AppText.text(key))
}
