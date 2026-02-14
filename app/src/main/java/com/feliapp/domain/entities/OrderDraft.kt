package com.feliapp.domain.entities

import com.feliapp.domain.model.OrderItem

data class OrderDraft(
    val items: List<OrderItem> = emptyList(),
    val total: Float = 0f,
)
