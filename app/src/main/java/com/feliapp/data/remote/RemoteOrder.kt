package com.feliapp.data.remote

import com.feliapp.domain.model.order.AppliedPromotion
import com.feliapp.domain.model.order.OrderCreditNote
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderPricingSummary
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PromotionSnapshot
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
    var total: Double = 0.0,
    @get:PropertyName("payed")
    @set:PropertyName("payed")
    var payed: Double = 0.0,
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
    var customerPayment: Double = 0.0,
    @get:PropertyName("paymentMethod")
    @set:PropertyName("paymentMethod")
    var paymentMethod: List<PaymentMethod>? = null,
    var discount: Double = 0.0,
    var promotionIds: List<String>? = null,
    var promotionDiscount: Double? = null,
    var promotionSnapshot: List<PromotionSnapshot>? = null,
    var appliedPromotions: List<AppliedPromotion>? = null,
    var pricingMode: String? = null,
    var internalSettlement: String? = null,
    var customerDiscount: Double? = null,
    var customerDiscountPercent: Double? = null,
    var pricing: OrderPricingSummary? = null,
    var initialPayed: Double? = null,
    var initialPaymentMethod: List<PaymentMethod>? = null,
    var deliveryStatus: String? = null,
    var deliveredAt: Long? = null,
    var cancelReason: String? = null,
    var stockReturned: Boolean? = null,
    var depositDisposition: String? = null,
    var creditNotes: List<OrderCreditNote>? = null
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