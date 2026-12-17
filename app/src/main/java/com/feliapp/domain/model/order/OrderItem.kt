package com.feliapp.domain.model.order

data class OrderItem(
    val productId: String = "",
    val barcode: String = "",
    val branch: String = "",
    val article: String = "",
    val unitPrice: Double = 0.0,
    val quantity: Float = 1f,
    val subtotal: Double = 0.0,
    val originalPrice: Double? = null,
    val promotionId: String? = null,
    val promotionName: String? = null,
    val promotionDiscount: Double? = null,
    val customerDiscount: Double? = null,
    val pricing: OrderItemPricing? = null,
    val unitCost: Double? = null,
    val saleWeight: Boolean? = null,
    val deliveredQuantity: Float? = null
)
