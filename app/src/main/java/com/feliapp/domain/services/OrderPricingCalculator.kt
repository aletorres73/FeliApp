package com.feliapp.domain.services

import com.feliapp.domain.entities.toDoubleSafe
import com.feliapp.domain.model.order.AppliedPromotion
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderItemPricing
import com.feliapp.domain.model.order.OrderPricingSummary
import com.feliapp.domain.model.order.OrderRounding
import com.feliapp.domain.model.order.PromotionComponent
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

class OrderPricingCalculator @Inject constructor() {
    data class Result(
        val items: List<OrderItem>,
        val summary: OrderPricingSummary,
        val appliedPromotions: List<AppliedPromotion>
    )

    private data class PromotionPrice(val promotion: Promotion, val unitPrice: Double)
    private data class Requirement(
        val productId: String,
        val quantity: Double,
        val groupId: String? = null
    )

    private data class ComboMatch(
        val requirement: Requirement,
        val item: OrderItem,
        val product: Product
    )

    fun calculate(
        sourceItems: List<OrderItem>,
        products: List<Product>,
        promotions: List<Promotion>,
        manualDiscount: Double,
        now: Long = System.currentTimeMillis()
    ): Result {
        val productMap = products.associateBy(Product::id)
        val normalizedItems =
            sourceItems.groupBy(OrderItem::productId).mapNotNull { (productId, lines) ->
                val template = lines.first()
                val quantity = lines.sumOf { it.quantity.toDouble() }.toFloat()
                if (quantity <= 0f) return@mapNotNull null
                val product = productMap[productId]
                val unitPrice =
                    product?.price?.toDouble() ?: template.originalPrice ?: template.unitPrice
                template.copy(
                    quantity = quantity,
                    unitPrice = unitPrice,
                    subtotal = roundMoney(quantity * unitPrice * (if (product?.saleWeight == true) 10 else 1)),
                    originalPrice = product?.price?.toDouble() ?: template.originalPrice
                    ?: template.unitPrice,
                    promotionId = null,
                    promotionName = null,
                    promotionDiscount = null,
                    pricing = null,
                    unitCost = template.unitCost ?: product?.cost?.toDouble(),
                    saleWeight = template.saleWeight ?: product?.saleWeight
                )
            }

        val volumePricedItems = normalizedItems.flatMap { item ->
            val product = productMap[item.productId] ?: return@flatMap listOf(item)
            val multiplier = if (product.saleWeight) 10 else 1
            val baseUnitPrice = product.price.toDouble()
            val volumeUnitPrice = getVolumeUnitPrice(product, item.quantity.toDouble())
            val volumeSubtotal = roundMoney(item.quantity * volumeUnitPrice * multiplier)
            val baseSubtotal = roundMoney(item.quantity * baseUnitPrice * multiplier)
            val promotionResult = getBestPromotionForProduct(
                product = product,
                basePrice = volumeUnitPrice,
                quantity = item.quantity.toDouble(),
                promotions = promotions,
                now = now
            )
            val promotionQuantity = promotionResult?.let {
                getPromotionApplicationQuantity(it.promotion, product.id, item.quantity.toDouble())
            } ?: 0.0
            val promotionUnitPrice = promotionResult?.unitPrice ?: volumeUnitPrice
            val promotionSubtotal = roundMoney(promotionQuantity * promotionUnitPrice * multiplier)
            val regularQuantity = item.quantity - promotionQuantity.toFloat()
            val regularSubtotal = roundMoney(regularQuantity * volumeUnitPrice * multiplier)
            val promotionDiscount = if (promotionResult != null) {
                roundMoney((volumeUnitPrice - promotionUnitPrice) * promotionQuantity * multiplier)
            } else 0.0

            fun createPricing(
                quantity: Float,
                finalUnitPrice: Double,
                finalSubtotal: Double,
                discount: Double
            ) = item.copy(
                originalPrice = baseUnitPrice,
                quantity = quantity,
                unitPrice = finalUnitPrice,
                subtotal = finalSubtotal,
                promotionId = promotionResult?.promotion?.id?.takeIf { discount > 0.0 },
                promotionName = promotionResult?.promotion?.name?.takeIf { discount > 0.0 },
                promotionDiscount = discount.takeIf { it > 0.0 },
                pricing = OrderItemPricing(
                    baseUnitPrice = baseUnitPrice,
                    volumeUnitPrice = volumeUnitPrice,
                    finalUnitPrice = finalUnitPrice,
                    quantity = quantity.toDouble(),
                    baseSubtotal = roundMoney(baseSubtotal * (quantity / item.quantity)),
                    volumeDiscount = roundMoney((baseSubtotal - volumeSubtotal) * (quantity / item.quantity)),
                    promotionDiscount = discount,
                    finalSubtotal = finalSubtotal
                )
            )

            buildList {
                if (promotionQuantity > 0.0) {
                    add(
                        createPricing(
                            promotionQuantity.toFloat(),
                            promotionUnitPrice,
                            promotionSubtotal,
                            promotionDiscount
                        )
                    )
                }
                if (regularQuantity > 0f) {
                    add(createPricing(regularQuantity, volumeUnitPrice, regularSubtotal, 0.0))
                }
            }
        }

        val comboPricedItems =
            applyBestComboPromotions(volumePricedItems, products, promotions, now)
        val items = comboPricedItems.map { item ->
            val product = productMap[item.productId]
            val multiplier = if (product?.saleWeight == true) 10 else 1
            val previousPricing = item.pricing
            val volumeSubtotal = previousPricing?.finalSubtotal ?: item.subtotal
            val finalSubtotal = roundMoney(item.subtotal)
            val additionalDiscount = roundMoney((volumeSubtotal - finalSubtotal).coerceAtLeast(0.0))
            item.copy(
                pricing = previousPricing?.copy(
                    finalUnitPrice = item.unitPrice,
                    promotionDiscount = roundMoney(previousPricing.promotionDiscount + additionalDiscount),
                    finalSubtotal = finalSubtotal
                ),
                promotionDiscount = roundMoney(
                    (item.promotionDiscount
                        ?: 0.0) + additionalDiscount / (item.quantity.toDouble() * multiplier).coerceAtLeast(
                        1.0
                    )
                )
            )
        }

        val grossSubtotal = roundMoney(items.sumOf { it.pricing?.baseSubtotal ?: it.subtotal })
        val volumeDiscount = roundMoney(items.sumOf { it.pricing?.volumeDiscount ?: 0.0 })
        val promotionDiscount = roundMoney(items.sumOf { it.pricing?.promotionDiscount ?: 0.0 })
        val safeManualDiscount = roundMoney(
            manualDiscount.coerceAtLeast(0.0)
                .coerceAtMost((grossSubtotal - volumeDiscount - promotionDiscount).coerceAtLeast(0.0))
        )
        val totalBeforeRounding = roundMoney(items.sumOf(OrderItem::subtotal) - safeManualDiscount)
        val total = kotlin.math.floor(totalBeforeRounding / 10.0 + 0.5) * 10.0
        val rounding = OrderRounding(
            mode = "NEAREST_10",
            beforeRounding = totalBeforeRounding,
            adjustment = roundMoney(total - totalBeforeRounding),
            finalTotal = total
        )
        val summary = OrderPricingSummary(
            grossSubtotal = grossSubtotal,
            volumeDiscount = volumeDiscount,
            promotionDiscount = promotionDiscount,
            manualDiscount = safeManualDiscount,
            totalBeforeRounding = totalBeforeRounding,
            rounding = rounding,
            total = total
        )

        return Result(items, summary, getAppliedPromotions(items, promotions))
    }

