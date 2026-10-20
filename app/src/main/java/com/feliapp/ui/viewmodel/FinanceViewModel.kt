package com.feliapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.data.repositories.FinanceRepository
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.finance.CustomerLedger
import com.feliapp.domain.model.finance.Expense
import com.feliapp.domain.model.finance.FinanceDashboard
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.product.Product
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val repository: FinanceRepository
) : ViewModel() {
    data class UiState(
        val customers: List<Customer> = emptyList(),
        val selectedCustomer: Customer? = null,
        val ledger: CustomerLedger? = null,
        val suppliers: List<Supplier> = emptyList(),
        val products: List<Product> = emptyList(),
        val purchases: List<Purchase> = emptyList(),
        val expenses: List<Expense> = emptyList(),
        val notifications: List<com.feliapp.domain.model.finance.AppNotification> = emptyList(),
        val dashboard: FinanceDashboard? = null,
        val isLoading: Boolean = false,
        val isActionInProgress: Boolean = false,
        val error: String? = null,
        val message: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    fun loadCustomers() {
        load("No se pudieron cargar los clientes.") {
            _state.update { it.copy(customers = repository.getCustomers()) }
        }
    }

    fun selectCustomer(customer: Customer) {
        _state.update { it.copy(selectedCustomer = customer, ledger = null, error = null) }
        load("No se pudo cargar la cuenta corriente.") {
            _state.update { it.copy(ledger = repository.getCustomerLedger(customer)) }
        }
    }

    fun loadPurchases() {
        load("No se pudieron cargar los proveedores y las compras.") { refreshPurchases() }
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

    fun saveSupplier(supplier: Supplier) = action("Proveedor guardado.", {
        repository.saveSupplier(supplier)
    }, ::refreshPurchases)

    fun savePurchaseDraft(purchase: Purchase) = action("Borrador de compra guardado.", {
        repository.savePurchaseDraft(purchase)
    }, ::refreshPurchases)

    fun confirmPurchase(purchase: Purchase) = action("Compra confirmada y stock actualizado.", {
        repository.confirmPurchase(purchase)
    }, ::refreshPurchases)

    fun deletePurchaseDraft(purchaseId: String) = action("Borrador eliminado.", {
        repository.deletePurchaseDraft(purchaseId)
    }, ::refreshPurchases)

    fun registerPurchasePayment(
        purchaseId: String,
        supplierId: String,
        amount: Double,
        methods: List<PaymentMethod>
    ) = action("Pago de compra registrado.", {
        repository.registerPurchasePayment(purchaseId, supplierId, amount, methods)
    }, ::refreshPurchases)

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
        _state.update { it.copy(suppliers = suppliers, products = products, purchases = purchases) }
    }
}
