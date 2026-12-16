package com.feliapp.domain.model.customers

import com.feliapp.domain.model.order.PaymentMethod

data class CustomerTransaction(
    val clientId: String?,
    val orderId: String,       // El docId de la orden
    val amount: Double,
    val type: TransactionType, // Tipo: Venta
    val createdAt: Long = System.currentTimeMillis(),
    val note: String = "",
    val paymentMethod: List<PaymentMethod>? = null,
    val debt: Double? = null,
    val balanceAfter: Double? = null,
    val discount: Double? = null
)

enum class TransactionType {
    SALE,
    PAY,
    CANCEL,
    CREDIT_NOTE,
    PAYMENT_REOPEN,
    EXIT
}