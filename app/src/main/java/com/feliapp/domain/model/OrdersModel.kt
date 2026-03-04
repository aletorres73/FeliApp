package com.feliapp.domain.model

import com.feliapp.data.remote.RemoteOrder
import com.feliapp.domain.entities.OrderPayStatus
import com.feliapp.domain.entities.OrderStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class OrderModel(
    val id: Int = 0,
    val status: OrderStatus = OrderStatus.DRAFT,
    val payStatus: OrderPayStatus = OrderPayStatus.PENDING,
    val items: List<OrderItem> = emptyList(),
    val total: Float = 0f,
    val payed: Float = 0f,
    val createdAt: Long = System.currentTimeMillis(),
    val confirmedAt: Long? = null,
    val cancelledAt: Long? = null,
    val client: String? = null,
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

fun Long.toFormattedDate(): String {
    val instant = Instant.ofEpochMilli(this)
    val zone = ZoneId.of("America/Argentina/Buenos_Aires")
    val dateTime = instant.atZone(zone)
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
    return dateTime.format(formatter)
}