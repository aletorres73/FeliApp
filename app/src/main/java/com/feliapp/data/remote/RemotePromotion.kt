package com.feliapp.data.remote

import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.model.promotion.PromotionComboGroup
import com.feliapp.domain.model.promotion.PromotionComboItem
import com.google.firebase.firestore.PropertyName

data class RemotePromotion(
    @get:PropertyName("name") @set:PropertyName("name") var name: String = "",
    @get:PropertyName("description") @set:PropertyName("description") var description: String = "",
    @get:PropertyName("type") @set:PropertyName("type") var type: String = "ROTATION",
    @get:PropertyName("comboMode") @set:PropertyName("comboMode") var comboMode: String? = null,
    @get:PropertyName("comboGroups") @set:PropertyName("comboGroups") var comboGroups: List<PromotionComboGroup>? = null,
    @get:PropertyName("productIds") @set:PropertyName("productIds") var productIds: List<String>? = null,
    @get:PropertyName("comboItems") @set:PropertyName("comboItems") var comboItems: List<PromotionComboItem>? = null,
    @get:PropertyName("discountType") @set:PropertyName("discountType") var discountType: String = "PERCENT",
    @get:PropertyName("discountValue") @set:PropertyName("discountValue") var discountValue: Double = 0.0,
    @get:PropertyName("minQuantity") @set:PropertyName("minQuantity") var minQuantity: Int = 1,
    @get:PropertyName("startAt") @set:PropertyName("startAt") var startAt: Long = 0L,
    @get:PropertyName("endAt") @set:PropertyName("endAt") var endAt: Long = 0L,
    @get:PropertyName("active") @set:PropertyName("active") var active: Boolean = true,
    @get:PropertyName("channels") @set:PropertyName("channels") var channels: List<String>? = null,
    @get:PropertyName("maxUses") @set:PropertyName("maxUses") var maxUses: Int? = null,
    @get:PropertyName("usedCount") @set:PropertyName("usedCount") var usedCount: Int = 0,
    @get:PropertyName("minMarginPercent") @set:PropertyName("minMarginPercent") var minMarginPercent: Double = 10.0,
    @get:PropertyName("createdAt") @set:PropertyName("createdAt") var createdAt: Long = 0L,
    @get:PropertyName("updatedAt") @set:PropertyName("updatedAt") var updatedAt: Long = 0L
)

fun RemotePromotion.toDomain(id: String) = Promotion(
    id = id,
    name = name,
    description = description,
    type = type,
    comboMode = comboMode,
    comboGroups = comboGroups.orEmpty(),
    productIds = productIds.orEmpty(),
    comboItems = comboItems.orEmpty(),
    discountType = discountType,
    discountValue = discountValue,
    minQuantity = minQuantity,
    startAt = startAt,
    endAt = endAt,
    active = active,
    channels = channels ?: listOf("POS", "WHATSAPP"),
    maxUses = maxUses,
    usedCount = usedCount,
    minMarginPercent = minMarginPercent,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Promotion.toFirestoreData(updatedAt: Long = System.currentTimeMillis()): Map<String, Any?> =
    mapOf(
        "name" to name.trim(),
        "description" to description.trim(),
        "type" to type,
        "comboMode" to comboMode,
        "comboGroups" to comboGroups,
        "productIds" to productIds,
        "comboItems" to comboItems,
        "discountType" to discountType,
        "discountValue" to discountValue,
        "minQuantity" to minQuantity,
        "startAt" to startAt,
        "endAt" to endAt,
        "active" to active,
        "channels" to channels,
        "maxUses" to maxUses,
        "usedCount" to usedCount,
        "minMarginPercent" to minMarginPercent,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt
    )
