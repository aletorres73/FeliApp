package com.feliapp.domain.model.order

data class OrderItemPricing(
    val baseUnitPrice: Double = 0.0,
    val volumeUnitPrice: Double = 0.0,
    val finalUnitPrice: Double = 0.0,
    val quantity: Double = 0.0,
    val baseSubtotal: Double = 0.0,
    val volumeDiscount: Double = 0.0,
    val promotionDiscount: Double = 0.0,
    val finalSubtotal: Double = 0.0
)

data class PromotionComponent(
    val productId: String = "",
    val quantity: Double = 0.0,
    val unitPrice: Double = 0.0
)

data class AppliedPromotion(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val discount: Double = 0.0,
    val comboUses: Int? = null,
    val components: List<PromotionComponent>? = null
)

data class PromotionSnapshot(
    val id: String = "",
    val name: String = "",
    val type: String = ""
)

data class OrderRounding(
    val mode: String = "NEAREST_10",
    val beforeRounding: Double = 0.0,
    val adjustment: Double = 0.0,
    val finalTotal: Double = 0.0
)

data class OrderPricingSummary(
    val grossSubtotal: Double = 0.0,
    val volumeDiscount: Double = 0.0,
    val promotionDiscount: Double = 0.0,
    val manualDiscount: Double = 0.0,
    val totalBeforeRounding: Double = 0.0,
    val rounding: OrderRounding = OrderRounding(),
    val total: Double = 0.0
)
