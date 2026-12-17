package com.feliapp.domain.model.promotion

data class PromotionComboItem(
    val productId: String = "",
    val quantity: Double = 1.0
)

data class PromotionComboGroup(
    val id: String = "",
    val name: String = "",
    val productIds: List<String> = emptyList(),
    val quantity: Double = 1.0,
    val acceptAnyProduct: Boolean = false
)

data class Promotion(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val type: String = "ROTATION",
    val comboMode: String? = null,
    val comboGroups: List<PromotionComboGroup> = emptyList(),
    val productIds: List<String> = emptyList(),
    val comboItems: List<PromotionComboItem> = emptyList(),
    val discountType: String = "PERCENT",
    val discountValue: Double = 0.0,
    val minQuantity: Int = 1,
    val startAt: Long = 0L,
    val endAt: Long = 0L,
    val active: Boolean = true,
    val channels: List<String> = listOf("POS", "WHATSAPP"),
    val maxUses: Int? = null,
    val usedCount: Int = 0,
    val minMarginPercent: Double = 10.0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun isExpired(now: Long = System.currentTimeMillis()): Boolean =
        endAt > 0L && now > endAt
}
