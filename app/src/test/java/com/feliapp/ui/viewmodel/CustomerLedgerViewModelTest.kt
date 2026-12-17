package com.feliapp.ui.viewmodel

import com.feliapp.domain.entities.Page
import com.feliapp.domain.interfaces.CustomerRepositoryInterface
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerProfileUpdate
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.finance.CustomerLedger
import com.feliapp.domain.model.finance.CustomerLedgerFilter
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderQueryConfig
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.usescases.order.PayOrderUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerLedgerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeCustomerRepository(
        initialCustomers: List<Customer> = emptyList()
    ) : CustomerRepositoryInterface {
        val customers = initialCustomers.toMutableList()
        var nextId = 100
        var failNextCustomersLoad = false
        var invalidateCacheCalls = 0
        var lastForceRefresh: Boolean? = null
        var ledgerLoader: (suspend (Customer, Int, Int, Boolean) -> CustomerLedger)? = null

        override suspend fun saveClient(customer: Customer): String {
            val id = (nextId++).toString()
            customers.add(customer.copy(id = id, currentBalance = 0.0, lastPurchaseDate = null))
            return id
        }

        override suspend fun getCustomers(forceRefresh: Boolean): List<Customer> {
            lastForceRefresh = forceRefresh
            if (failNextCustomersLoad) {
                failNextCustomersLoad = false
                throw RuntimeException("Error de red")
            }
            return customers.toList()
        }

        override suspend fun updateCustomerProfile(id: String, profile: CustomerProfileUpdate) {
            val idx = customers.indexOfFirst { it.id == id }
            if (idx >= 0) {
                // Preserva currentBalance y lastPurchaseDate intactos
                val prev = customers[idx]
                customers[idx] = prev.copy(
                    name = profile.name.trim(),
                    lastname = profile.lastname.trim(),
                    phone = profile.phone.trim(),
                    address = profile.address.trim()
                )
            }
        }

        override suspend fun updateCustomer(customer: Customer) {
            updateCustomerProfile(
                customer.id.orEmpty(),
                CustomerProfileUpdate(
                    customer.name,
                    customer.lastname,
                    customer.phone,
                    customer.address
                )
            )
        }

        override suspend fun getCustomerLedger(
            customer: Customer,
            ordersLimit: Int,
            transactionsLimit: Int,
            onlyPending: Boolean
        ): CustomerLedger {
            ledgerLoader?.let { return it(customer, ordersLimit, transactionsLimit, onlyPending) }
            return CustomerLedger(
                customer = customer,
                orders = emptyList(),
                transactions = emptyList(),
                hasMoreOrders = false,
                hasMoreTransactions = false
            )
        }

        override fun invalidateCache() {
            invalidateCacheCalls++
        }
    }

    private class FakeOrderRepository(
        var paymentSucceeds: Boolean = true,
        var onPaymentSuccess: (() -> Unit)? = null
    ) : OrderRepositoryInterface {
        override fun observeOrders(): Flow<List<OrderModel>> = emptyFlow()
        override suspend fun loadNextPage(
            config: OrderQueryConfig,
            isFirstPage: Boolean
        ): Page<OrderModel> =
            Page(emptyList(), false)

        override fun resetPagination() = Unit
        override suspend fun getRecentSalesByProduct(daysHistory: Int): Map<String, Float> =
            emptyMap()

        override suspend fun payOrderWithTransaction(
            updatedOrder: OrderModel,
            amountPaid: Double,
            transaction: CustomerTransaction?,
            discountAmount: Double
        ): Boolean {
            if (paymentSucceeds) onPaymentSuccess?.invoke()
            return paymentSucceeds
        }
    }

    @Test
    fun `onEnterScreen always resets to list and applies initial filter without locking it`() =
        runTest {
            val c1 = Customer(id = "1", name = "Ana", currentBalance = 500.0)
            val c2 = Customer(id = "2", name = "Beto", currentBalance = -100.0)
            val repo = FakeCustomerRepository(listOf(c1, c2))
            val orderRepo = FakeOrderRepository()
            val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)

            vm.onEnterScreen(CustomerLedgerFilter.DEBTORS)
            advanceUntilIdle()
            assertFalse(vm.state.value.isDetailView)
            assertEquals(CustomerLedgerFilter.DEBTORS, vm.state.value.filter)
            assertEquals(listOf("1"), vm.state.value.displayedCustomers.map { it.id })

            // El usuario puede cambiar libremente de filtro
            vm.setFilter(CustomerLedgerFilter.CREDIT)
            assertEquals(listOf("2"), vm.state.value.displayedCustomers.map { it.id })

            // Entra a detalle y luego reingresa a la pantalla => vuelve a lista
            vm.selectCustomer(c2)
            advanceUntilIdle()
            assertTrue(vm.state.value.isDetailView)

            vm.onEnterScreen(null)
            advanceUntilIdle()
            assertFalse(vm.state.value.isDetailView)
            assertNull(vm.state.value.selectedCustomerId)
            assertEquals(CustomerLedgerFilter.ALL, vm.state.value.filter)
        }

    @Test
    fun `createCustomer opens detail view directly for the created customer`() = runTest {
        val repo = FakeCustomerRepository()
        val orderRepo = FakeOrderRepository()
        val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)
        val events = mutableListOf<CustomerLedgerEvent>()
        val collector = launch { vm.events.collect { events.add(it) } }

        vm.createCustomer(
            CustomerProfileUpdate(
                name = "Sofia",
                lastname = "Lopez",
                phone = "123",
                address = "Calle 1"
            )
        )
        advanceUntilIdle()

        assertTrue(vm.state.value.isDetailView)
        assertEquals("100", vm.state.value.selectedCustomerId)
        assertEquals("Sofia", vm.state.value.selectedCustomer?.name)
        assertEquals("Calle 1", vm.state.value.selectedCustomer?.address)
        assertTrue(events.contains(CustomerLedgerEvent.CloseCustomerForm))
        collector.cancel()
    }

    @Test
    fun `updateCustomerProfile preserves currentBalance and lastPurchaseDate`() = runTest {
        val customer = Customer(
            id = "1",
            name = "Juan",
            lastname = "Old",
            currentBalance = 1450.0,
            lastPurchaseDate = 99999L
        )
        val repo = FakeCustomerRepository(listOf(customer))
        val orderRepo = FakeOrderRepository()
        val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)

        vm.onEnterScreen()
        advanceUntilIdle()
        vm.selectCustomer(customer)
        advanceUntilIdle()

        // Simula cobro concurrente en backend antes de guardar edición
        repo.customers[0] =
            repo.customers[0].copy(currentBalance = 950.0, lastPurchaseDate = 123456L)

        vm.updateCustomerProfile(
            "1",
            CustomerProfileUpdate(
                name = "Juan",
                lastname = "Nuevo",
                phone = "555",
                address = "Av 9"
            )
        )
        advanceUntilIdle()

        val updated = vm.state.value.selectedCustomer!!
        assertEquals("Nuevo", updated.lastname)
        assertEquals("Av 9", updated.address)
        assertEquals(950.0, updated.currentBalance, 0.001)
        assertEquals(123456L, updated.lastPurchaseDate)
    }

    @Test
    fun `registerOrderPayment emits error without closing sheet when PayOrderUseCase returns false`() =
        runTest {
            val customer = Customer(id = "1", name = "Ana", currentBalance = 500.0)
            val order = OrderModel(
                docId = "ord-1",
                id = 10,
                status = OrderStatus.CONFIRMED,
                payStatus = OrderPayStatus.PENDING,
                total = 500.0,
                payed = 0.0,
                client = "1"
            )
            val repo = FakeCustomerRepository(listOf(customer))
            val orderRepo = FakeOrderRepository(paymentSucceeds = false)
            val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)
            val events = mutableListOf<CustomerLedgerEvent>()
            val collector = launch { vm.events.collect { events.add(it) } }

            vm.selectCustomer(customer)
            advanceUntilIdle()

            vm.registerOrderPayment(order, 500.0, listOf(PaymentMethod(PaymentType.CASH, 500.0)))
            advanceUntilIdle()

            assertFalse(events.contains(CustomerLedgerEvent.ClosePaymentSheet))
            assertTrue(events.any { it is CustomerLedgerEvent.ShowError })
            collector.cancel()
        }

    @Test
    fun `registerOrderPayment invalidates cache and refreshes updated balance on success`() =
        runTest {
            val customer = Customer(id = "1", name = "Ana", currentBalance = 500.0)
            val order = OrderModel(
                docId = "ord-1",
                id = 10,
                status = OrderStatus.CONFIRMED,
                payStatus = OrderPayStatus.PENDING,
                total = 500.0,
                payed = 0.0,
                client = "1"
            )
            val repo = FakeCustomerRepository(listOf(customer))
            val orderRepo = FakeOrderRepository(
                paymentSucceeds = true,
                onPaymentSuccess = {
                    repo.customers[0] = repo.customers[0].copy(currentBalance = 200.0)
                }
            )
            val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)
            val events = mutableListOf<CustomerLedgerEvent>()
            val collector = launch { vm.events.collect { events.add(it) } }

            vm.selectCustomer(customer)
            advanceUntilIdle()

            vm.registerOrderPayment(order, 300.0, listOf(PaymentMethod(PaymentType.CASH, 300.0)))
            advanceUntilIdle()

            assertTrue(repo.invalidateCacheCalls >= 1)
            assertEquals(true, repo.lastForceRefresh)
            assertEquals(200.0, vm.state.value.selectedCustomer?.currentBalance ?: -1.0, 0.001)
            assertEquals(200.0, vm.state.value.ledger?.customer?.currentBalance ?: -1.0, 0.001)
            assertTrue(events.contains(CustomerLedgerEvent.ClosePaymentSheet))
            collector.cancel()
        }

    @Test
    fun `loadCustomers exposes error and recovers on retry`() = runTest {
        val repo = FakeCustomerRepository(listOf(Customer(id = "1", name = "Ana")))
        repo.failNextCustomersLoad = true
        val orderRepo = FakeOrderRepository()
        val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)

        vm.loadCustomers(forceRefresh = true)
        advanceUntilIdle()
        assertNotNull(vm.state.value.customersError)

        vm.loadCustomers(forceRefresh = true)
        advanceUntilIdle()
        assertNull(vm.state.value.customersError)
        assertEquals(1, vm.state.value.customers.size)
    }

    @Test
    fun `switching customers cancels previous ledger load to prevent stale overwrite`() = runTest {
        val c1 = Customer(id = "1", name = "Primero", currentBalance = 100.0)
        val c2 = Customer(id = "2", name = "Segundo", currentBalance = 200.0)
        val gateC1 = CompletableDeferred<CustomerLedger>()
        val repo = FakeCustomerRepository(listOf(c1, c2)).apply {
            ledgerLoader = { customer, _, _, _ ->
                if (customer.id == "1") {
                    gateC1.await()
                } else {
                    CustomerLedger(
                        customer = customer,
                        orders = emptyList(),
                        transactions = emptyList()
                    )
                }
            }
        }
        val orderRepo = FakeOrderRepository()
        val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)

        vm.selectCustomer(c1)
        vm.selectCustomer(c2)
        advanceUntilIdle()

        // Si c1 resolviera tarde, no debe pisar a c2
        gateC1.complete(
            CustomerLedger(
                customer = c1,
                orders = emptyList(),
                transactions = emptyList()
            )
        )
        advanceUntilIdle()

        assertEquals("2", vm.state.value.selectedCustomerId)
        assertEquals("2", vm.state.value.ledger?.customer?.id)
    }

    @Test
    fun `prepareBalanceShare skips extra fetch when ledger has no more orders`() = runTest {
        val c1 = Customer(id = "1", name = "María", currentBalance = 1500.0)
        val ord = OrderModel(
            docId = "o1",
            id = 1,
            total = 1500.0,
            payed = 0.0,
            status = OrderStatus.CONFIRMED
        )
        var ledgerCalls = 0
        val repo = FakeCustomerRepository(listOf(c1)).apply {
            ledgerLoader = { customer, _, _, _ ->
                ledgerCalls++
                CustomerLedger(
                    customer = customer,
                    orders = listOf(ord),
                    transactions = emptyList(),
                    hasMoreOrders = false
                )
            }
        }
        val orderRepo = FakeOrderRepository()
        val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)

        vm.selectCustomer(c1)
        advanceUntilIdle()
        assertEquals(1, ledgerCalls)

        vm.prepareBalanceShare()
        advanceUntilIdle()

        assertEquals(1, ledgerCalls)
        assertFalse(vm.state.value.isLoadingShareBalance)
        assertFalse(vm.state.value.shareBalanceHasMore)
        assertEquals(1, vm.state.value.shareBalanceOrders.size)
        assertNull(vm.state.value.shareBalanceWarning)
    }

    @Test
    fun `prepareBalanceShare fetches pending orders with limit 200 when debtor hasMoreOrders`() =
        runTest {
            val c1 = Customer(id = "1", name = "María", currentBalance = 3500.0)
            val partialOrd = OrderModel(
                docId = "o1",
                id = 1,
                total = 1500.0,
                payed = 0.0,
                status = OrderStatus.CONFIRMED
            )
            val fullOrd = OrderModel(
                docId = "o2",
                id = 2,
                total = 2000.0,
                payed = 0.0,
                status = OrderStatus.CONFIRMED
            )
            var capturedLimit: Int? = null
            var capturedOnlyPending: Boolean? = null
            val repo = FakeCustomerRepository(listOf(c1)).apply {
                ledgerLoader = { customer, ordersLimit, _, onlyPending ->
                    if (onlyPending) {
                        capturedLimit = ordersLimit
                        capturedOnlyPending = onlyPending
                        CustomerLedger(
                            customer = customer,
                            orders = listOf(partialOrd, fullOrd),
                            transactions = emptyList(),
                            hasMoreOrders = false
                        )
                    } else {
                        CustomerLedger(
                            customer = customer,
                            orders = listOf(partialOrd),
                            transactions = emptyList(),
                            hasMoreOrders = true
                        )
                    }
                }
            }
            val orderRepo = FakeOrderRepository()
            val vm = CustomerLedgerViewModel(repo, PayOrderUseCase(orderRepo), orderRepo)

            vm.selectCustomer(c1)
            advanceUntilIdle()

            vm.prepareBalanceShare()
            advanceUntilIdle()

            assertEquals(200, capturedLimit)
            assertEquals(true, capturedOnlyPending)
            assertFalse(vm.state.value.isLoadingShareBalance)
            assertFalse(vm.state.value.shareBalanceHasMore)
            assertEquals(2, vm.state.value.shareBalanceOrders.size)
        }
}
