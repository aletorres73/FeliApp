package com.feliapp.domain.model.local

import com.feliapp.domain.entities.OrderStatus

data class OrderModel(
    val id: String = "",
    val status: OrderStatus = OrderStatus.DRAFT,
    val items: List<OrderItem> = emptyList(),
    val total: Float = 0f,
    val createdAt: Long = System.currentTimeMillis(),
    val confirmedAt: Long? = null,
    val cancelledAt: Long? = null
)