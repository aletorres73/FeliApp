package com.feliapp.domain.model.order

import com.feliapp.data.remote.RemoteOrder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class OrderModel(
    val docId: String = "",
    val id: Int = 0,
    val status: OrderStatus = OrderStatus.DRAFT,
    val payStatus: OrderPayStatus = OrderPayStatus.PENDING,
    val items: List<OrderItem> = emptyList(),
    val total: Double = 0.0,
    val payed: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val confirmedAt: Long? = null,
    val cancelledAt: Long? = null,
    val client: String? = null,
    val comments: String? = null,
    val customerPayment: Double = 0.0,
    val paymentMethod: List<PaymentMethod>? = null,
    val discount: Double = 0.0,
    val promotionIds: List<String>? = null,
    val promotionDiscount: Double? = null,
    val promotionSnapshot: List<PromotionSnapshot>? = null,
    val appliedPromotions: List<AppliedPromotion>? = null,
    val pricing: OrderPricingSummary? = null,
    val initialPayed: Double? = null,
    val initialPaymentMethod: List<PaymentMethod>? = null,
    val deliveryStatus: String? = null,
    val deliveredAt: Long? = null,
    val cancelReason: String? = null,
    val stockReturned: Boolean? = null,
    val depositDisposition: String? = null,
    val creditNotes: List<OrderCreditNote>? = null
)

fun OrderModel.toRemote() = RemoteOrder(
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
    paymentMethod = paymentMethod,
    discount = discount,
    promotionIds = promotionIds,
    promotionDiscount = promotionDiscount,
    promotionSnapshot = promotionSnapshot,
    appliedPromotions = appliedPromotions,
    pricing = pricing,
    initialPayed = initialPayed,
    initialPaymentMethod = initialPaymentMethod,
    deliveryStatus = deliveryStatus,
    deliveredAt = deliveredAt,
    cancelReason = cancelReason,
    stockReturned = stockReturned,
    depositDisposition = depositDisposition,
    creditNotes = creditNotes
)

fun Long.toFormattedDate(): String {
    val instant = Instant.ofEpochMilli(this)
    val zone = ZoneId.systemDefault()
    val dateTime = instant.atZone(zone)
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
    return dateTime.format(formatter)
}