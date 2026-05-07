package com.feliapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderFilter
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderQueryConfig
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.usescases.order.GetAllCustomers
import com.feliapp.domain.usescases.order.LoadNextOrdersPageUseCase
import com.feliapp.domain.usescases.order.PayOrderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

@HiltViewModel
class OrderPendingViewModel @Inject constructor(
    private val loadNextPage: LoadNextOrdersPageUseCase,
    private val payOrderUseCase: PayOrderUseCase,
    private val getAllCustomers: GetAllCustomers
) : ViewModel() {

    data class UiState(
        val orders: List<OrderModel> = emptyList(),
        val cacheOrders: List<OrderModel> = emptyList(),
        val loading: Boolean = false,
        val hasMore: Boolean = true,
        val message: String? = null,
        val config: OrderQueryConfig = OrderQueryConfig(),
        val customerList: List<Customer> = emptyList(),
        val customerSelected: Customer? = null,
        val selectedDate: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    private var isLoading = false

    init {
        loadNextPage.resetPagination()
        getCustomers()
        loadMore()
    }

    private fun getCustomers() {
        viewModelScope.launch {
            try {
                val customers = getAllCustomers()
                _state.update { it.copy(customerList = customers) }
                getCustomerName(_state.value.customerSelected?.id ?: "0")
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message) }
            }
        }
    }

    fun loadMore() {
        if (isLoading || !_state.value.hasMore) return

        viewModelScope.launch {
            isLoading = true
            _state.update { it.copy(loading = true) }

            try {
                val page = loadNextPage(_state.value.config, _state.value.orders.isEmpty())

                _state.update { current ->
                    current.copy(
                        orders = current.orders + page.items,
                        hasMore = page.hasMore,
                        loading = false,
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
        }
    }

    fun updateOrder(order: OrderModel, amountPaid: Float, paymentMethod: List<PaymentMethod>) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }

            // Llamamos al nuevo flujo que descuenta deuda y crea transacción
            val result = payOrderUseCase(order, amountPaid, paymentMethod)

            if (result) {
                // Actualizamos la lista local para que la UI cambie al instante
                val updatedOrders = _state.value.orders.map {
                    if (it.docId == order.docId) {
                        it.copy(payStatus = OrderPayStatus.PAID, payed = it.payed + amountPaid)
                    } else it
                }
                _state.update {
                    it.copy(
                        orders = updatedOrders,
                        message = "Pago registrado y deuda actualizada"
                    )
                }
            } else {
                _state.update { it.copy(message = "Error al procesar el pago") }
            }
            _state.update { it.copy(loading = false) }
        }
    }

    fun cleanMessage() {
        _state.update { it.copy(message = null) }
    }

    fun updateOrderFilter(filter: OrderFilter) {
        loadNextPage.resetPagination()
        _state.update {
            it.copy(
                orders = emptyList(),
                hasMore = true,
                config = it.config.copy(payStatus = filter.value as OrderPayStatus)
            )
        }
        loadMore()
    }

    fun getCustomerName(id: String): Customer {
        return try {
            if (id == "0") return AnonymousCustomer
            val result = _state.value.customerList.first { it.id == id }
            Log.i("FeliAppOnly", "OrderPendingViewModel --- id: $id, getCustomerName: $result")
            result
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "for id $id, getCustomerName: $e")
            Customer()
        }
    }

    fun updateCustomerSelected(customer: Customer) {
        loadNextPage.resetPagination() // Importante resetear si vas a filtrar
        _state.update {
            it.copy(
                customerSelected = customer,
                orders = emptyList(), // Limpiamos para la nueva búsqueda
                hasMore = true,
                config = it.config.copy(clientId = customer.id)
            )
        }
        loadMore() // Disparamos la carga con el nuevo filtro
    }

    fun updateDateFilter(selectedMillis: Long) {
        // 1. Extraemos los componentes de fecha usando UTC (como viene del DatePicker)
        val calendarUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = selectedMillis
        }

        val year = calendarUtc.get(Calendar.YEAR)
        val month = calendarUtc.get(Calendar.MONTH)
        val day = calendarUtc.get(Calendar.DAY_OF_MONTH)

        // 2. Seteamos esos MISMOS valores en un calendario LOCAL
        val calendarLocal = Calendar.getInstance().apply { // TimeZone local por defecto
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val start = calendarLocal.timeInMillis

        // 3. Calculamos el final del día local
        calendarLocal.set(Calendar.HOUR_OF_DAY, 23)
        calendarLocal.set(Calendar.MINUTE, 59)
        calendarLocal.set(Calendar.SECOND, 59)
        calendarLocal.set(Calendar.MILLISECOND, 999)

        val end = calendarLocal.timeInMillis

        // 4. Formateamos para la UI usando el calendario local
        val dateString = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(start))

        Log.i("FeliAppOnly", "Fecha Seleccionada: $dateString")
        Log.i("FeliAppOnly", "Rango Millis: $start a $end")

        // 5. Actualizar estado y cargar
        loadNextPage.resetPagination()
        _state.update {
            it.copy(
                selectedDate = dateString,
                orders = emptyList(),
                hasMore = true,
                config = it.config.copy(dateRange = Pair(start, end))
            )
        }
        loadMore()
    }

    fun clearConfig(customer: Boolean = false, date: Boolean = false) {
        loadNextPage.resetPagination()

        _state.update { current ->
            current.copy(
                // Limpiamos la lista para dar feedback visual de carga
                orders = emptyList(),
                hasMore = true,

                // Usamos 'current' (el estado más fresco) en lugar de _state.value
                customerSelected = if (customer) null else current.customerSelected,
                selectedDate = if (date) null else current.selectedDate,

                config = current.config.copy(
                    clientId = if (customer) null else current.config.clientId,
                    dateRange = if (date) null else current.config.dateRange
                )
            )
        }

        // Al haber limpiado la lista y reseteado paginación, loadMore traerá lo nuevo
        loadMore()
    }
}