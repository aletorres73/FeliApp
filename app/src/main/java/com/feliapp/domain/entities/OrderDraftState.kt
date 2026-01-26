package com.feliapp.domain.entities

import com.feliapp.domain.model.local.OrderItem

data class OrderDraftState(
    val items: List<OrderItem> = emptyList(),
    val total: Float = 0f,
    val isValid: Boolean = false
)
