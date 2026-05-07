package com.feliapp.data.remote

import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.google.firebase.firestore.PropertyName

data class RemoteOrder(
    @get:PropertyName("docId")
    @set:PropertyName("docId")
    var docId: String = "",
    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: Int = 0,
    @get:PropertyName("status")
    @set:PropertyName("status")
    var status: OrderStatus = OrderStatus.DRAFT,
    @get:PropertyName("payStatus")
    @set:PropertyName("payStatus")
    var payStatus: OrderPayStatus = OrderPayStatus.PENDING,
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
    var cancelledAt: Long? = null,
    @get:PropertyName("client")
    @set:PropertyName("client")
    var client: String? = null,
    @get:PropertyName("comments")
    @set:PropertyName("comments")
    var comments: String? = null,
    @get:PropertyName("customerPayment")
    @set:PropertyName("customerPayment")
    var customerPayment: Float = 0f,
    @get:PropertyName("paymentMethod")
    @set:PropertyName("paymentMethod")
    var paymentMethod: List<PaymentMethod>? = null
)

fun RemoteOrder.toDomain() = OrderModel(
    docId = docId,
    id = id,
    status = status,
    payStatus = payStatus,
    items = items,
    total = total,
    payed = payed,
    createdAt = createdAt,
    confirmedAt = confirmedAt,
    cancelledAt = cancelledAt,
    client = client,
    comments = comments,
    customerPayment = customerPayment,
    paymentMethod = paymentMethod
)