    private fun getVolumeUnitPrice(product: Product, quantity: Double): Double {
        val best = product.volumePrices
            .mapNotNull { rule ->
                val fromQuantity = rule.fromQuantity.toDoubleSafe() ?: return@mapNotNull null
                val specialPrice = rule.specialPrice.toDoubleSafe() ?: return@mapNotNull null
                if (quantity >= fromQuantity) fromQuantity to specialPrice else null
            }
            .maxByOrNull { it.first }
        return best?.second ?: product.price.toDouble()
    }

    private fun isPromotionValidNow(promotion: Promotion, now: Long): Boolean {
        if (!promotion.active || now < promotion.startAt || now > promotion.endAt) return false
        if (promotion.maxUses != null && promotion.usedCount >= promotion.maxUses) return false

        if (promotion.type == "TIME_LIMITED") {
            val zone = ZoneId.systemDefault()
            val start = Instant.ofEpochMilli(promotion.startAt).atZone(zone)
            val end = Instant.ofEpochMilli(promotion.endAt).atZone(zone)
            val current = Instant.ofEpochMilli(now).atZone(zone)
            if (start.toLocalDate() == end.toLocalDate()) {
                val currentMinutes = current.hour * 60 + current.minute
                val startMinutes = start.hour * 60 + start.minute
                val endMinutes = end.hour * 60 + end.minute
                return if (startMinutes <= endMinutes) {
                    currentMinutes in startMinutes..endMinutes
                } else {
                    currentMinutes >= startMinutes || currentMinutes <= endMinutes
                }
            }
        }
        return true
    }

