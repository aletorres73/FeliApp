package com.feliapp.domain.model.customers

data class CustomerTransaction(
    val clientId: String,
    val orderId: String,       // El docId de la orden
    val amount: Float,         // El saldo que se suma a la deuda
    val type: TransactionType, // Tipo: Venta
    val createdAt: Long = System.currentTimeMillis(),
    val note: String = ""
)

enum class TransactionType {
    SALE,
    PAY,
    EXIT
}