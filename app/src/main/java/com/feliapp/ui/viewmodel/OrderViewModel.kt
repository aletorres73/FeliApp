package com.feliapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.usescases.order.AddProductToOrderDraftUseCase
import com.feliapp.domain.usescases.order.ClearOrderDraftUseCase
import com.feliapp.domain.usescases.order.CommitOrderUseCase
import com.feliapp.domain.usescases.order.GetAllCustomers
import com.feliapp.domain.usescases.order.ObserveOrderDraftUseCase
import com.feliapp.domain.usescases.order.RemoveProductFromOrderDraftUseCase
import com.feliapp.domain.usescases.order.SaveNewClientUseCase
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
    private val commit: CommitOrderUseCase,
    private val saveCustomerUseCase: SaveNewClientUseCase,
    private val getAllCustomers: GetAllCustomers
) : ViewModel() {

    data class UiState(
        val draft: OrderDraft = OrderDraft(),
        val loading: Boolean = false,
        val message: String? = null,
        val draftIsNotEmpty: Boolean = draft.items.isNotEmpty(),
        val isStockScreen: Boolean = true,
        val overlay: OrderOverlay = OrderOverlay.None,
        val onCustomerSelected: Customer = AnonymousCustomer,
        val customersList: List<Customer> = emptyList()
    )

    sealed interface OrderOverlay {
        data object None : OrderOverlay
        data class ConfirmDelete(val draft: OrderDraft) : OrderOverlay
        data object Error : OrderOverlay
        data object BackToStock : OrderOverlay
        data class ConfirmOrder(val payStatus: OrderPayStatus, val draft: OrderDraft) : OrderOverlay
        data object SelectCustomer : OrderOverlay
        data object CreateCustomer : OrderOverlay
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            observeDraft().collect { draftFlow ->
                _state.update {
                    it.copy(
                        draft = draftFlow,
                        draftIsNotEmpty = draftFlow.items.isNotEmpty(),
                    )
                }
                Log.i("FeliApp", "OrderViewModel--- init draft: ${_state.value.draft}")
                Log.i(
                    "FeliApp",
                    "OrderViewModel--- draftIsNotEmpty: ${_state.value.draftIsNotEmpty}"
                )
            }
        }
    }

    fun onCustomerSelected(customer: Customer) {
        _state.update {
            it.copy(
                draft = it.draft.copy(customer = customer),
                onCustomerSelected = customer
            )
        }
        Log.i("FeliApp", "OrderViewModel--- onCustomerSelected: ${_state.value.onCustomerSelected}")
        clearOverlay()
    }

    private fun clearCustomer() {
        _state.update {
            it.copy(
                draft = it.draft.copy(customer = AnonymousCustomer),
                onCustomerSelected = AnonymousCustomer
            )
        }
    }

    fun onCommentChange(value: String) {
        _state.update { it.copy(draft = it.draft.copy(comments = value)) }
    }

    fun addProduct(product: Product, quantity: Float) {
        viewModelScope.launch {
            addItem(product, _state.value.draft, quantity)
            Log.i("FeliApp", "OrderViewModel--- addProduct: ${_state.value.draft}")
        }
    }

    fun removeProduct(productId: String) {
        removeItem(_state.value.draft, productId)
        if (_state.value.draft.items.isEmpty()) clearCustomer()
        Log.i("FeliAppOnly", "OrderViewModel--- removeProduct: ${_state.value.draft}")
        Log.i("FeliAppOnly", "OrderViewModel--- removeProduct: ${_state.value.onCustomerSelected}")
    }

    fun clearOrder() {
        viewModelScope.launch {
            clearDraft()
            clearCustomer()
            clearOverlay()
        }
    }

    fun onDeleteOrder() {
        _state.update {
            it.copy(overlay = OrderOverlay.ConfirmDelete(_state.value.draft))
        }
        Log.i("FeliAppOnly", "OrderViewModel--- onDeleteOrder: ${_state.value.draft}")
    }

    fun onConfirmOrder(payStatus: OrderPayStatus) {
        _state.update {
            it.copy(overlay = OrderOverlay.ConfirmOrder(payStatus, _state.value.draft))
        }
        Log.i("FeliAppOnly", "OrderViewModel--- onConfirmOrder: ${_state.value.draft}")
    }

    fun commitOrder(
        payStatus: OrderPayStatus,
        payed: Float = 0f,
        paymentMethod: List<PaymentMethod>? = null
    ) {
        viewModelScope.launch {
            try {
                val result = commit(
                    draft = _state.value.draft,
                    payStatus = payStatus,
                    customerPayment = payed,
                    customer = _state.value.onCustomerSelected,
                    paymentMethod = paymentMethod
                )
                Log.i("FeliAppOnly", "OrderViewModel--- result: $result")

                if (result) {
                    clearOrder()
                    _state.update {
                        it.copy(
                            message = "Orden creada correctamente",
                            overlay = OrderOverlay.BackToStock
                        )
                    }
                    Log.i("FeliAppOnly", "OrderViewModel--- commitOrder: ${_state.value.draft}")
                } else {
                    _state.update {
                        it.copy(
                            message = "No se pudo cargar la orden",
                            overlay = OrderOverlay.Error
                        )
                    }
                    Log.e(
                        "FeliAppOnly",
                        "OrderViewModel--- error on commitOrder: ${_state.value.draft}"
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        message = "Error al crear la orden",
                        overlay = OrderOverlay.Error
                    )
                }
                Log.e("FeliAppOnly", "commitOrder: $e")
            }
        }
    }

    fun clearOverlay() {
        _state.update { it.copy(overlay = OrderOverlay.None) }
        clearMessage()
        Log.i("FeliAppOnly", "OrderViewModel--- clearOverlay: ${_state.value.overlay}")
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
        Log.i("FeliAppOnly", "OrderViewModel--- clearMessage: ${_state.value.message}")
    }

    fun openCustomerBottomSheet() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    overlay = OrderOverlay.SelectCustomer,
                    customersList = getAllCustomers()
                )
            }
            Log.i("FeliAppOnly", "OrderViewModel--- customerList ${_state.value.customersList}")
        }
    }

    fun openNewCustomerDialog() {
        _state.update {
            it.copy(
                overlay = OrderOverlay.CreateCustomer,
            )
        }
    }

    fun saveCustomer(name: String, lastname: String, phone: String) {
        viewModelScope.launch {
            val customer = Customer(name = name, lastname = lastname, phone = phone)

            val result = saveCustomerUseCase(customer)
            Log.i("FeliAppOnly", "OrderViewModel--- saveCustomer: $result")
            if (result != "0") {
                _state.update {
                    it.copy(message = "Cliente creado correctamente: id $result")
                }
                onCustomerSelected(customer)
            }
        }
    }
}