    private fun minimumPromotionalPrice(cost: Double, minMarginPercent: Double): Double =
        roundMoney(cost.coerceAtLeast(0.0) * (1.0 + minMarginPercent.coerceAtLeast(0.0) / 100.0))

    private fun calculatePromotionalPrice(
        product: Product,
        promotion: Promotion,
        basePrice: Double
    ): Double {
        val proposedPrice = when (promotion.discountType) {
            "PERCENT" -> basePrice * (1.0 - promotion.discountValue.coerceIn(0.0, 100.0) / 100.0)
            "AMOUNT" -> basePrice - promotion.discountValue.coerceAtLeast(0.0)
            else -> promotion.discountValue
        }
        return roundMoney(
            maxOf(
                minimumPromotionalPrice(
                    product.cost.toDouble(),
                    promotion.minMarginPercent
                ), proposedPrice
            )
        )
    }

    companion object {
        private const val QTY_EPSILON = 1e-6
    }

    private fun promotionQuantity(promotion: Promotion, productId: String): Double {
        val itemQty = promotion.comboItems.firstOrNull { it.productId == productId }?.quantity
        if (itemQty != null && itemQty > 0.0) return itemQty
        return promotion.minQuantity.toDouble().takeIf { it > 0.0 } ?: 1.0
    }

    private fun getPromotionApplicationQuantity(
        promotion: Promotion,
        productId: String,
        quantity: Double
    ): Double {
        val required = promotionQuantity(promotion, productId)
        if (required <= 0.0 || quantity + QTY_EPSILON < required) return 0.0
        if (kotlin.math.abs(required - 1.0) < QTY_EPSILON) return quantity
        val scaled = kotlin.math.floor((quantity + QTY_EPSILON) / required) * required
        return BigDecimal(scaled).setScale(4, RoundingMode.HALF_UP).toDouble()
    }

    private fun getBestPromotionForProduct(
        product: Product,
        basePrice: Double,
        quantity: Double,
        promotions: List<Promotion>,
        now: Long
    ): PromotionPrice? = promotions.asSequence()
        .filter { it.type != "COMBO" && product.id in it.productIds }
        .filter {
            quantity + QTY_EPSILON >= promotionQuantity(it, product.id) && isPromotionValidNow(
                it,
                now
            )
        }
        .map { PromotionPrice(it, calculatePromotionalPrice(product, it, basePrice)) }
        .minByOrNull(PromotionPrice::unitPrice)

    private fun comboRequirements(promotion: Promotion): List<Requirement> {
        val raw = if (promotion.comboGroups.isNotEmpty()) {
            promotion.comboGroups.flatMap { group ->
                group.productIds.map { Requirement(it, group.quantity, group.id) }
            }
        } else if (promotion.comboItems.isNotEmpty()) {
            promotion.comboItems.map { Requirement(it.productId, it.quantity) }
        } else {
            promotion.productIds.map { Requirement(it, 1.0) }
        }
        return raw.filter { it.quantity > 0.0 && it.quantity.isFinite() }
    }

    private fun computeComboTotals(
        matched: List<ComboMatch>,
        promotion: Promotion
    ): Triple<Double, Double, Double> {
        val baseTotal =
            matched.sumOf { (it.item.subtotal / it.item.quantity) * it.requirement.quantity }
        val minimumTotal = matched.sumOf {
            val multiplier = if (it.product.saleWeight) 10 else 1
            minimumPromotionalPrice(
                it.product.cost.toDouble(),
                promotion.minMarginPercent
            ) * it.requirement.quantity * multiplier
        }
        val proposedTotal = when (promotion.discountType) {
            "PERCENT" -> baseTotal * (1.0 - promotion.discountValue.coerceIn(0.0, 100.0) / 100.0)
            "AMOUNT" -> baseTotal - promotion.discountValue.coerceAtLeast(0.0)
            else -> promotion.discountValue
        }
        val comboTotal = roundComboMoney(maxOf(minimumTotal, proposedTotal))
        val savings = (baseTotal - comboTotal).coerceAtLeast(0.0)
        return Triple(baseTotal, comboTotal, savings)
    }

