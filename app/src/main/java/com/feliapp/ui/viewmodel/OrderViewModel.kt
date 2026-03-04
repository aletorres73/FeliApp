package com.feliapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.usescases.order.AddProductToOrderDraftUseCase
import com.feliapp.domain.usescases.order.ClearOrderDraftUseCase
import com.feliapp.domain.usescases.order.CommitOrderUseCase
import com.feliapp.domain.usescases.order.ObserveOrderDraftUseCase
import com.feliapp.domain.usescases.order.RemoveProductFromOrderDraftUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OrderViewModel @Inject constructor(
    private val addItem: AddProductToOrderDraftUseCase,
    private val removeItem: RemoveProductFromOrderDraftUseCase,
    private val observeDraft: ObserveOrderDraftUseCase,
    private val clearDraft: ClearOrderDraftUseCase,
    private val commit: CommitOrderUseCase
) : ViewModel() {

    data class UiState(
        val draft: OrderDraft = OrderDraft(),
        val loading: Boolean = false,
        val message: String? = null,
        val draftIsNotEmpty: Boolean = draft.items.isNotEmpty(),
        val isStockScreen: Boolean = true,
        val overlay: OrderOverlay = OrderOverlay.None
    )

    sealed interface OrderOverlay {
        data object None : OrderOverlay
        data class ConfirmDelete(val draft: OrderDraft) : OrderOverlay
        data object Error : OrderOverlay
        data object BackToStock : OrderOverlay
        data class ConfirmOrder(val payStatus: OrderPayStatus, val total: Float = 0f) : OrderOverlay
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            observeDraft().collect { draftFlow ->
                _state.update {
                    it.copy(
                        draft = draftFlow,
                        draftIsNotEmpty = draftFlow.items.isNotEmpty()
                    )
                }
                Log.i("OrderViewModel", "addProduct: ${_state.value.draft}")
                Log.i("OrderViewModel", "draftIsNotEmpty: ${_state.value.draftIsNotEmpty}")
            }
        }
    }

    fun addProduct(product: Product, quantity: Float) {
        viewModelScope.launch {
            addItem(product, _state.value.draft, quantity)
        }
    }


    fun removeProduct(productId: String) {
        viewModelScope.launch {
            removeItem(_state.value.draft, productId)
        }
    }

    fun clearOrder() {
        viewModelScope.launch {
            clearDraft()
            clearOverlay()
        }
    }

    fun onDeleteOrder() {
        _state.update {
            it.copy(overlay = OrderOverlay.ConfirmDelete(_state.value.draft))
        }
    }

    fun onConfirmOrder(payStatus: OrderPayStatus) {
        _state.update {
            it.copy(overlay = OrderOverlay.ConfirmOrder(payStatus, _state.value.draft.total))
        }
    }

    fun commitOrder(
        payStatus: OrderPayStatus,
        payed: Float = 0f
    ) {
        viewModelScope.launch {
            try {
                val result = commit(
                    draft = _state.value.draft,
                    status = OrderStatus.DRAFT,
                    payStatus = payStatus,
                    payed = payed
                )

                if (result) {
                    clearOrder()
                    _state.update {
                        it.copy(
                            message = "Orden creada correctamente",
                            overlay = OrderOverlay.BackToStock
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            message = "No se pudo cargar la orden",
                            overlay = OrderOverlay.Error
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        message = "Error al crear la orden",
                        overlay = OrderOverlay.Error
                    )
                }
                Log.e("OrderViewModel", "commitOrder: $e")
            }
        }
    }

    fun clearOverlay() {
        _state.update { it.copy(overlay = OrderOverlay.None) }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }
}
