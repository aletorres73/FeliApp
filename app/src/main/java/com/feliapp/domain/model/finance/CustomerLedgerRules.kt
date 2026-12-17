package com.feliapp.domain.model.finance

import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.isGenericInternalProfile
import com.feliapp.domain.model.customers.isInternal
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import kotlin.math.abs
import kotlin.math.round

const val BALANCE_EPSILON = 0.005

enum class CustomerBalanceStatus {
    DEBTOR,
    SETTLED,
    CREDIT
}

enum class CustomerLedgerFilter {
    ALL,
    DEBTORS,
    CREDIT,
    INTERNAL;

    companion object {
        fun fromParam(raw: String?): CustomerLedgerFilter = when (raw?.trim()?.uppercase()) {
            "DEBTORS" -> DEBTORS
            "CREDIT" -> CREDIT
            "INTERNAL" -> INTERNAL
            else -> ALL
        }
    }
}

data class CustomerLedgerSummary(
    val debtorsCount: Int,
    val totalPendingToCollect: Double,
    val creditCustomersCount: Int,
    val totalCreditBalance: Double,
    val internalCustomersCount: Int = 0,
    val internalDebtTotal: Double = 0.0
)

enum class LedgerTransactionDirection {
    CREDIT,
    DEBIT
}

data class LedgerTransactionPresentation(
    val label: String,
    val direction: LedgerTransactionDirection,
    val primaryLabel: String,
    val primaryAmount: Double,
    val debtLabel: String? = null,
    val debtAmount: Double? = null
)

enum class PaymentDiscountType {
    AMOUNT,
    PERCENT
}

data class OrderPaymentAllocation(
    val originalBalanceRemaining: Double,
    val appliedDiscount: Double,
    val effectiveTotal: Double,
    val balanceRemaining: Double,
    val transferToApply: Double,
    val transferExceedsRemaining: Boolean,
    val cashToApply: Double,
    val amountToApply: Double,
    val totalDebtReduction: Double,
    val finalTotalPayed: Double,
    val remanenteFinal: Double,
    val vuelto: Double,
    val nextPayStatus: OrderPayStatus,
    val mergedPaymentMethods: List<PaymentMethod>,
    val newPaymentMethods: List<PaymentMethod>
)

private fun roundMoney(value: Double): Double = round(value * 100.0) / 100.0

fun customerFullName(customer: Customer): String =
    listOf(customer.name, customer.lastname)
        .map(String::trim)
        .filter(String::isNotEmpty)
        .joinToString(" ")
        .ifBlank { "Cliente ${customer.id.orEmpty()}".trim() }

fun customerInitials(customer: Customer): String {
    val first = customer.name.trim().take(1).uppercase()
    val last = customer.lastname.trim().take(1).uppercase()
    return (first + last).ifBlank { "C" }
}

fun getCustomerBalanceStatus(balance: Double?): CustomerBalanceStatus {
    val safe = balance ?: 0.0
    return when {
        safe > BALANCE_EPSILON -> CustomerBalanceStatus.DEBTOR
        safe < -BALANCE_EPSILON -> CustomerBalanceStatus.CREDIT
        else -> CustomerBalanceStatus.SETTLED
    }
}

fun calculateLedgerSummary(customers: List<Customer>): CustomerLedgerSummary {
    val internalCustomers = customers.filter { it.isInternal() || it.isGenericInternalProfile() }
    val commercialCustomers =
        customers.filterNot { it.isInternal() || it.isGenericInternalProfile() }
    val debtors =
        commercialCustomers.filter { getCustomerBalanceStatus(it.currentBalance) == CustomerBalanceStatus.DEBTOR }
    val creditCustomers =
        commercialCustomers.filter { getCustomerBalanceStatus(it.currentBalance) == CustomerBalanceStatus.CREDIT }
    val internalDebtTotal = roundMoney(
        internalCustomers
            .filter { !it.isGenericInternalProfile() && getCustomerBalanceStatus(it.currentBalance) == CustomerBalanceStatus.DEBTOR }
            .sumOf { it.currentBalance }
    )
    return CustomerLedgerSummary(
        debtorsCount = debtors.size,
        totalPendingToCollect = roundMoney(debtors.sumOf { it.currentBalance }),
        creditCustomersCount = creditCustomers.size,
        totalCreditBalance = roundMoney(creditCustomers.sumOf { abs(it.currentBalance) }),
        internalCustomersCount = internalCustomers.size,
        internalDebtTotal = internalDebtTotal
    )
}

