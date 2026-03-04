package com.feliapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.model.order.OrderModel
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
}