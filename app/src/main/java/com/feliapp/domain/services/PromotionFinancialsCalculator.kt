package com.feliapp.domain.services

import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.floor
import kotlin.math.roundToInt

data class PromotionFinancials(
    val regularTotal: Double,
    val costTotal: Double,
    val proposedTotal: Double,
    val minAllowedTotal: Double,
    val effectiveTotal: Double,
    val savingsAmount: Double,
    val savingsPercent: Int,
    val resultingMarginPercent: Double?,
    val suggestedMinMarginPercent: Double,
    val isBelowMinMargin: Boolean,
    val isBelowCost: Boolean,
    val missingCostCount: Int,
    val isEstimate: Boolean
)

object PromotionFinancialsCalculator {
    private fun roundMoney(value: Double): Double =
        BigDecimal(value.coerceAtLeast(0.0)).setScale(2, RoundingMode.HALF_UP).toDouble()

    fun getPromotionQuantity(promotion: Promotion, productId: String): Double {
        val itemQty = promotion.comboItems.firstOrNull { it.productId == productId }?.quantity
        if (itemQty != null && itemQty > 0.0) return itemQty
        return promotion.minQuantity.toDouble().takeIf { it > 0.0 } ?: 1.0
    }

    fun formatPromotionQuantity(quantity: Double, saleWeight: Boolean): String {
        val safeQty = if (quantity.isFinite() && quantity > 0.0) quantity else 1.0
        return if (saleWeight) {
            if (safeQty < 1.0) {
                "${(safeQty * 1000.0).roundToInt()} g"
            } else {
                val formatted =
                    BigDecimal(safeQty).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros()
                        .toPlainString()
                "$formatted kg"
            }
        } else {
            val formatted =
                BigDecimal(safeQty).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
                    .toPlainString()
            "$formatted u."
        }
    }

    fun calculate(promotion: Promotion, products: List<Product>): PromotionFinancials {
        val productMap = products.associateBy(Product::id)
        val minMarginPercent = promotion.minMarginPercent.coerceAtLeast(0.0)
        val discountValue = promotion.discountValue.coerceAtLeast(0.0)
        val comboMode = promotion.comboMode
            ?: if (promotion.comboGroups.isNotEmpty()) "ONE_PER_GROUP" else "ALL_PRODUCTS"

        var regularTotal = 0.0
        var costTotal = 0.0
        var proposedTotal = 0.0
        var missingCostCount = 0
        var isEstimate = false

        when {
            promotion.type == "COMBO" && comboMode == "ONE_PER_GROUP" -> {
                for (group in promotion.comboGroups) {
                    val qty =
                        if (group.quantity.isFinite() && group.quantity > 0.0) group.quantity else 1.0
                    val candidates = group.productIds.mapNotNull { productMap[it] }
                    if (candidates.isEmpty()) {
                        if (group.acceptAnyProduct) isEstimate = true
                        continue
                    }
                    if (candidates.size > 1 || group.acceptAnyProduct) isEstimate = true

                    val avgPrice = candidates.sumOf { p ->
                        p.price.toDouble() * qty * (if (p.saleWeight) 10 else 1)
                    } / candidates.size
                    val avgCost = candidates.sumOf { p ->
                        p.cost.toDouble() * qty * (if (p.saleWeight) 10 else 1)
                    } / candidates.size
                    if (candidates.any { it.cost <= 0f }) missingCostCount += 1

                    regularTotal += avgPrice
                    costTotal += avgCost
                }
                proposedTotal = when (promotion.discountType) {
                    "PERCENT" -> regularTotal * (1.0 - discountValue.coerceIn(0.0, 100.0) / 100.0)
                    "AMOUNT" -> (regularTotal - discountValue).coerceAtLeast(0.0)
                    else -> discountValue
                }
            }

            promotion.type == "COMBO" -> {
                for (pid in promotion.productIds) {
                    val product = productMap[pid] ?: continue
                    val qty = getPromotionQuantity(promotion, pid)
                    val multiplier = if (product.saleWeight) 10 else 1
                    regularTotal += product.price.toDouble() * qty * multiplier
                    costTotal += product.cost.toDouble() * qty * multiplier
                    if (product.cost <= 0f) missingCostCount += 1
                }
                proposedTotal = when (promotion.discountType) {
                    "PERCENT" -> regularTotal * (1.0 - discountValue.coerceIn(0.0, 100.0) / 100.0)
                    "AMOUNT" -> (regularTotal - discountValue).coerceAtLeast(0.0)
                    else -> discountValue
                }
            }

            else -> {
                if (promotion.productIds.size > 1) isEstimate = true
                for (pid in promotion.productIds) {
                    val product = productMap[pid] ?: continue
                    val qty = getPromotionQuantity(promotion, pid)
                    val multiplier = if (product.saleWeight) 10 else 1
                    val itemRegular = product.price.toDouble() * qty * multiplier
                    val itemCost = product.cost.toDouble() * qty * multiplier
                    val proposedUnit = when (promotion.discountType) {
                        "PERCENT" -> product.price.toDouble() * (1.0 - discountValue.coerceIn(
                            0.0,
                            100.0
                        ) / 100.0)

                        "AMOUNT" -> (product.price.toDouble() - discountValue).coerceAtLeast(0.0)
                        else -> discountValue
                    }
                    regularTotal += itemRegular
                    costTotal += itemCost
                    proposedTotal += proposedUnit * qty * multiplier
                    if (product.cost <= 0f) missingCostCount += 1
                }
            }
        }

        val roundedRegular = roundMoney(regularTotal)
        val roundedCost = roundMoney(costTotal)
        val roundedProposed = roundMoney(proposedTotal)
        val minAllowedTotal = roundMoney(roundedCost * (1.0 + minMarginPercent / 100.0))
        val effectiveTotal = roundMoney(maxOf(minAllowedTotal, roundedProposed))
        val savingsAmount = roundMoney((roundedRegular - effectiveTotal).coerceAtLeast(0.0))
        val savingsPercent =
            if (roundedRegular > 0.0) ((savingsAmount / roundedRegular) * 100.0).roundToInt() else 0
        val resultingMarginPercent = if (roundedCost > 0.0) {
            BigDecimal(((roundedProposed - roundedCost) / roundedCost) * 100.0)
                .setScale(1, RoundingMode.HALF_UP)
                .toDouble()
        } else null
        val suggestedMinMarginPercent = resultingMarginPercent?.let {
            (floor(it * 10.0) / 10.0).coerceAtLeast(0.0)
        } ?: 0.0
        val isBelowMinMargin = roundedCost > 0.0 && roundedProposed + 0.01 < minAllowedTotal
        val isBelowCost = roundedCost > 0.0 && roundedProposed + 0.01 < roundedCost

        return PromotionFinancials(
            regularTotal = roundedRegular,
            costTotal = roundedCost,
            proposedTotal = roundedProposed,
            minAllowedTotal = minAllowedTotal,
            effectiveTotal = effectiveTotal,
            savingsAmount = savingsAmount,
            savingsPercent = savingsPercent,
            resultingMarginPercent = resultingMarginPercent,
            suggestedMinMarginPercent = suggestedMinMarginPercent,
            isBelowMinMargin = isBelowMinMargin,
            isBelowCost = isBelowCost,
            missingCostCount = missingCostCount,
            isEstimate = isEstimate
        )
    }
}