fun filterAndSortCustomersForLedger(
    customers: List<Customer>,
    searchQuery: String,
    filter: CustomerLedgerFilter
): List<Customer> {
    val base = when (filter) {
        CustomerLedgerFilter.INTERNAL -> customers
            .filter { it.isInternal() || it.isGenericInternalProfile() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { customerFullName(it) })

        CustomerLedgerFilter.DEBTORS -> customers
            .filter {
                !it.isInternal() && !it.isGenericInternalProfile() && getCustomerBalanceStatus(
                    it.currentBalance
                ) == CustomerBalanceStatus.DEBTOR
            }
            .sortedByDescending { it.currentBalance }

        CustomerLedgerFilter.CREDIT -> customers
            .filter {
                !it.isInternal() && !it.isGenericInternalProfile() && getCustomerBalanceStatus(
                    it.currentBalance
                ) == CustomerBalanceStatus.CREDIT
            }
            .sortedBy { it.currentBalance }

        CustomerLedgerFilter.ALL -> customers
            .filterNot { it.isGenericInternalProfile() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { customerFullName(it) })
    }

    val query = searchQuery.trim()
    if (query.isEmpty()) return base

    return base.filter { customer ->
        customerFullName(customer).contains(query, ignoreCase = true) ||
                customer.phone.contains(query, ignoreCase = true) ||
                customer.id.orEmpty().contains(query, ignoreCase = true)
    }
}

fun normalizeLedgerTransaction(
    id: String,
    typeRaw: String?,
    orderId: String,
    rawAmount: Double,
    storedDebt: Double?,
    balanceAfter: Double?,
    createdAt: Long,
    note: String,
    orderTotal: Double? = null
): CustomerLedgerTransaction {
    val type = typeRaw?.trim()?.uppercase().orEmpty().ifBlank { "EXIT" }
    val debt = if (type == "SALE") storedDebt ?: abs(rawAmount) else storedDebt

    val amount = when {
        type == "PAY" || type == "CANCEL" || type == "CREDIT_NOTE" -> abs(rawAmount)
        type == "SALE" && storedDebt == null && orderTotal != null ->
            (orderTotal - abs(rawAmount)).coerceAtLeast(0.0)

        type == "SALE" && storedDebt == null -> 0.0
        else -> rawAmount
    }

    return CustomerLedgerTransaction(
        id = id,
        orderId = orderId,
        type = type,
        amount = roundMoney(amount),
        debt = debt?.let(::roundMoney),
        balanceAfter = balanceAfter?.let(::roundMoney),
        createdAt = createdAt,
        note = note
    )
}

fun getLedgerTransactionPresentation(
    tx: CustomerLedgerTransaction
): LedgerTransactionPresentation = when (tx.type.uppercase()) {
    "SALE" -> LedgerTransactionPresentation(
        label = "Venta a Crédito",
        direction = LedgerTransactionDirection.DEBIT,
        primaryLabel = "Abonado en venta",
        primaryAmount = tx.amount,
        debtLabel = if (tx.debt != null) "Deuda registrada" else null,
        debtAmount = tx.debt
    )

    "PAY" -> LedgerTransactionPresentation(
        label = "Pago Recibido",
        direction = LedgerTransactionDirection.CREDIT,
        primaryLabel = "Monto abonado",
        primaryAmount = tx.amount
    )

    "CANCEL" -> LedgerTransactionPresentation(
        label = "Orden Anulada",
        direction = LedgerTransactionDirection.CREDIT,
        primaryLabel = "Reducción de saldo",
        primaryAmount = tx.amount
    )

    "CREDIT_NOTE" -> LedgerTransactionPresentation(
        label = "Nota de Crédito / Cambio",
        direction = LedgerTransactionDirection.CREDIT,
        primaryLabel = "Crédito aplicado",
        primaryAmount = tx.amount
    )

    "PAYMENT_REOPEN" -> LedgerTransactionPresentation(
        label = "Saldo Reabierto",
        direction = LedgerTransactionDirection.DEBIT,
        primaryLabel = "Saldo reabierto",
        primaryAmount = tx.debt ?: tx.amount
    )

    else -> LedgerTransactionPresentation(
        label = "Movimiento",
        direction = LedgerTransactionDirection.DEBIT,
        primaryLabel = "Monto",
        primaryAmount = tx.amount,
        debtLabel = if ((tx.debt ?: 0.0) > 0.0) "Deuda" else null,
        debtAmount = tx.debt?.takeIf { it > 0.0 }
    )
}

fun formatPartialCount(count: Int, hasMore: Boolean): String =
    if (hasMore) "${count}+" else count.toString()

fun sanitizeDecimalInput(raw: String): String? {
    if (raw.isEmpty()) return ""
    val normalized = raw.replace(',', '.')
    if (normalized.any { !it.isDigit() && it != '.' }) return null
    if (normalized.count { it == '.' } > 1) return null
    return normalized
}

fun parseDecimalInput(raw: String): Double? {
    val sanitized = sanitizeDecimalInput(raw.trim()) ?: return null
    if (sanitized.isEmpty() || sanitized == ".") return null
    return sanitized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
}

