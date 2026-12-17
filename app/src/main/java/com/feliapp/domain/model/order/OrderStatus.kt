package com.feliapp.domain.model.order

enum class OrderStatus {
    DRAFT,
    CONFIRMED,
    CANCELLED,
    PENDING,
}

enum class OrderPayStatus {
    PENDING,
    PAID
}

enum class PaymentType {
    CASH,
    TRANSFER,
    MIXED,
    QR,
    CARD
}

data class PaymentMethod(
    var type: PaymentType = PaymentType.CASH,
    val amount: Double = 0.0,
    val accountId: String? = null
)

sealed class OrderStatusText(val text: String) {
    data object Draft : OrderStatusText("Borrador")
    data object Confirmed : OrderStatusText("Confirmado")
    data object Cancelled : OrderStatusText("Cancelado")
    data object Pending : OrderStatusText("Pendiente")
}

sealed class OrderPayStatusText(val text: String) {
    data object PayPending : OrderPayStatusText("A cobrar")
    data object Paid : OrderPayStatusText("Pagado")
}
