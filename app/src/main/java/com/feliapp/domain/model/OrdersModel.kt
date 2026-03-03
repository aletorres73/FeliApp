package com.feliapp.domain.model

import com.feliapp.data.remote.RemoteOrder
import com.feliapp.domain.entities.OrderPayStatus
import com.feliapp.domain.entities.OrderStatus

data class OrderModel(
    val id: Int = 0,
    val status: OrderStatus = OrderStatus.DRAFT,
    val payStatus: OrderPayStatus = OrderPayStatus.PENDING,
    val items: List<OrderItem> = emptyList(),
    val total: Float = 0f,
    val payed: Float = 0f,
    val createdAt: Long = System.currentTimeMillis(),
    val confirmedAt: Long? = null,
    val cancelledAt: Long? = null
)

fun OrderModel.toRemote() = RemoteOrder(
    id = id,
    status = status,
    payStatus = payStatus,
    items = items,
    total = total,
    payed = payed,
    createdAt = createdAt,
    confirmedAt = confirmedAt,
    cancelledAt = cancelledAt,
)