    private fun isValidGroupCombo(promotion: Promotion): Boolean {
        val groups = promotion.comboGroups
        if (groups.size >= 2) {
            return groups.all { group ->
                group.quantity.isFinite() &&
                        group.quantity > 0.0 &&
                        (group.acceptAnyProduct || group.productIds.isNotEmpty())
            }
        }
        if (groups.size == 1) {
            val single = groups[0]
            return single.quantity.isFinite() &&
                    single.quantity >= 2.0 &&
                    (single.acceptAnyProduct || single.productIds.isNotEmpty())
        }
        return false
    }

    private fun findFirstComboUse(
        available: MutableMap<String, Double>,
        nextItems: List<OrderItem>,
        productMap: Map<String, Product>,
        promotion: Promotion,
        requirements: List<Requirement>,
        mode: String
    ): List<ComboMatch>? {
        if (mode == "ONE_PER_GROUP") {
            val workingAvailable = available.toMutableMap()
            val picked = mutableListOf<Requirement>()
            val itemByProduct = nextItems.filter { it.promotionId == null }
                .associateBy(OrderItem::productId)

            for (group in promotion.comboGroups) {
                if (!group.quantity.isFinite() || group.quantity <= 0.0) return null
                val configuredIds = group.productIds
                val candidatePool = if (group.acceptAnyProduct) {
                    (configuredIds + workingAvailable.keys).distinct()
                } else {
                    configuredIds
                }

                val eligibleIds = candidatePool.filter { pid ->
                    (workingAvailable[pid] ?: 0.0) > QTY_EPSILON &&
                            pid in itemByProduct &&
                            pid in productMap
                }.sortedWith(
                    compareByDescending<String> { pid ->
                        val item = itemByProduct[pid]!!
                        item.subtotal / item.quantity
                    }.thenBy { it }
                )

                var needed = group.quantity
                for (pid in eligibleIds) {
                    if (needed <= QTY_EPSILON) break
                    val avail = workingAvailable[pid] ?: 0.0
                    val product = productMap[pid]!!
                    val take = if (product.saleWeight) {
                        BigDecimal(minOf(avail, needed)).setScale(4, RoundingMode.HALF_UP)
                            .toDouble()
                    } else {
                        minOf(
                            kotlin.math.floor(avail + QTY_EPSILON),
                            kotlin.math.floor(needed + QTY_EPSILON)
                        )
                    }
                    if (take <= QTY_EPSILON) continue
                    workingAvailable[pid] = BigDecimal((avail - take).coerceAtLeast(0.0))
                        .setScale(4, RoundingMode.HALF_UP).toDouble()
                    needed = BigDecimal((needed - take).coerceAtLeast(0.0))
                        .setScale(4, RoundingMode.HALF_UP).toDouble()
                    picked += Requirement(pid, take, group.id)
                }

                if (needed > QTY_EPSILON) return null
            }

            if (picked.isEmpty()) return null
            return picked.map { req ->
                ComboMatch(req, itemByProduct[req.productId]!!, productMap[req.productId]!!)
            }
        }

        val matched = requirements.map { requirement ->
            val item =
                nextItems.firstOrNull { it.productId == requirement.productId && it.promotionId == null }
                    ?: return null
            val product = productMap[requirement.productId] ?: return null
            if ((available[requirement.productId] ?: 0.0) + QTY_EPSILON < requirement.quantity) {
                return null
            }
            ComboMatch(requirement, item, product)
        }
        return if (matched.size == requirements.size) matched else null
    }

