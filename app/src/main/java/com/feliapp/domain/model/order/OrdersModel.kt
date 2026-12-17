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
    val pricingMode: String? = null,
    val internalSettlement: String? = null,
    val customerDiscount: Double? = null,
    val customerDiscountPercent: Double? = null,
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
    pricingMode = pricingMode,
    internalSettlement = internalSettlement,
    customerDiscount = customerDiscount,
    customerDiscountPercent = customerDiscountPercent,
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

fun OrderModel.isInternalConsumption(): Boolean =
    pricingMode == "INTERNAL_COST" || pricing?.pricingMode == "INTERNAL_COST"

fun OrderModel.resolveInternalSettlement(): String? {
    if (!isInternalConsumption()) return null
    val explicit = internalSettlement ?: pricing?.internalSettlement
    if (explicit == "PAID_AT_COST" || explicit == "ACCOUNT_CHARGE" || explicit == "ABSORBED") {
        return explicit
    }
    val hasClient = !client.isNullOrBlank() && client.trim() != "0"
    if (!hasClient) {
        return if (payed > 0.005) "PAID_AT_COST" else "ABSORBED"
    }
    return if (payed >= total - 0.005 && total > 0.0) "PAID_AT_COST" else "ACCOUNT_CHARGE"
}

fun OrderModel.isAbsorbedInternal(): Boolean = resolveInternalSettlement() == "ABSORBED"

fun Long.toFormattedDate(): String {
    val instant = Instant.ofEpochMilli(this)
    val zone = ZoneId.systemDefault()
    val dateTime = instant.atZone(zone)
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
    return dateTime.format(formatter)
}