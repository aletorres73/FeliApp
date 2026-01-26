package com.feliapp.domain.model.local

data class OrderItem(
    val productId: String = "",
    val barcode: String = "",
    val branch: String = "",
    val article: String = "",
    val unitPrice: Float = 0f,
    val quantity: Int = 1,
    val subtotal: Float = 0f
)