fun calculatePaymentDiscountAmount(
    balanceRemaining: Double,
    discountType: PaymentDiscountType,
    rawValue: Double
): Double {
    val safeBalance = balanceRemaining.coerceAtLeast(0.0)
    if (safeBalance <= 0.0 || !rawValue.isFinite() || rawValue <= 0.0) return 0.0
    return when (discountType) {
        PaymentDiscountType.PERCENT -> {
            val clampedPct = rawValue.coerceIn(0.0, 100.0)
            roundMoney(((safeBalance * clampedPct) / 100.0).coerceAtMost(safeBalance))
        }

        PaymentDiscountType.AMOUNT -> roundMoney(rawValue.coerceAtMost(safeBalance))
    }
}

fun calculateOrderPaymentAllocation(
    orderTotal: Double,
    alreadyPayed: Double,
    existingMethods: List<PaymentMethod>?,
    newCashInput: Double,
    newTransferInput: Double,
    discountAmount: Double = 0.0
): OrderPaymentAllocation {
    val safeTotal = orderTotal.coerceAtLeast(0.0)
    val safeAlreadyPayed = alreadyPayed.coerceAtLeast(0.0)
    val originalBalanceRemaining = roundMoney((safeTotal - safeAlreadyPayed).coerceAtLeast(0.0))
    val appliedDiscount = roundMoney(discountAmount.coerceIn(0.0, originalBalanceRemaining))
    val effectiveTotal = roundMoney((safeTotal - appliedDiscount).coerceAtLeast(safeAlreadyPayed))
    val balanceRemaining =
        roundMoney((originalBalanceRemaining - appliedDiscount).coerceAtLeast(0.0))

    val rawCash = newCashInput.coerceAtLeast(0.0)
    val rawTransfer = newTransferInput.coerceAtLeast(0.0)

    val transferExceedsRemaining = rawTransfer > balanceRemaining + BALANCE_EPSILON
    val transferToApply = roundMoney(rawTransfer.coerceAtMost(balanceRemaining))
    val maxCashNeeded = roundMoney((balanceRemaining - transferToApply).coerceAtLeast(0.0))
    val cashToApply = roundMoney(rawCash.coerceAtMost(maxCashNeeded))

    val amountToApply = roundMoney(cashToApply + transferToApply)
    val totalDebtReduction = roundMoney(amountToApply + appliedDiscount)
    val finalTotalPayed = roundMoney(safeAlreadyPayed + amountToApply)
    val remanenteFinal = roundMoney((effectiveTotal - finalTotalPayed).coerceAtLeast(0.0))
    val vuelto = roundMoney((rawCash - cashToApply).coerceAtLeast(0.0))
    val nextPayStatus = if (remanenteFinal <= BALANCE_EPSILON) {
        OrderPayStatus.PAID
    } else {
        OrderPayStatus.PENDING
    }

    val newPaymentMethods = buildList {
        if (cashToApply > 0.0) add(PaymentMethod(type = PaymentType.CASH, amount = cashToApply))
        if (transferToApply > 0.0) add(
            PaymentMethod(
                type = PaymentType.TRANSFER,
                amount = transferToApply
            )
        )
    }

    val mergedPaymentMethods = mergePaymentMethods(existingMethods, newPaymentMethods)

    return OrderPaymentAllocation(
        originalBalanceRemaining = originalBalanceRemaining,
        appliedDiscount = appliedDiscount,
        effectiveTotal = effectiveTotal,
        balanceRemaining = balanceRemaining,
        transferToApply = transferToApply,
        transferExceedsRemaining = transferExceedsRemaining,
        cashToApply = cashToApply,
        amountToApply = amountToApply,
        totalDebtReduction = totalDebtReduction,
        finalTotalPayed = finalTotalPayed,
        remanenteFinal = remanenteFinal,
        vuelto = vuelto,
        nextPayStatus = nextPayStatus,
        mergedPaymentMethods = mergedPaymentMethods,
        newPaymentMethods = newPaymentMethods
    )
}

fun mergePaymentMethods(
    existing: List<PaymentMethod>?,
    added: List<PaymentMethod>?
): List<PaymentMethod> {
    val result = (existing ?: emptyList())
        .map {
            PaymentMethod(
                type = it.type,
                amount = roundMoney(it.amount),
                accountId = it.accountId?.trim()?.takeIf(String::isNotEmpty)
            )
        }
        .toMutableList()

    (added ?: emptyList()).forEach { incoming ->
        if (incoming.amount <= 0.0) return@forEach
        val incomingAccountId = incoming.accountId?.trim()?.takeIf(String::isNotEmpty)
        val idx = result.indexOfFirst {
            it.type == incoming.type && it.accountId.orEmpty() == incomingAccountId.orEmpty()
        }
        if (idx >= 0) {
            val prev = result[idx]
            result[idx] = prev.copy(
                amount = roundMoney(prev.amount + incoming.amount),
                accountId = prev.accountId ?: incomingAccountId
            )
        } else {
            result.add(
                PaymentMethod(
                    type = incoming.type,
                    amount = roundMoney(incoming.amount),
                    accountId = incomingAccountId
                )
            )
        }
    }
    return result
}