    private fun applyBestComboPromotions(
        source: List<OrderItem>,
        products: List<Product>,
        promotions: List<Promotion>,
        now: Long
    ): List<OrderItem> {
        val productMap = products.associateBy(Product::id)
        val rawCandidates = promotions.asSequence()
            .filter { it.type == "COMBO" && isPromotionValidNow(it, now) }
            .mapNotNull { promotion ->
                val requirements = comboRequirements(promotion)
                val mode = promotion.comboMode
                    ?: if (promotion.comboGroups.isNotEmpty()) "ONE_PER_GROUP" else "ALL_PRODUCTS"
                val hasValidCombo =
                    if (mode == "ONE_PER_GROUP") isValidGroupCombo(promotion) else requirements.size >= 2
                if (hasValidCombo) Triple(promotion, requirements, mode) else null
            }
            .toList()

        val estimateFirstUseSavings: (Triple<Promotion, List<Requirement>, String>) -> Double =
            { (promotion, requirements, mode) ->
                val available = source.filter { it.promotionId == null }
                    .associate { it.productId to it.quantity.toDouble() }.toMutableMap()
                val firstUse =
                    findFirstComboUse(available, source, productMap, promotion, requirements, mode)
                if (firstUse == null) -1.0 else computeComboTotals(firstUse, promotion).third
            }

        val candidates = rawCandidates.sortedByDescending { estimateFirstUseSavings(it) }

        var nextItems = source.toList()
        candidates.forEach { (promotion, requirements, mode) ->
            val available = nextItems.filter { it.promotionId == null }
                .associate { it.productId to it.quantity.toDouble() }.toMutableMap()
            val uses = mutableListOf<List<ComboMatch>>()

            for (iteration in 0 until 500) {
                val matched = findFirstComboUse(
                    available,
                    nextItems,
                    productMap,
                    promotion,
                    requirements,
                    mode
                )
                    ?: break
                var deductedAny = false
                matched.forEach { match ->
                    if (match.requirement.quantity > 0.0) deductedAny = true
                    val nextAvail = ((available[match.requirement.productId]
                        ?: 0.0) - match.requirement.quantity)
                        .coerceAtLeast(0.0)
                    available[match.requirement.productId] =
                        BigDecimal(nextAvail).setScale(4, RoundingMode.HALF_UP).toDouble()
                }
                if (!deductedAny) break
                uses += matched
            }
            if (uses.isEmpty()) return@forEach

            val promotionalLinesByProduct = linkedMapOf<String, OrderItem>()
            val consumed = mutableMapOf<String, Double>()
            uses.forEach { use ->
                val (baseTotal, comboTotal) = computeComboTotals(use, promotion)
                if (comboTotal >= baseTotal || baseTotal <= 0.0) return@forEach
                val ratio = comboTotal / baseTotal
                use.forEach { match ->
                    val quantity = match.requirement.quantity
                    val multiplier = if (match.product.saleWeight) 10 else 1
                    val subtotal =
                        roundComboMoney((match.item.subtotal / match.item.quantity) * quantity * ratio)
                    val addedDiscount =
                        (match.item.subtotal / match.item.quantity) * quantity - subtotal
                    val finalUnitPrice = roundComboMoney(subtotal / (quantity * multiplier))
                    val scaledLine = scaleOrderItem(
                        match.item,
                        quantity.toFloat(),
                        subtotal,
                        finalUnitPrice,
                        addedDiscount
                    ).copy(promotionId = promotion.id, promotionName = promotion.name)

                    val existingLine = promotionalLinesByProduct[match.item.productId]
                    if (existingLine == null) {
                        promotionalLinesByProduct[match.item.productId] = scaledLine
                    } else {
                        val mergedQty =
                            BigDecimal(existingLine.quantity.toDouble() + scaledLine.quantity.toDouble())
                                .setScale(4, RoundingMode.HALF_UP).toFloat()
                        val mergedSubtotal =
                            roundComboMoney(existingLine.subtotal + scaledLine.subtotal)
                        val mergedUnitPrice =
                            roundComboMoney(mergedSubtotal / (mergedQty.toDouble() * multiplier))
                        val mergedPricing =
                            if (existingLine.pricing != null && scaledLine.pricing != null) {
                                existingLine.pricing.copy(
                                    quantity = mergedQty.toDouble(),
                                    baseSubtotal = roundComboMoney(existingLine.pricing.baseSubtotal + scaledLine.pricing.baseSubtotal),
                                    volumeDiscount = roundComboMoney(existingLine.pricing.volumeDiscount + scaledLine.pricing.volumeDiscount),
                                    promotionDiscount = roundComboMoney(existingLine.pricing.promotionDiscount + scaledLine.pricing.promotionDiscount),
                                    finalUnitPrice = mergedUnitPrice,
                                    finalSubtotal = mergedSubtotal
                                )
                            } else {
                                existingLine.pricing ?: scaledLine.pricing
                            }
                        val totalPromoDisc = mergedPricing?.promotionDiscount ?: roundComboMoney(
                            (existingLine.promotionDiscount ?: 0.0) * existingLine.quantity +
                                    (scaledLine.promotionDiscount ?: 0.0) * scaledLine.quantity
                        )
                        promotionalLinesByProduct[match.item.productId] = existingLine.copy(
                            quantity = mergedQty,
                            subtotal = mergedSubtotal,
                            unitPrice = mergedUnitPrice,
                            pricing = mergedPricing,
                            promotionDiscount = roundComboMoney(totalPromoDisc / mergedQty)
                        )
                    }

                    consumed[match.item.productId] = BigDecimal(
                        (consumed[match.item.productId] ?: 0.0) + quantity
                    ).setScale(4, RoundingMode.HALF_UP).toDouble()
                }
            }

            val promotionalLines = promotionalLinesByProduct.values.toList()
            if (promotionalLines.isEmpty()) return@forEach

            nextItems = nextItems.flatMap { item ->
                val usedQuantity = consumed[item.productId] ?: 0.0
                if (usedQuantity <= QTY_EPSILON) return@flatMap listOf(item)
                val remainingQuantity =
                    BigDecimal((item.quantity.toDouble() - usedQuantity).coerceAtLeast(0.0))
                        .setScale(4, RoundingMode.HALF_UP).toFloat()
                val product = productMap[item.productId]
                val multiplier = if (product?.saleWeight == true) 10 else 1
                val remaining = if (remainingQuantity > QTY_EPSILON) listOf(
                    scaleOrderItem(
                        item,
                        remainingQuantity,
                        roundComboMoney((item.subtotal / item.quantity) * remainingQuantity),
                        roundComboMoney((item.subtotal / item.quantity) / multiplier)
                    )
                ) else emptyList()
                promotionalLines.filter { it.productId == item.productId } + remaining
            }
        }
        return nextItems
    }

