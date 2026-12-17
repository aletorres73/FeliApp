package com.feliapp.domain.model.order

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderLifecycleRulesTest {

    @Test
    fun `calculateCancellationBalanceImpact handles CREDIT, REFUNDED and zero payed`() {
        val credit = calculateCancellationBalanceImpact(1000.0, 300.0, "CREDIT")
        assertEquals(700.0, credit.originalDebt, 0.001)
        assertEquals(300.0, credit.creditFromDeposit, 0.001)
        assertEquals(1000.0, credit.totalBalanceReduction, 0.001)

        val refunded = calculateCancellationBalanceImpact(1000.0, 300.0, "REFUNDED")
        assertEquals(700.0, refunded.originalDebt, 0.001)
        assertEquals(0.0, refunded.creditFromDeposit, 0.001)
        assertEquals(700.0, refunded.totalBalanceReduction, 0.001)

        val unpaid = calculateCancellationBalanceImpact(1000.0, 0.0, "CREDIT")
        assertEquals(1000.0, unpaid.totalBalanceReduction, 0.001)
        assertEquals(0.0, unpaid.creditFromDeposit, 0.001)
    }

    @Test
    fun `calculateOrderDeliveryProgress computes pending, partial, full and legacy defaults`() {
        val itemsPending = listOf(
            OrderItem(productId = "p1", quantity = 2f, deliveredQuantity = 0f),
            OrderItem(productId = "p2", quantity = 3f, deliveredQuantity = 1f)
        )
        val partial = calculateOrderDeliveryProgress(itemsPending, "PENDING")
        assertEquals(5.0, partial.totalOrdered, 0.001)
        assertEquals(1.0, partial.totalDelivered, 0.001)
        assertFalse(partial.isFullyDelivered)
        assertTrue(partial.isPartiallyDelivered)
        assertEquals("PENDING", partial.nextDeliveryStatus)

        val legacyNoStatus = listOf(
            OrderItem(productId = "p1", quantity = 2f, deliveredQuantity = null)
        )
        val legacy = calculateOrderDeliveryProgress(legacyNoStatus, null)
        assertTrue(legacy.isFullyDelivered)
        assertEquals("DELIVERED", legacy.nextDeliveryStatus)
        assertEquals(2.0, legacy.totalDelivered, 0.001)

        assertEquals("PENDING", normalizeOrderDeliveryStatus("pending"))
        assertEquals("DELIVERED", normalizeOrderDeliveryStatus(null))
    }
}
