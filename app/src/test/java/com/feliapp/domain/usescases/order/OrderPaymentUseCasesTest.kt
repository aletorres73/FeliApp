package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.Page
import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderQueryConfig
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderPaymentUseCasesTest {

    private class FakeOrderRepository(
        var returnResult: Boolean = true
    ) : OrderRepositoryInterface {
        var lastUpdatedOrder: OrderModel? = null
        var lastAmountPaid: Double? = null
        var lastTransaction: CustomerTransaction? = null
        var lastDiscount: Double? = null
        var callCount: Int = 0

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
            callCount++
            lastUpdatedOrder = updatedOrder
            lastAmountPaid = amountPaid
            lastTransaction = transaction
            lastDiscount = discountAmount
            return returnResult
        }
    }

    private class FakeOrderDraftRepository : OrderDraftRepository {
        var committedOrder: OrderModel? = null
        var committedTransaction: CustomerTransaction? = null
        var commitCalls: Int = 0

        override fun observe(): Flow<OrderDraft> = emptyFlow()
        override fun update(newDraft: OrderDraft) = Unit
        override fun clearOrder() = Unit
        override suspend fun commitOrder(order: OrderModel): Boolean = true
        override suspend fun commitWhitTransaction(
            order: OrderModel,
            transaction: CustomerTransaction?
        ): Boolean {
            commitCalls++
            committedOrder = order
            committedTransaction = transaction
            return true
        }
    }

    @Test
    fun `PayOrderUseCase rejects cancelled and already paid orders`() = runTest {
        val repo = FakeOrderRepository()
        val useCase = PayOrderUseCase(repo)

        val cancelledOrder = OrderModel(
            docId = "doc-1",
            id = 1,
            status = OrderStatus.CANCELLED,
            payStatus = OrderPayStatus.PENDING,
            total = 500.0,
            payed = 0.0,
            client = "12"
        )
        assertFalse(useCase(cancelledOrder, 500.0, listOf(PaymentMethod(PaymentType.CASH, 500.0))))

        val paidOrder = cancelledOrder.copy(
            status = OrderStatus.CONFIRMED,
            payStatus = OrderPayStatus.PAID,
            payed = 500.0
        )
        assertFalse(useCase(paidOrder, 100.0, listOf(PaymentMethod(PaymentType.CASH, 100.0))))
        assertEquals(0, repo.callCount)
    }

    @Test
    fun `PayOrderUseCase skips customer transaction for anonymous client ids`() = runTest {
        val repo = FakeOrderRepository()
        val useCase = PayOrderUseCase(repo)

        val orderWithZeroClient = OrderModel(
            docId = "doc-2",
            id = 2,
            status = OrderStatus.CONFIRMED,
            payStatus = OrderPayStatus.PENDING,
            total = 300.0,
            payed = 0.0,
            client = "0"
        )
        val ok = useCase(orderWithZeroClient, 300.0, listOf(PaymentMethod(PaymentType.CASH, 300.0)))
        assertTrue(ok)
        assertNull(repo.lastTransaction)
    }

    @Test
    fun `PayOrderUseCase applies partial payment with discount and creates transaction`() =
        runTest {
            val repo = FakeOrderRepository()
            val useCase = PayOrderUseCase(repo)
            val order = OrderModel(
                docId = "doc-3",
                id = 15,
                status = OrderStatus.CONFIRMED,
                payStatus = OrderPayStatus.PENDING,
                total = 1000.0,
                payed = 200.0,
                client = "42"
            )
            val methods = listOf(PaymentMethod(PaymentType.TRANSFER, 300.0))

            val ok =
                useCase(order, amountPaid = 300.0, paymentMethod = methods, discountAmount = 100.0)
            assertTrue(ok)
            assertEquals(900.0, repo.lastUpdatedOrder!!.total, 0.001)
            assertEquals(500.0, repo.lastUpdatedOrder!!.payed, 0.001)
            assertEquals(OrderPayStatus.PENDING, repo.lastUpdatedOrder!!.payStatus)
            assertNotNull(repo.lastTransaction)
            assertEquals("42", repo.lastTransaction!!.clientId)
            assertEquals(300.0, repo.lastTransaction!!.amount, 0.001)
            assertEquals(100.0, repo.lastTransaction!!.discount!!, 0.001)
        }

    @Test
    fun `CommitOrderUseCase blocks partial payment and pending debt for anonymous customer`() =
        runTest {
            val draftRepo = FakeOrderDraftRepository()
            val commitUseCase = CommitOrderUseCase(draftRepo)
            val draft = OrderDraft(total = 1000.0, customer = AnonymousCustomer)

            // Parcial en consumidor final => bloqueado
            assertFalse(
                commitUseCase(
                    draft = draft,
                    payStatus = OrderPayStatus.PAID,
                    customerPayment = 500.0,
                    customer = AnonymousCustomer,
                    paymentMethod = listOf(PaymentMethod(PaymentType.CASH, 500.0))
                )
            )
            // Fiado en consumidor final => bloqueado
            assertFalse(
                commitUseCase(
                    draft = draft,
                    payStatus = OrderPayStatus.PENDING,
                    customerPayment = 0.0,
                    customer = AnonymousCustomer,
                    paymentMethod = null
                )
            )
            assertEquals(0, draftRepo.commitCalls)

            // Pago total en consumidor final => permitido sin transacción de cliente
            assertTrue(
                commitUseCase(
                    draft = draft,
                    payStatus = OrderPayStatus.PAID,
                    customerPayment = 1000.0,
                    customer = AnonymousCustomer,
                    paymentMethod = listOf(PaymentMethod(PaymentType.CASH, 1000.0))
                )
            )
            assertEquals(1, draftRepo.commitCalls)
            assertNull(draftRepo.committedTransaction)

            // Pago parcial en cliente registrado => permitido con transacción SALE
            val client = Customer(id = "7", name = "Lucia")
            val itemDraft = draft.copy(
                customer = client,
                items = listOf(
                    OrderItem(
                        productId = "p1",
                        article = "Yerba",
                        unitPrice = 500.0,
                        quantity = 2f,
                        subtotal = 1000.0,
                        unitCost = 350.0,
                        saleWeight = false
                    )
                )
            )
            assertTrue(
                commitUseCase(
                    draft = itemDraft,
                    payStatus = OrderPayStatus.PENDING,
                    customerPayment = 400.0,
                    customer = client,
                    paymentMethod = listOf(PaymentMethod(PaymentType.CASH, 400.0))
                )
            )
            val committedOrder = draftRepo.committedOrder!!
            assertEquals(400.0, committedOrder.initialPayed!!, 0.001)
            assertEquals(
                listOf(PaymentMethod(PaymentType.CASH, 400.0)),
                committedOrder.initialPaymentMethod
            )
            assertEquals("DELIVERED", committedOrder.deliveryStatus)
            assertNotNull(committedOrder.deliveredAt)
            assertEquals(2f, committedOrder.items.single().deliveredQuantity!!, 0.001f)
            assertEquals(350.0, committedOrder.items.single().unitCost!!, 0.001)
            assertNotNull(draftRepo.committedTransaction)
            assertEquals(600.0, draftRepo.committedTransaction!!.debt!!, 0.001)

            // Orden pendiente de retiro => deliveredAt nulo y deliveredQuantity = 0
            val pendingDeliveryDraft = itemDraft.copy(deliveryStatus = "PENDING")
            assertTrue(
                commitUseCase(
                    draft = pendingDeliveryDraft,
                    payStatus = OrderPayStatus.PAID,
                    customerPayment = 1000.0,
                    customer = client,
                    paymentMethod = listOf(PaymentMethod(PaymentType.CASH, 1000.0))
                )
            )
            val pendingOrder = draftRepo.committedOrder!!
            assertEquals("PENDING", pendingOrder.deliveryStatus)
            assertNull(pendingOrder.deliveredAt)
            assertEquals(0f, pendingOrder.items.single().deliveredQuantity!!, 0.001f)
        }
}
