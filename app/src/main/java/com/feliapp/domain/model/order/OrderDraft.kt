package com.feliapp.domain.model.order

data class OrderDraft(
    val items: List<OrderItem> = emptyList(),
    val total: Float = 0f,
    val subtotal: Float = 0f,
    val comments: String? = null
)
