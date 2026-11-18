package com.feliapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.data.repositories.FinanceRepository
import com.feliapp.data.repositories.RotationSettingsRepository
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.finance.CustomerLedger
import com.feliapp.domain.model.finance.Expense
import com.feliapp.domain.model.finance.FinanceDashboard
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.RotationSettings
import com.feliapp.domain.usescases.order.PayOrderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val repository: FinanceRepository,
    private val payOrderUseCase: PayOrderUseCase,
    private val rotationSettingsRepository: RotationSettingsRepository
) : ViewModel() {
    data class UiState(
        val customers: List<Customer> = emptyList(),
        val selectedCustomer: Customer? = null,
        val ledger: CustomerLedger? = null,
        val onlyPendingOrders: Boolean = false,
        val onlyDebtorsFilter: Boolean = false,
        val ordersLimit: Int = 20,
        val transactionsLimit: Int = 20,
        val suppliers: List<Supplier> = emptyList(),
        val selectedSupplier: Supplier? = null,
        val products: List<Product> = emptyList(),
        val purchases: List<Purchase> = emptyList(),
        val supplierPurchases: List<Purchase> = emptyList(),
        val supplierPurchasesLimit: Int = 10,
        val hasMoreSupplierPurchases: Boolean = false,
        val draftItems: List<com.feliapp.domain.model.finance.PurchaseItem> = emptyList(),
        val isDraftMode: Boolean = false,
        val editingPurchaseId: String? = null,
        val draftCashPayment: String = "",
        val draftTransferPayment: String = "",
        val draftCardPayment: String = "",
        val draftQrPayment: String = "",
        val draftTotalDiscountType: com.feliapp.domain.model.finance.DiscountType = com.feliapp.domain.model.finance.DiscountType.AMOUNT,
        val draftTotalDiscountValue: String = "0",
        val expenses: List<Expense> = emptyList(),
        val notifications: List<com.feliapp.domain.model.finance.AppNotification> = emptyList(),
        val dashboard: FinanceDashboard? = null,
        val isLoading: Boolean = false,
        val isActionInProgress: Boolean = false,
        val error: String? = null,
        val message: String? = null,
        val rotationSettings: RotationSettings = RotationSettings(),
        val initialDashboardRange: String = "TODAY",
        val supplierTabIndex: Int = 0
    )

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    init {
        observeRotationSettings()
        loadInitialDashboardRange()
    }

    private fun loadInitialDashboardRange() {
        val range = rotationSettingsRepository.getDashboardRangePreference()
        _state.update { it.copy(initialDashboardRange = range) }
    }

    fun saveDashboardRangePreference(range: String) {
        rotationSettingsRepository.saveDashboardRangePreference(range)
        _state.update { it.copy(initialDashboardRange = range) }
    }

    private fun observeRotationSettings() {
        viewModelScope.launch {
            rotationSettingsRepository.settings.collect { settings ->
                _state.update { it.copy(rotationSettings = settings) }
            }
        }
    }

    fun loadCustomers() {
        load("No se pudieron cargar los clientes.") {
            _state.update { it.copy(customers = repository.getCustomers()) }
        }
    }

    fun setOnlyDebtorsFilter(enabled: Boolean) {
        _state.update { it.copy(onlyDebtorsFilter = enabled) }
    }

    fun setSupplierTabIndex(index: Int) {
        _state.update { it.copy(supplierTabIndex = index) }
    }

    fun selectCustomer(customer: Customer) {
        _state.update {
            it.copy(
                selectedCustomer = customer,
                ledger = null,
                error = null,
                ordersLimit = 20,
                transactionsLimit = 20,
                onlyPendingOrders = false
            )
        }
        loadCustomerLedger(customer, 20, 20, false)
    }

    private fun loadCustomerLedger(
        customer: Customer,
        ordersLimit: Int,
        transactionsLimit: Int,
        onlyPending: Boolean
    ) {
        load("No se pudo cargar la cuenta corriente.") {
            _state.update {
                it.copy(
                    ledger = repository.getCustomerLedger(
                        customer,
                        ordersLimit,
                        transactionsLimit,
                        onlyPending
                    )
                )
            }
        }
    }

    fun togglePendingOrders() {
        val currentState = _state.value
        currentState.selectedCustomer?.let { customer ->
            val newOnlyPending = !currentState.onlyPendingOrders
            _state.update { it.copy(onlyPendingOrders = newOnlyPending, ordersLimit = 20) }
            loadCustomerLedger(customer, 20, currentState.transactionsLimit, newOnlyPending)
        }
    }

    fun loadMoreOrders() {
        val currentState = _state.value
        currentState.selectedCustomer?.let { customer ->
            val newLimit = currentState.ordersLimit + 20
            _state.update { it.copy(ordersLimit = newLimit) }
            loadCustomerLedger(
                customer,
                newLimit,
                currentState.transactionsLimit,
                currentState.onlyPendingOrders
            )
        }
    }

    fun loadMoreTransactions() {
        val currentState = _state.value
        currentState.selectedCustomer?.let { customer ->
            val newLimit = currentState.transactionsLimit + 20
            _state.update { it.copy(transactionsLimit = newLimit) }
            loadCustomerLedger(
                customer,
                currentState.ordersLimit,
                newLimit,
                currentState.onlyPendingOrders
            )
        }
    }

    fun loadPurchases() {
        load("No se pudieron cargar los proveedores y las compras.") { refreshPurchases() }
    }

    fun selectSupplier(supplier: Supplier?) {
        _state.update {
            it.copy(
                selectedSupplier = supplier,
                supplierPurchasesLimit = 10,
                supplierPurchases = emptyList(),
                hasMoreSupplierPurchases = false
            )
        }
        if (supplier != null && supplier.id.isNotBlank()) {
            loadSupplierPurchases(supplier.id, resetLimit = true)
        }
    }

    fun loadSupplierPurchases(supplierId: String, resetLimit: Boolean = false) {
        val newLimit = if (resetLimit) 10 else _state.value.supplierPurchasesLimit
        _state.update { it.copy(supplierPurchasesLimit = newLimit) }
        load("No se pudieron cargar los pedidos del proveedor.") {
            val (purchases, hasMore) = repository.getPurchasesForSupplier(supplierId, newLimit)
            _state.update {
                it.copy(
                    supplierPurchases = purchases,
                    hasMoreSupplierPurchases = hasMore
                )
            }
        }
    }

    fun loadMoreSupplierPurchases(supplierId: String) {
        val currentLimit = _state.value.supplierPurchasesLimit
        val newLimit = currentLimit + 10
        _state.update { it.copy(supplierPurchasesLimit = newLimit) }
        load("No se pudieron cargar más pedidos.") {
            val (purchases, hasMore) = repository.getPurchasesForSupplier(supplierId, newLimit)
            _state.update {
                it.copy(
                    supplierPurchases = purchases,
                    hasMoreSupplierPurchases = hasMore
                )
            }
        }
    }

    fun setDraftItems(items: List<com.feliapp.domain.model.finance.PurchaseItem>) {
        _state.update { it.copy(draftItems = items) }
    }

    fun addDraftItem(item: com.feliapp.domain.model.finance.PurchaseItem) {
        _state.update { current ->
            val existingIndex = current.draftItems.indexOfFirst { it.productId == item.productId }
            val updatedItems = if (existingIndex >= 0) {
                val existing = current.draftItems[existingIndex]
                val newQty = existing.quantity + item.quantity
                val rawSubtotal = newQty * existing.rawUnitCost
                val discountedSubtotal = applyDiscount(
                    rawSubtotal,
                    existing.discountType,
                    existing.discountValue
                )
                val updated = existing.copy(
                    quantity = newQty,
                    rawSubtotal = rawSubtotal,
                    subtotal = discountedSubtotal
                )
                listOf(updated) + current.draftItems.filterIndexed { index, _ -> index != existingIndex }
            } else {
                listOf(item) + current.draftItems
            }
            current.copy(draftItems = updatedItems)
        }
    }

    fun updateDraftItem(
        productId: String,
        transform: (com.feliapp.domain.model.finance.PurchaseItem) -> com.feliapp.domain.model.finance.PurchaseItem
    ) {
        _state.update { current ->
            val updated = current.draftItems.map { item ->
                if (item.productId == productId) transform(item) else item
            }
            current.copy(draftItems = updated)
        }
    }

    fun removeDraftItem(productId: String) {
        _state.update { current ->
            current.copy(draftItems = current.draftItems.filter { it.productId != productId })
        }
    }

    fun setDraftMode(isDraft: Boolean) {
        _state.update { it.copy(isDraftMode = isDraft) }
    }

    fun setEditingPurchaseId(id: String?) {
        _state.update { it.copy(editingPurchaseId = id) }
    }

    fun setDraftCashPayment(value: String) {
        _state.update { it.copy(draftCashPayment = value) }
    }

    fun setDraftTransferPayment(value: String) {
        _state.update { it.copy(draftTransferPayment = value) }
    }

    fun setDraftCardPayment(value: String) {
        _state.update { it.copy(draftCardPayment = value) }
    }

    fun setDraftQrPayment(value: String) {
        _state.update { it.copy(draftQrPayment = value) }
    }

    fun setDraftTotalDiscountType(type: com.feliapp.domain.model.finance.DiscountType) {
        _state.update { it.copy(draftTotalDiscountType = type) }
    }

    fun setDraftTotalDiscountValue(value: String) {
        _state.update { it.copy(draftTotalDiscountValue = value) }
    }

    fun clearDraft() {
        _state.update {
            it.copy(
                draftItems = emptyList(),
                isDraftMode = false,
                editingPurchaseId = null,
                draftCashPayment = "",
                draftTransferPayment = "",
                draftCardPayment = "",
                draftQrPayment = "",
                draftTotalDiscountValue = "0"
            )
        }
    }

    fun loadPurchaseForEditing(purchase: Purchase) {
        val mappedItems = purchase.items.map { item ->
            item.copy(
                rawUnitCost = if (item.rawUnitCost > 0) item.rawUnitCost else item.unitCost,
                rawSubtotal = if (item.rawSubtotal > 0) item.rawSubtotal else item.subtotal
            )
        }
        val cash =
            purchase.paymentMethod?.find { it.type == com.feliapp.domain.model.order.PaymentType.CASH }?.amount?.takeIf { it > 0 }
                ?.toString().orEmpty()
        val transfer =
            purchase.paymentMethod?.find { it.type == com.feliapp.domain.model.order.PaymentType.TRANSFER }?.amount?.takeIf { it > 0 }
                ?.toString().orEmpty()
        val card =
            purchase.paymentMethod?.find { it.type == com.feliapp.domain.model.order.PaymentType.CARD }?.amount?.takeIf { it > 0 }
                ?.toString().orEmpty()
        val qr =
            purchase.paymentMethod?.find { it.type == com.feliapp.domain.model.order.PaymentType.QR }?.amount?.takeIf { it > 0 }
                ?.toString().orEmpty()

        _state.update {
            it.copy(
                draftItems = mappedItems,
                selectedSupplier = it.suppliers.find { s -> s.id == purchase.supplierId }
                    ?: it.selectedSupplier,
                isDraftMode = true,
                editingPurchaseId = purchase.docId,
                draftCashPayment = cash,
                draftTransferPayment = transfer,
                draftCardPayment = card,
                draftQrPayment = qr,
                draftTotalDiscountType = purchase.totalDiscountType,
                draftTotalDiscountValue = purchase.totalDiscountValue.toString()
            )
        }
    }

    private fun applyDiscount(
        rawVal: Double,
        type: com.feliapp.domain.model.finance.DiscountType,
        valStr: Double
    ): Double {
        val value = valStr.coerceAtLeast(0.0)
        val discounted = if (type == com.feliapp.domain.model.finance.DiscountType.PERCENT) {
            rawVal * (1.0 - (value.coerceAtMost(100.0) / 100.0))
        } else {
            rawVal - value
        }
        return kotlin.math.round(discounted.coerceAtLeast(0.0) * 100.0) / 100.0
    }

    fun loadExpenses() {
        load("No se pudieron cargar los gastos.") {
            _state.update { it.copy(expenses = repository.getExpenses()) }
        }
    }

    fun loadNotifications() {
        load("No se pudieron cargar las notificaciones.") {
            _state.update { it.copy(notifications = repository.getNotifications()) }
        }
    }

    fun loadDashboard(startAt: Long, endAt: Long) {
        load("No se pudieron cargar los indicadores financieros.") {
            _state.update { it.copy(dashboard = repository.getDashboard(startAt, endAt)) }
        }
    }

    fun saveCustomer(customer: Customer) = action("Datos del cliente actualizados.", {
        repository.saveCustomer(customer)
    }) {
        val updatedCustomers = repository.getCustomers()
        val currentSelected = _state.value.selectedCustomer
        val updatedSelected = if (currentSelected != null && currentSelected.id == customer.id) {
            updatedCustomers.find { it.id == customer.id } ?: customer
        } else {
            currentSelected
        }
        val updatedLedger = if (updatedSelected != null) {
            repository.getCustomerLedger(
                updatedSelected,
                _state.value.ordersLimit,
                _state.value.transactionsLimit,
                _state.value.onlyPendingOrders
            )
        } else null
        _state.update {
            it.copy(
                customers = updatedCustomers,
                selectedCustomer = updatedSelected,
                ledger = updatedLedger
            )
        }
    }

    fun saveSupplier(supplier: Supplier) = action("Proveedor guardado.", {
        repository.saveSupplier(supplier)
    }, ::refreshPurchases)

    fun savePurchaseDraft(purchase: Purchase) = action("Borrador de compra guardado.", {
        repository.savePurchaseDraft(purchase)
    }) {
        clearDraft()
        refreshPurchases()
    }

    fun confirmPurchase(purchase: Purchase) = action("Compra confirmada y stock actualizado.", {
        repository.confirmPurchase(purchase)
    }) {
        clearDraft()
        refreshPurchases()
    }

    fun deletePurchaseDraft(purchaseId: String) = action("Borrador eliminado.", {
        repository.deletePurchaseDraft(purchaseId)
    }) {
        if (_state.value.editingPurchaseId == purchaseId) {
            clearDraft()
        }
        refreshPurchases()
    }

    fun registerPurchasePayment(
        purchaseId: String,
        supplierId: String,
        amount: Double,
        methods: List<PaymentMethod>,
        paymentDate: Long = System.currentTimeMillis()
    ) = action("Pago de compra registrado.", {
        repository.registerPurchasePayment(purchaseId, supplierId, amount, methods, paymentDate)
    }, ::refreshPurchases)

    fun registerOrderPayment(
        order: OrderModel,
        amountPaid: Double,
        paymentMethod: List<PaymentMethod>
    ) = action("Pago de orden registrado correctamente.", {
        payOrderUseCase(order, amountPaid, paymentMethod)
    }) {
        _state.value.selectedCustomer?.let { customer ->
            val updatedCustomers = repository.getCustomers()
            val updatedLedger = repository.getCustomerLedger(
                customer,
                _state.value.ordersLimit,
                _state.value.transactionsLimit,
                _state.value.onlyPendingOrders
            )
            val updatedSelected = updatedCustomers.find { it.id == customer.id } ?: customer
            _state.update {
                it.copy(
                    customers = updatedCustomers,
                    selectedCustomer = updatedSelected,
                    ledger = updatedLedger
                )
            }
        }
    }

    fun saveExpense(expense: Expense) = action("Gasto registrado.", {
        repository.saveExpense(expense)
    }) {
        _state.update { it.copy(expenses = repository.getExpenses()) }
    }

    fun markNotificationRead(id: String) = action("Notificaci?n marcada como le?da.", {
        repository.markNotificationRead(id)
    }) {
        _state.update { it.copy(notifications = repository.getNotifications()) }
    }

    fun deleteNotification(id: String) = action("Notificaci?n eliminada.", {
        repository.deleteNotification(id)
    }) {
        _state.update { it.copy(notifications = repository.getNotifications()) }
    }

    fun clearNotifications() = action("Notificaciones eliminadas.", {
        repository.clearNotifications()
    }) {
        _state.update { it.copy(notifications = repository.getNotifications()) }
    }

    fun clearFeedback() {
        _state.update { it.copy(error = null, message = null) }
    }

    private fun load(errorMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, message = null) }
            try {
                block()
                _state.update { it.copy(isLoading = false) }
            } catch (error: Exception) {
                _state.update { it.copy(isLoading = false, error = error.message ?: errorMessage) }
            }
        }
    }

    private fun action(
        successMessage: String,
        block: suspend () -> Unit,
        refresh: suspend () -> Unit = {}
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isActionInProgress = true, error = null, message = null) }
            try {
                block()
                refresh()
                _state.update { it.copy(isActionInProgress = false, message = successMessage) }
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        isActionInProgress = false,
                        error = error.message ?: "No se pudo completar la operaci?n."
                    )
                }
            }
        }
    }

    private suspend fun refreshPurchases() {
        val suppliers = repository.getSuppliers()
        val products = repository.getProducts()
        val purchases = repository.getPurchases()
        val currentSelected = _state.value.selectedSupplier
        val updatedSelected = if (currentSelected != null) {
            suppliers.find { it.id == currentSelected.id } ?: currentSelected
        } else null

        val (supPurchases, hasMore) = if (updatedSelected != null) {
            repository.getPurchasesForSupplier(
                updatedSelected.id,
                _state.value.supplierPurchasesLimit
            )
        } else {
            Pair(emptyList(), false)
        }

        _state.update {
            it.copy(
                suppliers = suppliers,
                products = products,
                purchases = purchases,
                selectedSupplier = updatedSelected,
                supplierPurchases = supPurchases,
                hasMoreSupplierPurchases = hasMore
            )
        }
    }
}
