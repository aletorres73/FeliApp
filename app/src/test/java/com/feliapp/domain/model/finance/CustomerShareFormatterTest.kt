package com.feliapp.domain.model.finance

import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderPricingSummary
import com.feliapp.domain.model.order.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class CustomerShareFormatterTest {

    private val testZone: ZoneId = ZoneId.of("America/Argentina/Buenos_Aires")
    private val sampleCustomer = Customer(
        id = "c1",
        name = "María",
        lastname = "Pérez",
        phone = "11 2345-6789",
        address = "Av. Siempreviva 742",
        currentBalance = 4500.0
    )

    private fun sampleOrder(
        id: Int = 101,
        status: OrderStatus = OrderStatus.CONFIRMED,
        total: Double = 9000.0,
        payed: Double = 4500.0,
        discount: Double = 1000.0,
        items: List<OrderItem> = listOf(
            OrderItem(
                productId = "p1",
                article = "Yerba Mate 1kg",
                unitPrice = 3500.0,
                quantity = 2f,
                subtotal = 7000.0
            ),
            OrderItem(
                productId = "p2",
                article = "Queso Crema",
                unitPrice = 6000.0,
                quantity = 0.5f,
                subtotal = 3000.0
            )
        )
    ): OrderModel {
        val createdMs =
            ZonedDateTime.of(2026, 3, 15, 14, 30, 0, 0, testZone).toInstant().toEpochMilli()
        return OrderModel(
            docId = "ord-$id",
            id = id,
            status = status,
            payStatus = if (payed >= total) OrderPayStatus.PAID else OrderPayStatus.PENDING,
            items = items,
            total = total,
            payed = payed,
            createdAt = createdMs,
            discount = discount
        )
    }

    @Test
    fun `normalizePhoneForWhatsApp normalizes Argentine numbers and rejects invalid ones`() {
        assertEquals("5491123456789", normalizePhoneForWhatsApp("11 2345-6789"))
        assertEquals("5491123456789", normalizePhoneForWhatsApp("011 2345 6789"))
        assertEquals("5491123456789", normalizePhoneForWhatsApp("+54 9 11 2345-6789"))
        assertEquals("5491123456789", normalizePhoneForWhatsApp("541123456789"))
        assertEquals("5493511234567", normalizePhoneForWhatsApp("5403511234567"))
        assertNull(normalizePhoneForWhatsApp(""))
        assertNull(normalizePhoneForWhatsApp("12345"))
    }

    @Test
    fun `buildWhatsAppUrl encodes spaces as percent20 with or without phone`() {
        assertEquals(
            "https://wa.me/5491123456789?text=Hola%20mundo",
            buildWhatsAppUrl("Hola mundo", "11 2345-6789")
        )
        assertEquals(
            "https://wa.me/?text=Hola%20mundo",
            buildWhatsAppUrl("Hola mundo", "")
        )
    }

    @Test
    fun `formatOrderShareMessage formats items, discounts, partial payment and transfer info`() {
        val msg = formatOrderShareMessage(
            order = sampleOrder(),
            customer = sampleCustomer,
            settings = CustomerShareSettings(
                businessName = "FeliMarket",
                includeBusinessName = true,
                paymentInfo = "Alias: felimarket.mp",
                includePaymentInfo = true
            ),
            zoneId = testZone
        )

        assertTrue(msg.contains("*FeliMarket*"))
        assertTrue(msg.contains("*Comprobante de Venta #101*"))
        assertTrue(msg.contains("Fecha: 15/03/2026 14:30"))
        assertTrue(msg.contains("Cliente: María Pérez"))
        assertTrue(msg.contains("• 2x Yerba Mate 1kg ($ 3.500) = $ 7.000"))
        assertTrue(msg.contains("• 0.5x Queso Crema ($ 6.000) = $ 3.000"))
        assertTrue(msg.contains("Subtotal: $ 10.000"))
        assertTrue(msg.contains("Descuentos: -$ 1.000"))
        assertTrue(msg.contains("*Total: $ 9.000*"))
        assertTrue(msg.contains("Abonado: $ 4.500"))
        assertTrue(msg.contains("*Saldo pendiente: $ 4.500*"))
        assertTrue(msg.contains("Datos para transferencia:\nAlias: felimarket.mp"))
        assertTrue(msg.contains("¡Gracias por tu compra!"))
    }

    @Test
    fun `formatOrderShareMessage handles paid, cancelled and empty-item orders`() {
        val paidMsg = formatOrderShareMessage(
            order = sampleOrder(
                total = 7000.0,
                payed = 7000.0,
                discount = 0.0,
                items = emptyList()
            ),
            customer = sampleCustomer,
            settings = CustomerShareSettings(
                businessName = "FeliMarket",
                includeBusinessName = false,
                paymentInfo = "Alias: x",
                includePaymentInfo = false
            ),
            zoneId = testZone
        )
        assertFalse(paidMsg.contains("FeliMarket"))
        assertFalse(paidMsg.contains("Alias:"))
        assertTrue(paidMsg.contains("Sin artículos detallados"))
        assertTrue(paidMsg.contains("Estado de pago: Pagado"))

        val cancelledMsg = formatOrderShareMessage(
            order = sampleOrder(status = OrderStatus.CANCELLED, payed = 0.0).copy(
                pricing = OrderPricingSummary(
                    grossSubtotal = 10000.0,
                    manualDiscount = 1000.0,
                    total = 9000.0
                )
            ),
            customer = sampleCustomer,
            zoneId = testZone
        )
        assertTrue(cancelledMsg.contains("*Comprobante de Venta #101* (ANULADA)"))
        assertTrue(cancelledMsg.contains("Estado: Venta anulada"))
        assertFalse(cancelledMsg.contains("¡Gracias por tu compra!"))
    }

    @Test
    fun `formatCustomerBalanceShareMessage handles debtor, credit and settled states`() {
        val nowMs = ZonedDateTime.of(2026, 3, 20, 10, 0, 0, 0, testZone).toInstant().toEpochMilli()
        val pendingOrder = sampleOrder(id = 105, total = 6000.0, payed = 1500.0, discount = 0.0)
        val paidOrder = sampleOrder(id = 104, total = 3000.0, payed = 3000.0, discount = 0.0)
        val cancelledOrder =
            sampleOrder(id = 103, status = OrderStatus.CANCELLED, total = 2000.0, payed = 0.0)

        val debtorMsg = formatCustomerBalanceShareMessage(
            customer = sampleCustomer,
            orders = listOf(paidOrder, cancelledOrder, pendingOrder),
            settings = CustomerShareSettings(
                businessName = "FeliMarket",
                includeBusinessName = true,
                paymentInfo = "CBU 0000003100012345678901",
                includePaymentInfo = true
            ),
            hasMorePendingOrders = true,
            nowMs = nowMs,
            zoneId = testZone
        )
        assertTrue(debtorMsg.contains("*FeliMarket*"))
        assertTrue(debtorMsg.contains("*Saldo pendiente total: $ 4.500*"))
        assertTrue(debtorMsg.contains("Orden #105"))
        assertFalse(debtorMsg.contains("Orden #104"))
        assertFalse(debtorMsg.contains("Orden #103"))
        assertTrue(debtorMsg.contains("_(Se muestran las últimas 1 ventas pendientes)_"))
        assertTrue(debtorMsg.contains("CBU 0000003100012345678901"))

        val creditMsg = formatCustomerBalanceShareMessage(
            customer = sampleCustomer.copy(currentBalance = -2300.0),
            orders = emptyList(),
            nowMs = nowMs,
            zoneId = testZone
        )
        assertTrue(creditMsg.contains("*Saldo a favor: $ 2.300*"))

        val settledMsg = formatCustomerBalanceShareMessage(
            customer = sampleCustomer.copy(currentBalance = 0.0),
            orders = emptyList(),
            nowMs = nowMs,
            zoneId = testZone
        )
        assertTrue(settledMsg.contains("*Estado de cuenta: Al día ($ 0)*"))
    }
}
