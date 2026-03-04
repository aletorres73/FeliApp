package com.feliapp.domain.model.order

data class OrderDraft(
    val items: List<OrderItem> = emptyList(),
    val total: Float = 0f,
)
