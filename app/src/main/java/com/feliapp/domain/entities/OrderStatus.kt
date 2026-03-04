package com.feliapp.domain.entities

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

sealed class OrderPayStatusFlag(val text: String) {
    data object PayPending : OrderPayStatusFlag("A cobrar")
    data object Paid : OrderPayStatusFlag("Pagado")
}