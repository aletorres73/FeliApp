package com.feliapp.data.remote

import com.feliapp.domain.entities.OrderStatus
import com.feliapp.domain.model.OrderItem
import com.google.firebase.firestore.PropertyName

data class RemoteOrder(
    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",
    @get:PropertyName("status")
    @set:PropertyName("status")
    var status: OrderStatus = OrderStatus.DRAFT,
    @get:PropertyName("items")
    @set:PropertyName("items")
    var items: List<OrderItem> = emptyList(),
    @get:PropertyName("total")
    @set:PropertyName("total")
    var total: Float = 0f,
    @get:PropertyName("payed")
    @set:PropertyName("payed")
    var payed: Float = 0f,
    @get:PropertyName("createdAt")
    @set:PropertyName("createdAt")
    var createdAt: Long = System.currentTimeMillis(),
    @get:PropertyName("confirmedAt")
    @set:PropertyName("confirmedAt")
    var confirmedAt: Long? = null,
    @get:PropertyName("cancelledAt")
    @set:PropertyName("cancelledAt")
    var cancelledAt: Long? = null
)