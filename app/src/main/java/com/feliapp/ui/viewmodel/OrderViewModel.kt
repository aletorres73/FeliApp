package com.feliapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.data.service.TreasuryAccountResolver
import com.feliapp.domain.interfaces.PromotionRepositoryInterface
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.isAnonymous
import com.feliapp.domain.model.customers.isGenericInternalProfile
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.normalizeOrderDeliveryStatus
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.services.PromotionFinancialsCalculator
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
    private val updatePricing: UpdateOrderDraftPricingUseCase,
    private val promotionRepository: PromotionRepositoryInterface,
    private val treasuryAccountResolver: TreasuryAccountResolver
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
        val manualDiscountInput: String? = null,
        val deliveryStatus: String = "DELIVERED",
        val treasuryAccounts: List<TreasuryAccountOption> = emptyList()
    )

    sealed interface OrderOverlay {
        data object None : OrderOverlay
        data class ConfirmDelete(val draft: OrderDraft) : OrderOverlay
        data object Error : OrderOverlay
        data object BackToStock : OrderOverlay
        data class ConfirmOrder(val payStatus: OrderPayStatus, val draft: OrderDraft) : OrderOverlay
        data object SelectCustomer : OrderOverlay
        data object CreateCustomer : OrderOverlay
        data object QuickPromotions : OrderOverlay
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
                            comments = it.draft.comments ?: draftFlow.comments,
                            deliveryStatus = it.deliveryStatus
                        ),
                        draftIsNotEmpty = draftFlow.items.isNotEmpty(),
                    )
                }
            }
        }
        observeProductCatalog()
        observePromotionCatalog()
        loadTreasuryAccounts()
    }

    private fun loadTreasuryAccounts() {
        viewModelScope.launch {
            runCatching { treasuryAccountResolver.getAccountOptions() }
                .onSuccess { accounts ->
                    _state.update { it.copy(treasuryAccounts = accounts) }
                }
        }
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
        val current = _state.value
        val nextDraft = current.draft.copy(
            customer = customer,
            pricingModeOverride = null,
            stackWithPromotionsOverride = null,
            stackWithVolumePricesOverride = null
        )
        _state.update {
            it.copy(
                draft = nextDraft,
                onCustomerSelected = customer
            )
        }
        updatePricing(
            draft = nextDraft,
            items = nextDraft.items,
            products = current.products,
            promotions = current.promotions,
            manualDiscount = nextDraft.discount
        )
        clearOverlay()
    }

    fun toggleInternalConsumption() {
        val current = _state.value
        val activePolicy = com.feliapp.domain.model.customers.resolveCustomerPricingPolicy(
            customer = current.draft.customer,
            pricingModeOverride = current.draft.pricingModeOverride,
            stackWithPromotionsOverride = current.draft.stackWithPromotionsOverride,
            stackWithVolumePricesOverride = current.draft.stackWithVolumePricesOverride
        )
        val nextOverride =
            if (activePolicy.pricingMode == com.feliapp.domain.model.customers.CustomerPricingMode.INTERNAL_COST) {
                com.feliapp.domain.model.customers.CustomerPricingMode.STANDARD
            } else {
                com.feliapp.domain.model.customers.CustomerPricingMode.INTERNAL_COST
            }
        val nextDraft = current.draft.copy(
            pricingModeOverride = nextOverride,
            pricingMode = nextOverride
        )
        _state.update { it.copy(draft = nextDraft) }
        updatePricing(
            draft = nextDraft,
            items = nextDraft.items,
            products = current.products,
            promotions = current.promotions,
            manualDiscount = nextDraft.discount
        )
    }

    fun onStackingOverrideChange(
        stackWithPromotions: Boolean? = null,
        stackWithVolumePrices: Boolean? = null
    ) {
        val current = _state.value
        val nextDraft = current.draft.copy(
            stackWithPromotionsOverride = stackWithPromotions
                ?: current.draft.stackWithPromotionsOverride,
            stackWithVolumePricesOverride = stackWithVolumePrices
                ?: current.draft.stackWithVolumePricesOverride
        )
        _state.update { it.copy(draft = nextDraft) }
        updatePricing(
            draft = nextDraft,
            items = nextDraft.items,
            products = current.products,
            promotions = current.promotions,
            manualDiscount = nextDraft.discount
        )
    }

    private fun clearCustomer() {
        val current = _state.value
        val nextDraft = current.draft.copy(
            customer = AnonymousCustomer,
            pricingModeOverride = null,
            stackWithPromotionsOverride = null,
            stackWithVolumePricesOverride = null
        )
        _state.update {
            it.copy(
                draft = nextDraft,
                onCustomerSelected = AnonymousCustomer
            )
        }
        if (nextDraft.items.isNotEmpty()) {
            updatePricing(
                draft = nextDraft,
                items = nextDraft.items,
                products = current.products,
                promotions = current.promotions,
                manualDiscount = nextDraft.discount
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

    fun setDeliveryStatus(status: String) {
        val normalized = normalizeOrderDeliveryStatus(status)
        _state.update {
            it.copy(
                deliveryStatus = normalized,
                draft = it.draft.copy(deliveryStatus = normalized)
            )
        }
    }

    fun loadDraftFromOrder(order: OrderModel, customer: Customer) {
        val delivery = normalizeOrderDeliveryStatus(order.deliveryStatus)
        val cleanItems = order.items.map { it.copy(deliveredQuantity = null) }
        val cleanComments = order.comments.orEmpty()
        val baseDraft = OrderDraft(
            items = cleanItems,
            total = order.total,
            subtotal = order.pricing?.grossSubtotal ?: order.items.sumOf { it.subtotal },
            comments = cleanComments,
            customer = customer,
            discount = order.discount,
            pricingMode = order.pricingMode ?: order.pricing?.pricingMode ?: "STANDARD",
            customerDiscount = order.pricing?.customerDiscount ?: order.customerDiscount ?: 0.0,
            customerDiscountPercent = order.pricing?.customerDiscountPercent
                ?: order.customerDiscountPercent ?: 0.0,
            stackWithPromotionsOverride = order.pricing?.stackWithPromotions,
            stackWithVolumePricesOverride = order.pricing?.stackWithVolumePrices,
            deliveryStatus = delivery
        )
        _state.update {
            it.copy(
                draft = baseDraft,
                onCustomerSelected = customer,
                deliveryStatus = delivery,
                manualDiscountInput = if (order.discount > 0.0) order.discount.toString() else null,
                overlay = OrderOverlay.None,
                message = "Orden ${order.id} cargada para editar en POS"
            )
        }
        val current = _state.value
        updatePricing(
            draft = baseDraft,
            items = cleanItems,
            products = current.products,
            promotions = current.promotions,
            manualDiscount = order.discount
        )
    }

    fun clearOrder() {
        viewModelScope.launch {
            clearDraft()
            clearCustomer()
            _state.update {
                it.copy(
                    manualDiscountInput = null,
                    deliveryStatus = "DELIVERED",
                    draft = it.draft.copy(comments = null, deliveryStatus = "DELIVERED")
                )
            }
            clearOverlay()
        }
    }

    fun onDeleteOrder() {
        _state.update {
            it.copy(overlay = OrderOverlay.ConfirmDelete(_state.value.draft))
        }
    }

    fun isCurrentDraftAbsorbedInternal(): Boolean {
        val current = _state.value
        val resolvedMode = current.draft.pricing?.pricingMode ?: current.draft.pricingMode
        return resolvedMode == "INTERNAL_COST" &&
                (current.onCustomerSelected.isAnonymous() || current.onCustomerSelected.isGenericInternalProfile())
    }

    fun onConfirmOrder(payStatus: OrderPayStatus) {
        if (isCurrentDraftAbsorbedInternal()) {
            commitOrder(payStatus = OrderPayStatus.PAID, payed = 0.0, paymentMethod = emptyList())
            return
        }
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
        val isAbsorbed = isCurrentDraftAbsorbedInternal()
        val remaining = (current.draft.total.coerceAtLeast(0.0) - payed.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        if (!isAbsorbed && current.onCustomerSelected.isAnonymous() && (payStatus != OrderPayStatus.PAID || remaining > 0.005)) {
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

    fun openQuickPromotions() {
        _state.update { it.copy(overlay = OrderOverlay.QuickPromotions) }
    }

    fun applyPromotionToDraft(
        promotion: Promotion,
        selectedGroupSlots: Map<String, List<String>> = emptyMap(),
        extraPromotions: List<Promotion> = emptyList()
    ) {
        val current = _state.value
        val productMap = current.products.filter(Product::active).associateBy(Product::id)
        val isGroupCombo = promotion.type == "COMBO" &&
                (promotion.comboMode == "ONE_PER_GROUP" || (promotion.comboMode == null && promotion.comboGroups.isNotEmpty())) &&
                promotion.comboGroups.isNotEmpty()

        val itemsToAdd = buildList {
            if (isGroupCombo) {
                promotion.comboGroups.forEach { group ->
                    val fallbackId = if (group.acceptAnyProduct) {
                        group.productIds.firstOrNull { it in productMap }
                            ?: productMap.keys.firstOrNull()
                    } else {
                        group.productIds.firstOrNull { it in productMap }
                    }
                    val slots = selectedGroupSlots[group.id]
                    val isDiscreteSlots =
                        group.quantity >= 1.0 && group.quantity <= 6.0 && group.quantity % 1.0 == 0.0
                    if (isDiscreteSlots && !slots.isNullOrEmpty()) {
                        val count = group.quantity.toInt()
                        for (i in 0 until count) {
                            val chosenId = slots.getOrNull(i) ?: fallbackId
                            val product = chosenId?.let { productMap[it] } ?: continue
                            val mult = if (product.saleWeight) 10 else 1
                            add(
                                OrderItem(
                                    productId = product.id,
                                    barcode = product.id,
                                    branch = product.branch,
                                    article = product.article,
                                    unitPrice = product.price.toDouble(),
                                    quantity = 1f,
                                    subtotal = product.price.toDouble() * mult,
                                    unitCost = product.cost.toDouble(),
                                    saleWeight = product.saleWeight
                                )
                            )
                        }
                    } else {
                        val chosenId = slots?.firstOrNull() ?: fallbackId
                        val product = chosenId?.let { productMap[it] } ?: return@forEach
                        val qty = group.quantity.coerceAtLeast(0.001)
                        val mult = if (product.saleWeight) 10 else 1
                        add(
                            OrderItem(
                                productId = product.id,
                                barcode = product.id,
                                branch = product.branch,
                                article = product.article,
                                unitPrice = product.price.toDouble(),
                                quantity = qty.toFloat(),
                                subtotal = product.price.toDouble() * qty * mult,
                                unitCost = product.cost.toDouble(),
                                saleWeight = product.saleWeight
                            )
                        )
                    }
                }
            } else {
                promotion.productIds.forEach { pid ->
                    val product = productMap[pid] ?: return@forEach
                    val qty = PromotionFinancialsCalculator.getPromotionQuantity(promotion, pid)
                    val mult = if (product.saleWeight) 10 else 1
                    add(
                        OrderItem(
                            productId = product.id,
                            barcode = product.id,
                            branch = product.branch,
                            article = product.article,
                            unitPrice = product.price.toDouble(),
                            quantity = qty.toFloat(),
                            subtotal = product.price.toDouble() * qty * mult,
                            unitCost = product.cost.toDouble(),
                            saleWeight = product.saleWeight
                        )
                    )
                }
            }
        }

        if (itemsToAdd.isEmpty()) {
            _state.update { it.copy(message = "No se encontraron productos activos para esta promoción.") }
            return
        }

        val allPromos = (current.promotions + extraPromotions).distinctBy(Promotion::id)
        updatePricing(current.draft, current.draft.items + itemsToAdd, current.products, allPromos)
        _state.update {
            it.copy(
                overlay = OrderOverlay.None,
                message = "Promoción \"${promotion.name}\" agregada al pedido."
            )
        }
    }

    fun saveQuickPromotion(
        promotion: Promotion,
        applyToDraft: Boolean,
        importedFromDraft: Boolean
    ) {
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val toSave = promotion.copy(
                    id = "",
                    active = now <= promotion.endAt,
                    createdAt = now,
                    updatedAt = now
                )
                promotionRepository.save(toSave)
                if (applyToDraft && !importedFromDraft) {
                    applyPromotionToDraft(toSave, extraPromotions = listOf(toSave))
                } else {
                    _state.update {
                        it.copy(
                            overlay = OrderOverlay.None,
                            message = if (applyToDraft) {
                                "Promoción \"${toSave.name}\" guardada y aplicada al pedido."
                            } else {
                                "Promoción \"${toSave.name}\" guardada."
                            }
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(message = "No se pudo guardar la promoción: ${e.message}")
                }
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

    fun saveCustomer(
        name: String,
        lastname: String,
        phone: String,
        address: String = "",
        pricingMode: String = "STANDARD",
        discountPercent: Double = 0.0,
        stackWithPromotions: Boolean = false,
        stackWithVolumePrices: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                val isInternal = pricingMode == "INTERNAL_COST"
                val customer = Customer(
                    name = name.trim(),
                    lastname = lastname.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    pricingMode = if (isInternal) "INTERNAL_COST" else "STANDARD",
                    discountPercent = if (isInternal) 0.0 else discountPercent.coerceIn(0.0, 100.0),
                    stackWithPromotions = if (isInternal) false else stackWithPromotions,
                    stackWithVolumePrices = if (isInternal) false else stackWithVolumePrices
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
