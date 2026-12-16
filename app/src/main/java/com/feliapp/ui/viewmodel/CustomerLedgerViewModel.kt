package com.feliapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.interfaces.CustomerRepositoryInterface
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerProfileUpdate
import com.feliapp.domain.model.finance.CustomerLedger
import com.feliapp.domain.model.finance.CustomerLedgerFilter
import com.feliapp.domain.model.finance.CustomerLedgerSummary
import com.feliapp.domain.model.finance.CustomerLedgerTransaction
import com.feliapp.domain.model.finance.calculateLedgerSummary
import com.feliapp.domain.model.finance.filterAndSortCustomersForLedger
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.usescases.order.PayOrderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CustomerDetailTab {
    ORDERS,
    MOVEMENTS
}

sealed interface CustomerLedgerEvent {
    data class ShowMessage(val message: String) : CustomerLedgerEvent
    data class ShowError(val message: String) : CustomerLedgerEvent
    data object CloseCustomerForm : CustomerLedgerEvent
    data object ClosePaymentSheet : CustomerLedgerEvent
}

@HiltViewModel
class CustomerLedgerViewModel @Inject constructor(
    private val customerRepository: CustomerRepositoryInterface,
    private val payOrderUseCase: PayOrderUseCase
) : ViewModel() {

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }

    data class UiState(
        val customers: List<Customer> = emptyList(),
        val displayedCustomers: List<Customer> = emptyList(),
        val summary: CustomerLedgerSummary = CustomerLedgerSummary(0, 0.0, 0, 0.0),
        val filter: CustomerLedgerFilter = CustomerLedgerFilter.ALL,
        val searchQuery: String = "",
        val selectedCustomerId: String? = null,
        val selectedCustomer: Customer? = null,
        val ledger: CustomerLedger? = null,
        val transactionsByOrderKey: Map<String, List<CustomerLedgerTransaction>> = emptyMap(),
        val detailTab: CustomerDetailTab = CustomerDetailTab.ORDERS,
        val onlyPendingOrders: Boolean = false,
        val ordersLimit: Int = DEFAULT_PAGE_SIZE,
        val transactionsLimit: Int = DEFAULT_PAGE_SIZE,
        val isLoadingCustomers: Boolean = false,
        val customersError: String? = null,
        val isLoadingLedger: Boolean = false,
        val ledgerError: String? = null,
        val isActionInProgress: Boolean = false
    ) {
        val isDetailView: Boolean get() = selectedCustomerId != null
    }

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<CustomerLedgerEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private var customersJob: Job? = null
    private var ledgerJob: Job? = null

    fun onEnterScreen(initialFilter: CustomerLedgerFilter? = null) {
        ledgerJob?.cancel()
        _state.update { current ->
            val nextFilter = initialFilter ?: CustomerLedgerFilter.ALL
            current.copy(
                filter = nextFilter,
                searchQuery = "",
                selectedCustomerId = null,
                selectedCustomer = null,
                ledger = null,
                transactionsByOrderKey = emptyMap(),
                detailTab = CustomerDetailTab.ORDERS,
                onlyPendingOrders = false,
                ordersLimit = DEFAULT_PAGE_SIZE,
                transactionsLimit = DEFAULT_PAGE_SIZE,
                isLoadingLedger = false,
                ledgerError = null,
                displayedCustomers = filterAndSortCustomersForLedger(
                    current.customers,
                    "",
                    nextFilter
                )
            )
        }
        loadCustomers(forceRefresh = true)
    }

    fun loadCustomers(forceRefresh: Boolean = false) {
        customersJob?.cancel()
        customersJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingCustomers = true, customersError = null) }
            try {
                val customers = customerRepository.getCustomers(forceRefresh = forceRefresh)
                _state.update { current ->
                    val refreshedSelected = current.selectedCustomerId?.let { id ->
                        customers.find { it.id == id }
                    } ?: current.selectedCustomer
                    current.copy(
                        customers = customers,
                        summary = calculateLedgerSummary(customers),
                        displayedCustomers = filterAndSortCustomersForLedger(
                            customers,
                            current.searchQuery,
                            current.filter
                        ),
                        selectedCustomer = refreshedSelected,
                        isLoadingCustomers = false,
                        customersError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoadingCustomers = false,
                        customersError = e.message ?: "No se pudieron cargar los clientes."
                    )
                }
            }
        }
    }

    fun setFilter(filter: CustomerLedgerFilter) {
        _state.update { current ->
            current.copy(
                filter = filter,
                displayedCustomers = filterAndSortCustomersForLedger(
                    current.customers,
                    current.searchQuery,
                    filter
                )
            )
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { current ->
            current.copy(
                searchQuery = query,
                displayedCustomers = filterAndSortCustomersForLedger(
                    current.customers,
                    query,
                    current.filter
                )
            )
        }
    }

    fun selectCustomer(customer: Customer) {
        val id = customer.id?.trim()?.takeIf(String::isNotEmpty) ?: return
        _state.update {
            it.copy(
                selectedCustomerId = id,
                selectedCustomer = customer,
                ledger = null,
                transactionsByOrderKey = emptyMap(),
                detailTab = CustomerDetailTab.ORDERS,
                onlyPendingOrders = false,
                ordersLimit = DEFAULT_PAGE_SIZE,
                transactionsLimit = DEFAULT_PAGE_SIZE,
                ledgerError = null
            )
        }
        loadCustomerLedger(
            customer = customer,
            ordersLimit = DEFAULT_PAGE_SIZE,
            transactionsLimit = DEFAULT_PAGE_SIZE,
            onlyPending = false
        )
    }

    fun backToCustomerList() {
        ledgerJob?.cancel()
        _state.update {
            it.copy(
                selectedCustomerId = null,
                selectedCustomer = null,
                ledger = null,
                transactionsByOrderKey = emptyMap(),
                detailTab = CustomerDetailTab.ORDERS,
                onlyPendingOrders = false,
                ordersLimit = DEFAULT_PAGE_SIZE,
                transactionsLimit = DEFAULT_PAGE_SIZE,
                isLoadingLedger = false,
                ledgerError = null
            )
        }
    }

    fun selectDetailTab(tab: CustomerDetailTab) {
        _state.update { it.copy(detailTab = tab) }
    }

    fun retryLedger() {
        val current = _state.value
        val customer = current.selectedCustomer ?: return
        loadCustomerLedger(
            customer = customer,
            ordersLimit = current.ordersLimit,
            transactionsLimit = current.transactionsLimit,
            onlyPending = current.onlyPendingOrders
        )
    }

    fun togglePendingOrders() {
        val current = _state.value
        val customer = current.selectedCustomer ?: return
        val nextOnlyPending = !current.onlyPendingOrders
        _state.update {
            it.copy(
                onlyPendingOrders = nextOnlyPending,
                ordersLimit = DEFAULT_PAGE_SIZE
            )
        }
        loadCustomerLedger(
            customer = customer,
            ordersLimit = DEFAULT_PAGE_SIZE,
            transactionsLimit = current.transactionsLimit,
            onlyPending = nextOnlyPending
        )
    }

    fun loadMoreOrders() {
        val current = _state.value
        val customer = current.selectedCustomer ?: return
        val nextLimit = current.ordersLimit + DEFAULT_PAGE_SIZE
        _state.update { it.copy(ordersLimit = nextLimit) }
        loadCustomerLedger(
            customer = customer,
            ordersLimit = nextLimit,
            transactionsLimit = current.transactionsLimit,
            onlyPending = current.onlyPendingOrders
        )
    }

    fun loadMoreTransactions() {
        val current = _state.value
        val customer = current.selectedCustomer ?: return
        val nextLimit = current.transactionsLimit + DEFAULT_PAGE_SIZE
        _state.update { it.copy(transactionsLimit = nextLimit) }
        loadCustomerLedger(
            customer = customer,
            ordersLimit = current.ordersLimit,
            transactionsLimit = nextLimit,
            onlyPending = current.onlyPendingOrders
        )
    }

    fun createCustomer(profile: CustomerProfileUpdate) {
        if (_state.value.isActionInProgress) return
        viewModelScope.launch {
            _state.update { it.copy(isActionInProgress = true) }
            try {
                val baseCustomer = Customer(
                    id = null,
                    name = profile.name.trim(),
                    lastname = profile.lastname.trim(),
                    phone = profile.phone.trim(),
                    address = profile.address.trim(),
                    currentBalance = 0.0,
                    lastPurchaseDate = null
                )
                val newId = customerRepository.saveClient(baseCustomer)
                if (newId.isBlank() || newId == "0") {
                    throw IllegalStateException("No se pudo guardar el nuevo cliente.")
                }

                val createdFallback = baseCustomer.copy(id = newId)
                val refreshedCustomers = runCatching {
                    customerRepository.getCustomers(forceRefresh = true)
                }.getOrElse { currentCustomersWith(createdFallback) }

                val createdCustomer = refreshedCustomers.find { it.id == newId } ?: createdFallback
                val finalCustomers = if (refreshedCustomers.any { it.id == newId }) {
                    refreshedCustomers
                } else {
                    refreshedCustomers + createdCustomer
                }

                _state.update { current ->
                    current.copy(
                        customers = finalCustomers,
                        summary = calculateLedgerSummary(finalCustomers),
                        displayedCustomers = filterAndSortCustomersForLedger(
                            finalCustomers,
                            current.searchQuery,
                            current.filter
                        ),
                        isActionInProgress = false
                    )
                }
                _events.emit(CustomerLedgerEvent.CloseCustomerForm)
                _events.emit(CustomerLedgerEvent.ShowMessage("Cliente creado correctamente."))
                selectCustomer(createdCustomer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isActionInProgress = false) }
                _events.emit(
                    CustomerLedgerEvent.ShowError(
                        e.message ?: "No se pudo crear el cliente."
                    )
                )
            }
        }
    }

    fun updateCustomerProfile(customerId: String, profile: CustomerProfileUpdate) {
        if (_state.value.isActionInProgress) return
        viewModelScope.launch {
            _state.update { it.copy(isActionInProgress = true) }
            try {
                customerRepository.updateCustomerProfile(customerId, profile)
                val updatedCustomers = customerRepository.getCustomers(forceRefresh = true)
                val current = _state.value
                val updatedSelected = current.selectedCustomerId?.let { selectedId ->
                    updatedCustomers.find { it.id == selectedId }
                }

                val updatedLedger = if (updatedSelected != null) {
                    customerRepository.getCustomerLedger(
                        customer = updatedSelected,
                        ordersLimit = current.ordersLimit,
                        transactionsLimit = current.transactionsLimit,
                        onlyPending = current.onlyPendingOrders
                    )
                } else {
                    current.ledger
                }

                _state.update { state ->
                    state.copy(
                        customers = updatedCustomers,
                        summary = calculateLedgerSummary(updatedCustomers),
                        displayedCustomers = filterAndSortCustomersForLedger(
                            updatedCustomers,
                            state.searchQuery,
                            state.filter
                        ),
                        selectedCustomer = updatedSelected ?: state.selectedCustomer,
                        ledger = updatedLedger,
                        transactionsByOrderKey = updatedLedger?.let { groupTransactions(it.transactions) }
                            ?: state.transactionsByOrderKey,
                        isActionInProgress = false
                    )
                }
                _events.emit(CustomerLedgerEvent.CloseCustomerForm)
                _events.emit(CustomerLedgerEvent.ShowMessage("Datos del cliente actualizados."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isActionInProgress = false) }
                _events.emit(
                    CustomerLedgerEvent.ShowError(
                        e.message ?: "No se pudieron actualizar los datos del cliente."
                    )
                )
            }
        }
    }

    fun registerOrderPayment(
        order: OrderModel,
        amountPaid: Double,
        paymentMethods: List<PaymentMethod>,
        discountAmount: Double = 0.0
    ) {
        if (_state.value.isActionInProgress) return
        viewModelScope.launch {
            _state.update { it.copy(isActionInProgress = true) }
            try {
                val paidOk = payOrderUseCase(
                    order = order,
                    amountPaid = amountPaid,
                    paymentMethod = paymentMethods,
                    discountAmount = discountAmount
                )
                if (!paidOk) {
                    throw IllegalStateException(
                        "No se pudo registrar el pago. Verificá los montos o la conexión."
                    )
                }

                customerRepository.invalidateCache()
                val updatedCustomers = customerRepository.getCustomers(forceRefresh = true)
                val current = _state.value
                val targetCustomerId = current.selectedCustomerId ?: order.client
                val updatedSelected = targetCustomerId?.let { id ->
                    updatedCustomers.find { it.id == id }
                } ?: current.selectedCustomer

                val updatedLedger = updatedSelected?.let { customer ->
                    customerRepository.getCustomerLedger(
                        customer = customer,
                        ordersLimit = current.ordersLimit,
                        transactionsLimit = current.transactionsLimit,
                        onlyPending = current.onlyPendingOrders
                    )
                }

                _state.update { state ->
                    state.copy(
                        customers = updatedCustomers,
                        summary = calculateLedgerSummary(updatedCustomers),
                        displayedCustomers = filterAndSortCustomersForLedger(
                            updatedCustomers,
                            state.searchQuery,
                            state.filter
                        ),
                        selectedCustomer = updatedSelected,
                        ledger = updatedLedger,
                        transactionsByOrderKey = updatedLedger?.let { groupTransactions(it.transactions) }
                            ?: emptyMap(),
                        ledgerError = null,
                        isActionInProgress = false
                    )
                }
                _events.emit(CustomerLedgerEvent.ClosePaymentSheet)
                _events.emit(CustomerLedgerEvent.ShowMessage("Pago registrado correctamente."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isActionInProgress = false) }
                _events.emit(
                    CustomerLedgerEvent.ShowError(
                        e.message ?: "No se pudo registrar el pago."
                    )
                )
            }
        }
    }

    private fun loadCustomerLedger(
        customer: Customer,
        ordersLimit: Int,
        transactionsLimit: Int,
        onlyPending: Boolean
    ) {
        ledgerJob?.cancel()
        val requestedCustomerId = customer.id
        ledgerJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingLedger = true, ledgerError = null) }
            try {
                val ledger = customerRepository.getCustomerLedger(
                    customer = customer,
                    ordersLimit = ordersLimit,
                    transactionsLimit = transactionsLimit,
                    onlyPending = onlyPending
                )
                _state.update { current ->
                    if (current.selectedCustomerId != requestedCustomerId) return@update current
                    current.copy(
                        ledger = ledger,
                        transactionsByOrderKey = groupTransactions(ledger.transactions),
                        isLoadingLedger = false,
                        ledgerError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { current ->
                    if (current.selectedCustomerId != requestedCustomerId) return@update current
                    current.copy(
                        isLoadingLedger = false,
                        ledgerError = e.message ?: "No se pudo cargar la cuenta corriente."
                    )
                }
            }
        }
    }

    private fun currentCustomersWith(created: Customer): List<Customer> =
        _state.value.customers.let { existing ->
            if (existing.any { it.id == created.id }) existing else existing + created
        }

    private fun groupTransactions(
        transactions: List<CustomerLedgerTransaction>
    ): Map<String, List<CustomerLedgerTransaction>> =
        transactions
            .filter { it.orderId.isNotBlank() }
            .groupBy { it.orderId }
}