    private fun scaleOrderItem(
        item: OrderItem,
        quantity: Float,
        subtotal: Double,
        finalUnitPrice: Double,
        addedPromotionDiscount: Double = 0.0
    ): OrderItem {
        val ratio = quantity / item.quantity
        val pricing = item.pricing?.copy(
            quantity = quantity.toDouble(),
            baseSubtotal = roundComboMoney(item.pricing.baseSubtotal * ratio),
            volumeDiscount = roundComboMoney(item.pricing.volumeDiscount * ratio),
            promotionDiscount = roundComboMoney(item.pricing.promotionDiscount * ratio + addedPromotionDiscount),
            finalUnitPrice = finalUnitPrice,
            finalSubtotal = subtotal
        )
        return item.copy(
            quantity = quantity,
            unitPrice = finalUnitPrice,
            subtotal = subtotal,
            pricing = pricing,
            promotionDiscount = roundComboMoney(
                (item.promotionDiscount ?: 0.0) + addedPromotionDiscount / quantity
            )
        )
    }

    private fun getAppliedPromotions(
        items: List<OrderItem>,
        promotions: List<Promotion>
    ): List<AppliedPromotion> {
        val appliedIds = items.mapNotNull(OrderItem::promotionId).distinct()
        return appliedIds.mapNotNull { id ->
            val promotion = promotions.firstOrNull { it.id == id } ?: return@mapNotNull null
            val promotionItems = items.filter { it.promotionId == id }
            val discount = roundMoney(promotionItems.sumOf { item ->
                item.pricing?.promotionDiscount ?: item.promotionDiscount ?: 0.0
            })
            AppliedPromotion(
                id = promotion.id,
                name = promotion.name,
                type = promotion.type,
                discount = discount,
                components = if (promotion.type == "COMBO") promotionItems.map {
                    PromotionComponent(it.productId, it.quantity.toDouble(), it.unitPrice)
                } else null
            )
        }
    }

    private fun roundMoney(value: Double): Double =
        BigDecimal(value.coerceAtLeast(0.0)).setScale(2, RoundingMode.HALF_UP).toDouble()

    private fun roundComboMoney(value: Double): Double =
        BigDecimal(value).setScale(2, RoundingMode.HALF_UP).toDouble()
}
