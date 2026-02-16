package com.feliapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.model.Product
import com.feliapp.domain.usescases.order.AddProductToOrderDraftUseCase
import com.feliapp.domain.usescases.order.ClearOrderDraftUseCase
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
    private val clearDraft: ClearOrderDraftUseCase
) : ViewModel() {

    data class UiState(
        val draft: OrderDraft = OrderDraft(),
        val loading: Boolean = false,
        val message: String? = null,
        val draftIsNotEmpty: Boolean = draft.items.isNotEmpty(),
        val isStockScreen: Boolean = true
    )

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
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }
}