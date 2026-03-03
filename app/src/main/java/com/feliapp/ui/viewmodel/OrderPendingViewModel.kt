package com.feliapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.model.OrderModel
import com.feliapp.domain.usescases.order.ObserveOrdersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OrderPendingViewModel @Inject constructor(
    private val observeOrders: ObserveOrdersUseCase
) : ViewModel() {

    data class UiState(
        val orders: List<OrderModel> = emptyList(),
        val loading: Boolean = false,
        val message: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    init {
        observePendingOrders()
    }

    private fun observePendingOrders() {
        viewModelScope.launch {
            observeOrders()
                .onStart {
                    _state.update {
                        it.copy(loading = true)
                    }
                }
                .collect { list ->
                    _state.update {
                        it.copy(orders = list, loading = false)
                    }
                }
        }
    }
}