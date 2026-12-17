package com.feliapp.domain.model.order

import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer

data class OrderDraft(
    val items: List<OrderItem> = emptyList(),
    val total: Double = 0.0,
    val subtotal: Double = 0.0,
    val comments: String? = null,
    val customer: Customer = AnonymousCustomer,
    val discount: Double = 0.0,
    val promotionIds: List<String> = emptyList(),
    val promotionDiscount: Double = 0.0,
    val promotionSnapshot: List<PromotionSnapshot> = emptyList(),
    val appliedPromotions: List<AppliedPromotion> = emptyList(),
    val pricingMode: String = "STANDARD",
    val pricingModeOverride: String? = null,
    val customerDiscount: Double = 0.0,
    val customerDiscountPercent: Double = 0.0,
    val stackWithPromotionsOverride: Boolean? = null,
    val stackWithVolumePricesOverride: Boolean? = null,
    val pricing: OrderPricingSummary? = null,
    val deliveryStatus: String = "DELIVERED"
)
