package com.feliapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.isAnonymous
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.usescases.order.AddProductToOrderDraftUseCase
import com.feliapp.domain.usescases.order.ClearOrderDraftUseCase
import com.feliapp.domain.usescases.order.CommitOrderUseCase
import com.feliapp.domain.usescases.order.GetAllCustomers
import com.feliapp.domain.usescases.order.ObserveOrderDraftUseCase
import com.feliapp.domain.usescases.order.RemoveProductFromOrderDraftUseCase
import com.feliapp.domain.usescases.order.SaveNewClientUseCase
import com.feliapp.domain.usescases.order.UpdateOrderDraftPricingUseCase
import com.feliapp.domain.usescases.product.ObserveProductsUseCase
import com.feliapp.domain.usescases.promotion.ObservePromotionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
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
    private val getAllCustomers: GetAllCustomers,
    private val observeProducts: ObserveProductsUseCase,
    private val observePromotions: ObservePromotionsUseCase,
    private val updatePricing: UpdateOrderDraftPricingUseCase
) : ViewModel() {

    data class UiState(
        val draft: OrderDraft = OrderDraft(),
        val loading: Boolean = false,
        val message: String? = null,
        val draftIsNotEmpty: Boolean = draft.items.isNotEmpty(),
        val isStockScreen: Boolean = true,
        val overlay: OrderOverlay = OrderOverlay.None,
        val onCustomerSelected: Customer = AnonymousCustomer,
        val customersList: List<Customer> = emptyList(),
        val products: List<Product> = emptyList(),
        val promotions: List<Promotion> = emptyList(),
        val pricingReady: Boolean = false,
        val pricingError: String? = null,
        val manualDiscountInput: String? = null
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

    private var productsLoaded = false
    private var promotionsLoaded = false

    init {
        viewModelScope.launch {
            observeDraft().collect { draftFlow ->
                _state.update {
                    it.copy(
                        draft = draftFlow.copy(
                            customer = it.onCustomerSelected,
                            comments = it.draft.comments ?: draftFlow.comments
                        ),
                        draftIsNotEmpty = draftFlow.items.isNotEmpty(),
                    )
                }
            }
        }
        observeProductCatalog()
        observePromotionCatalog()
    }

    private fun observeProductCatalog() {
        viewModelScope.launch {
            observeProducts()
                .onStart { _state.update { it.copy(pricingReady = false, pricingError = null) } }
                .catch { error ->
                    productsLoaded = false
                    _state.update {
                        it.copy(
                            pricingReady = false,
                            pricingError = "No se pudieron cargar los productos: ${error.message}"
                        )
                    }
                }
                .collect { products ->
                    productsLoaded = true
                    _state.update { it.copy(products = products) }
                    repriceDraftWhenReady()
                }
        }
    }

    private fun observePromotionCatalog() {
        viewModelScope.launch {
            observePromotions()
                .onStart { _state.update { it.copy(pricingReady = false, pricingError = null) } }
                .catch { error ->
                    promotionsLoaded = false
                    _state.update {
                        it.copy(
                            pricingReady = false,
                            pricingError = "No se pudieron cargar las promociones: ${error.message}"
                        )
                    }
                }
                .collect { promotions ->
                    promotionsLoaded = true
                    _state.update { it.copy(promotions = promotions) }
                    repriceDraftWhenReady()
                }
        }
    }

    private fun repriceDraftWhenReady() {
        if (!productsLoaded || !promotionsLoaded) return
        val current = _state.value
        updatePricing(current.draft, current.draft.items, current.products, current.promotions)
        _state.update { it.copy(pricingReady = true, pricingError = null) }
    }

    fun onCustomerSelected(customer: Customer) {
        _state.update {
            it.copy(
                draft = it.draft.copy(customer = customer),
                onCustomerSelected = customer
            )
        }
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
        val current = _state.value
        addItem(
            product = product,
            current = current.draft,
            quantity = quantity,
            products = (current.products + product).distinctBy(Product::id),
            promotions = current.promotions
        )
    }

    fun removeProduct(productId: String) {
        val current = _state.value
        removeItem(current.draft, productId, current.products, current.promotions)
        if (current.draft.items.none { it.productId != productId }) clearCustomer()
    }

    fun onManualDiscountChange(value: String) {
        _state.update { it.copy(manualDiscountInput = value) }
        val parsed =
            value.replace(',', '.').toDoubleOrNull() ?: if (value.isBlank()) 0.0 else return
        if (!parsed.isFinite()) return
        val current = _state.value
        updatePricing(
            current.draft,
            current.draft.items,
            current.products,
            current.promotions,
            parsed.coerceAtLeast(0.0)
        )
    }

    fun clearOrder() {
        viewModelScope.launch {
            clearDraft()
            clearCustomer()
            _state.update { it.copy(manualDiscountInput = null) }
            clearOverlay()
        }
    }

    fun onDeleteOrder() {
        _state.update {
            it.copy(overlay = OrderOverlay.ConfirmDelete(_state.value.draft))
        }
    }

    fun onConfirmOrder(payStatus: OrderPayStatus) {
        if (payStatus == OrderPayStatus.PENDING && _state.value.onCustomerSelected.isAnonymous()) {
            _state.update {
                it.copy(
                    message = "Consumidor Final no admite deuda ni pagos parciales. Seleccioná un cliente.",
                    overlay = OrderOverlay.Error
                )
            }
            return
        }
        _state.update {
            it.copy(overlay = OrderOverlay.ConfirmOrder(payStatus, _state.value.draft))
        }
    }

    fun commitOrder(
        payStatus: OrderPayStatus,
        payed: Double = 0.0,
        paymentMethod: List<PaymentMethod>? = null
    ) {
        if (!_state.value.pricingReady) {
            _state.update {
                it.copy(
                    message = it.pricingError ?: "Espera a que carguen las promociones y productos."
                )
            }
            return
        }
        val current = _state.value
        val remaining = (current.draft.total.coerceAtLeast(0.0) - payed.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        if (current.onCustomerSelected.isAnonymous() && (payStatus != OrderPayStatus.PAID || remaining > 0.005)) {
            _state.update {
                it.copy(
                    message = "Consumidor Final no admite deuda ni pagos parciales. Seleccioná un cliente o aboná el total.",
                    overlay = OrderOverlay.Error
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val result = commit(
                    draft = _state.value.draft,
                    payStatus = payStatus,
                    customerPayment = payed,
                    customer = _state.value.onCustomerSelected,
                    paymentMethod = paymentMethod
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
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    fun openCustomerBottomSheet() {
        viewModelScope.launch {
            try {
                val customers = getAllCustomers()
                _state.update {
                    it.copy(
                        overlay = OrderOverlay.SelectCustomer,
                        customersList = customers
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(message = e.message ?: "No se pudieron cargar los clientes.")
                }
            }
        }
    }

    fun openNewCustomerDialog() {
        _state.update {
            it.copy(
                overlay = OrderOverlay.CreateCustomer,
            )
        }
    }

    fun saveCustomer(name: String, lastname: String, phone: String, address: String = "") {
        viewModelScope.launch {
            try {
                val customer = Customer(
                    name = name.trim(),
                    lastname = lastname.trim(),
                    phone = phone.trim(),
                    address = address.trim()
                )
                val result = saveCustomerUseCase(customer)
                if (result.isNotBlank() && result != "0") {
                    _state.update {
                        it.copy(message = "Cliente creado correctamente: id $result")
                    }
                    onCustomerSelected(customer.copy(id = result))
                } else {
                    _state.update {
                        it.copy(message = "No se pudo guardar el cliente.")
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(message = e.message ?: "No se pudo guardar el cliente.")
                }
            }
        }
    }
}
