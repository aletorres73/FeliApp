package com.feliapp.domain.model.order

import kotlin.math.round

data class CancellationBalanceImpact(
    val originalDebt: Double,
    val creditFromDeposit: Double,
    val totalBalanceReduction: Double
)

data class OrderDeliveryProgress(
    val totalOrdered: Double,
    val totalDelivered: Double,
    val isFullyDelivered: Boolean,
    val isPartiallyDelivered: Boolean,
    val nextDeliveryStatus: String
)

private fun round2(value: Double): Double = round(value * 100.0) / 100.0

private fun round3(value: Double): Double = round(value * 1000.0) / 1000.0

fun normalizeOrderDeliveryStatus(raw: String?): String =
    if (raw?.trim()?.uppercase() == "PENDING") "PENDING" else "DELIVERED"

fun calculateCancellationBalanceImpact(
    orderTotal: Double,
    orderPayed: Double,
    depositDisposition: String?
): CancellationBalanceImpact {
    val safeTotal = if (orderTotal.isFinite()) orderTotal.coerceAtLeast(0.0) else 0.0
    val safePayed = if (orderPayed.isFinite()) orderPayed.coerceIn(0.0, safeTotal) else 0.0
    val originalDebt = round2((safeTotal - safePayed).coerceAtLeast(0.0))

    return if (safePayed > 0.0 && depositDisposition?.uppercase() == "CREDIT") {
        CancellationBalanceImpact(
            originalDebt = originalDebt,
            creditFromDeposit = round2(safePayed),
            totalBalanceReduction = round2(safeTotal)
        )
    } else {
        CancellationBalanceImpact(
            originalDebt = originalDebt,
            creditFromDeposit = 0.0,
            totalBalanceReduction = originalDebt
        )
    }
}

fun calculateOrderDeliveryProgress(
    items: List<OrderItem>,
    deliveryStatus: String? = null
): OrderDeliveryProgress {
    val normalizedStatus = normalizeOrderDeliveryStatus(deliveryStatus)
    if (items.isEmpty()) {
        val fully = normalizedStatus == "DELIVERED"
        return OrderDeliveryProgress(
            totalOrdered = 0.0,
            totalDelivered = 0.0,
            isFullyDelivered = fully,
            isPartiallyDelivered = false,
            nextDeliveryStatus = normalizedStatus
        )
    }

    var totalOrdered = 0.0
    var totalDelivered = 0.0
    var allItemsDelivered = true
    var someItemDelivered = false

    for (item in items) {
        val rawQty = item.quantity.toDouble()
        val qty = if (rawQty.isFinite()) rawQty.coerceAtLeast(0.0) else 0.0
        val defaultDelivered = if (normalizedStatus == "PENDING") 0.0 else qty
        val rawDelivered = item.deliveredQuantity?.toDouble() ?: defaultDelivered
        val delivered = (if (rawDelivered.isFinite()) rawDelivered else defaultDelivered)
            .coerceIn(0.0, qty)

        totalOrdered += qty
        totalDelivered += delivered

        if (delivered + 0.0001 < qty) {
            allItemsDelivered = false
        }
        if (delivered > 0.0) {
            someItemDelivered = true
        }
    }

    val nextStatus = if (allItemsDelivered) "DELIVERED" else "PENDING"
    return OrderDeliveryProgress(
        totalOrdered = round3(totalOrdered),
        totalDelivered = round3(totalDelivered),
        isFullyDelivered = allItemsDelivered,
        isPartiallyDelivered = !allItemsDelivered && someItemDelivered,
        nextDeliveryStatus = nextStatus
    )
}
