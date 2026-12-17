package com.feliapp.domain.model.finance

import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerLedgerRulesTest {

    @Test
    fun `getCustomerBalanceStatus classifies debtor, settled and credit with epsilon`() {
        assertEquals(CustomerBalanceStatus.DEBTOR, getCustomerBalanceStatus(150.0))
        assertEquals(CustomerBalanceStatus.DEBTOR, getCustomerBalanceStatus(0.01))
        assertEquals(CustomerBalanceStatus.SETTLED, getCustomerBalanceStatus(0.004))
        assertEquals(CustomerBalanceStatus.SETTLED, getCustomerBalanceStatus(0.0))
        assertEquals(CustomerBalanceStatus.SETTLED, getCustomerBalanceStatus(-0.004))
        assertEquals(CustomerBalanceStatus.CREDIT, getCustomerBalanceStatus(-0.01))
        assertEquals(CustomerBalanceStatus.CREDIT, getCustomerBalanceStatus(-5000.0))
    }

    @Test
    fun `calculateLedgerSummary separates pending debt and credit balances`() {
        val customers = listOf(
            Customer(id = "1", name = "Ana", currentBalance = 1200.5),
            Customer(id = "2", name = "Bruno", currentBalance = 0.0),
            Customer(id = "3", name = "Carla", currentBalance = -350.25),
            Customer(id = "4", name = "Diego", currentBalance = 800.0),
            Customer(id = "5", name = "Elena", currentBalance = -149.75)
        )

        val summary = calculateLedgerSummary(customers)
        assertEquals(2, summary.debtorsCount)
        assertEquals(2000.5, summary.totalPendingToCollect, 0.001)
        assertEquals(2, summary.creditCustomersCount)
        assertEquals(500.0, summary.totalCreditBalance, 0.001)
    }

    @Test
    fun `filterAndSortCustomersForLedger filters by status, sorts and searches by name, phone or id`() {
        val customers = listOf(
            Customer(
                id = "10",
                name = "Zoe",
                lastname = "Perez",
                phone = "111",
                currentBalance = 200.0
            ),
            Customer(
                id = "20",
                name = "Ana",
                lastname = "Gomez",
                phone = "222",
                currentBalance = 900.0
            ),
            Customer(
                id = "30",
                name = "Luis",
                lastname = "Diaz",
                phone = "333",
                currentBalance = -100.0
            ),
            Customer(
                id = "40",
                name = "Mara",
                lastname = "Silva",
                phone = "444",
                currentBalance = -500.0
            ),
            Customer(
                id = "50",
                name = "Beto",
                lastname = "Ruiz",
                phone = "555",
                currentBalance = 0.0
            )
        )

        val debtors = filterAndSortCustomersForLedger(customers, "", CustomerLedgerFilter.DEBTORS)
        assertEquals(listOf("20", "10"), debtors.map { it.id })

        val credit = filterAndSortCustomersForLedger(customers, "", CustomerLedgerFilter.CREDIT)
        assertEquals(listOf("40", "30"), credit.map { it.id })

        val all = filterAndSortCustomersForLedger(customers, "", CustomerLedgerFilter.ALL)
        assertEquals(listOf("20", "50", "30", "40", "10"), all.map { it.id })

        val byId = filterAndSortCustomersForLedger(customers, "30", CustomerLedgerFilter.ALL)
        assertEquals(listOf("30"), byId.map { it.id })

        val byPhone = filterAndSortCustomersForLedger(customers, "444", CustomerLedgerFilter.ALL)
        assertEquals(listOf("40"), byPhone.map { it.id })
    }

    @Test
    fun `normalizeLedgerTransaction and presentation handle all movement types including legacy SALE and PAYMENT_REOPEN`() {
        val legacySale = normalizeLedgerTransaction(
            id = "t1",
            typeRaw = "SALE",
            orderId = "o1",
            rawAmount = -400.0,
            storedDebt = null,
            balanceAfter = 400.0,
            createdAt = 1L,
            note = "Venta",
            orderTotal = 1000.0
        )
        assertEquals(600.0, legacySale.amount, 0.001)
        assertEquals(400.0, legacySale.debt!!, 0.001)
        val salePres = getLedgerTransactionPresentation(legacySale)
        assertEquals("Venta a Crédito", salePres.label)
        assertEquals("Abonado en venta", salePres.primaryLabel)
        assertEquals(600.0, salePres.primaryAmount, 0.001)
        assertEquals(400.0, salePres.debtAmount!!, 0.001)

        val cancelTx = normalizeLedgerTransaction(
            id = "t2",
            typeRaw = "cancel",
            orderId = "o1",
            rawAmount = -400.0,
            storedDebt = null,
            balanceAfter = 0.0,
            createdAt = 2L,
            note = "Anulación"
        )
        assertEquals(400.0, cancelTx.amount, 0.001)
        val cancelPres = getLedgerTransactionPresentation(cancelTx)
        assertEquals("Orden Anulada", cancelPres.label)
        assertEquals(LedgerTransactionDirection.CREDIT, cancelPres.direction)
        assertEquals(400.0, cancelPres.primaryAmount, 0.001)

        val creditNoteTx = normalizeLedgerTransaction(
            id = "t3",
            typeRaw = "CREDIT_NOTE",
            orderId = "o2",
            rawAmount = -250.0,
            storedDebt = null,
            balanceAfter = -250.0,
            createdAt = 3L,
            note = "Cambio"
        )
        val cnPres = getLedgerTransactionPresentation(creditNoteTx)
        assertEquals("Nota de Crédito / Cambio", cnPres.label)
        assertEquals(LedgerTransactionDirection.CREDIT, cnPres.direction)
        assertEquals(250.0, cnPres.primaryAmount, 0.001)

        val reopenTx = normalizeLedgerTransaction(
            id = "t4",
            typeRaw = "PAYMENT_REOPEN",
            orderId = "o3",
            rawAmount = 0.0,
            storedDebt = 750.0,
            balanceAfter = 750.0,
            createdAt = 4L,
            note = "Reapertura"
        )
        val reopenPres = getLedgerTransactionPresentation(reopenTx)
        assertEquals("Saldo Reabierto", reopenPres.label)
        assertEquals(LedgerTransactionDirection.DEBIT, reopenPres.direction)
        assertEquals(750.0, reopenPres.primaryAmount, 0.001)
    }

    @Test
    fun `formatPartialCount appends plus only when hasMore is true`() {
        assertEquals("20+", formatPartialCount(20, true))
        assertEquals("20", formatPartialCount(20, false))
        assertEquals("0", formatPartialCount(0, false))
    }

    @Test
    fun `sanitizeDecimalInput and parseDecimalInput support dot and comma and reject invalid chars`() {
        assertEquals("125.50", sanitizeDecimalInput("125,50"))
        assertEquals(125.5, parseDecimalInput("125,50")!!, 0.001)
        assertEquals(125.5, parseDecimalInput("125.50")!!, 0.001)
        assertNull(sanitizeDecimalInput("-10"))
        assertNull(sanitizeDecimalInput("12a"))
        assertNull(sanitizeDecimalInput("1.2.3"))
        assertNull(parseDecimalInput("abc"))
    }

    @Test
    fun `calculateOrderPaymentAllocation computes discount, change, transfer clamp and merged methods`() {
        val allocation = calculateOrderPaymentAllocation(
            orderTotal = 1000.0,
            alreadyPayed = 200.0,
            existingMethods = listOf(PaymentMethod(PaymentType.CASH, 200.0)),
            newCashInput = 500.0,
            newTransferInput = 400.0,
            discountAmount = 100.0
        )

        // Saldo restante = 800, descuento = 100 => saldo efectivo = 700
        // Transferencia = 400, efectivo aplicado = 300, vuelto = 200
        assertEquals(900.0, allocation.effectiveTotal, 0.001)
        assertEquals(400.0, allocation.transferToApply, 0.001)
        assertFalse(allocation.transferExceedsRemaining)
        assertEquals(300.0, allocation.cashToApply, 0.001)
        assertEquals(700.0, allocation.amountToApply, 0.001)
        assertEquals(200.0, allocation.vuelto, 0.001)
        assertEquals(0.0, allocation.remanenteFinal, 0.001)
        assertEquals(OrderPayStatus.PAID, allocation.nextPayStatus)
        assertEquals(2, allocation.newPaymentMethods.size)
        assertEquals(
            500.0,
            allocation.mergedPaymentMethods.first { it.type == PaymentType.CASH }.amount,
            0.001
        )
        assertEquals(
            400.0,
            allocation.mergedPaymentMethods.first { it.type == PaymentType.TRANSFER }.amount,
            0.001
        )

        val excessTransfer = calculateOrderPaymentAllocation(
            orderTotal = 500.0,
            alreadyPayed = 0.0,
            existingMethods = emptyList(),
            newCashInput = 0.0,
            newTransferInput = 700.0
        )
        assertTrue(excessTransfer.transferExceedsRemaining)
        assertEquals(500.0, excessTransfer.transferToApply, 0.001)
    }

    @Test
    fun `mergePaymentMethods preserves accountId and keeps distinct accounts separate`() {
        val merged = mergePaymentMethods(
            existing = listOf(
                PaymentMethod(PaymentType.TRANSFER, 200.0, accountId = "bank_main"),
                PaymentMethod(PaymentType.CASH, 100.0, accountId = null)
            ),
            added = listOf(
                PaymentMethod(PaymentType.TRANSFER, 50.0, accountId = "bank_main"),
                PaymentMethod(PaymentType.TRANSFER, 75.0, accountId = "digital_wallet"),
                PaymentMethod(PaymentType.TRANSFER, 25.0, accountId = null)
            )
        )

        assertEquals(4, merged.size)
        assertEquals(
            250.0,
            merged.first { it.type == PaymentType.TRANSFER && it.accountId == "bank_main" }.amount,
            0.001
        )
        assertEquals(
            75.0,
            merged.first { it.type == PaymentType.TRANSFER && it.accountId == "digital_wallet" }.amount,
            0.001
        )
        assertEquals(
            25.0,
            merged.first { it.type == PaymentType.TRANSFER && it.accountId == null }.amount,
            0.001
        )
        assertEquals(
            100.0,
            merged.first { it.type == PaymentType.CASH && it.accountId == null }.amount,
            0.001
        )
    }
}
