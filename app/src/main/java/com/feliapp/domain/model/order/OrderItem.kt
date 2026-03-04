package com.feliapp.domain.model.order

data class OrderItem(
    val productId: String = "",
    val barcode: String = "",
    val branch: String = "",
    val article: String = "",
    val unitPrice: Float = 0f,
    val quantity: Float = 1f,
    val subtotal: Float = 0f
)
