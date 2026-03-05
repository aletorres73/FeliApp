package com.feliapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.usescases.order.LoadNextOrdersPageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OrderPendingViewModel @Inject constructor(
    private val loadNextPage: LoadNextOrdersPageUseCase
) : ViewModel() {

    data class UiState(
        val orders: List<OrderModel> = emptyList(),
        val loading: Boolean = false,
        val hasMore: Boolean = true,
        val message: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    private var isLoading = false

    init {
        loadNextPage.resetPagination()
        loadMore()
    }

    fun loadMore() {
        if (isLoading || !_state.value.hasMore) return

        viewModelScope.launch {
            isLoading = true
            _state.update { it.copy(loading = true) }

            try {
                val page = loadNextPage()

                _state.update { current ->
                    current.copy(
                        orders = current.orders + page.items,
                        hasMore = page.hasMore,
                        loading = false
                    )
                }

            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        message = e.message
                    )
                }
            }

            isLoading = false
        }
    }

    private fun updatePayState(newState: OrderPayStatus, orderId: Int, payed: Float) {
        viewModelScope.launch {
            val updatedOrders = _state.value.orders.map { order ->
                if (order.id == orderId) {
                    order.copy(payStatus = newState, payed = payed)
                } else {
                    order
                }
            }
            _state.update { it.copy(orders = updatedOrders) }
            Log.i("FeliAppOnly", "OrderPendingViewModel --- updatePayState: $updatedOrders")
//            updateOrder(updatedOrders.first { it.id == orderId })
        }
    }

    private fun updateOrder(order: OrderModel) {
        viewModelScope.launch {
            val result = loadNextPage.updateOrder(order.id, order)
            if (result)
                _state.update { it.copy(message = "Estado de pago actualizado") }
            Log.i("FeliAppOnly", "OrderPendingViewModel --- updateOrder: $result")
        }
    }

    fun updateOrder(order: OrderModel, payed: Float, status: OrderPayStatus) {
        viewModelScope.launch {
            updatePayState(status, order.id, payed)
            val result =
                loadNextPage.updateOrder(order.id, order.copy(payed = payed, payStatus = status))
            if (result)
                _state.update { it.copy(message = "Estado de pago actualizado") }
            Log.i("FeliAppOnly", "OrderPendingViewModel --- updateOrder: $result")
        }
    }

    fun cleanMessage() {
        _state.update { it.copy(message = null) }
    }
}