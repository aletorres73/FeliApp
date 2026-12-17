package com.feliapp.domain.services

import com.feliapp.domain.entities.toDoubleSafe
import com.feliapp.domain.model.customers.CustomerPricingMode
import com.feliapp.domain.model.customers.CustomerPricingPolicy
import com.feliapp.domain.model.customers.normalizeDiscountPercent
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
        now: Long = System.currentTimeMillis(),
        customerPolicy: CustomerPricingPolicy = CustomerPricingPolicy()
    ): Result {
        val pricingMode = CustomerPricingMode.normalize(customerPolicy.pricingMode)
        val policy = if (pricingMode == CustomerPricingMode.INTERNAL_COST) {
            CustomerPricingPolicy(
                pricingMode = CustomerPricingMode.INTERNAL_COST,
                discountPercent = 0.0,
                stackWithPromotions = false,
                stackWithVolumePrices = false
            )
        } else {
            CustomerPricingPolicy(
                pricingMode = CustomerPricingMode.STANDARD,
                discountPercent = normalizeDiscountPercent(customerPolicy.discountPercent),
                stackWithPromotions = customerPolicy.stackWithPromotions,
                stackWithVolumePrices = customerPolicy.stackWithVolumePrices
            )
        }

        val productMap = products.associateBy(Product::id)
        val promotionMap = promotions.associateBy(Promotion::id)
        val normalizedItems =
            sourceItems.groupBy { it.productId.ifBlank { "${it.barcode}-${it.article}" } }
                .mapNotNull { (_, lines) ->
                    val template = lines.first()
                    val quantity = lines.sumOf { it.quantity.toDouble() }.toFloat()
                    if (quantity <= 0f) return@mapNotNull null
                    val product = productMap[template.productId]
                    val unitPrice =
                        product?.price?.toDouble() ?: template.originalPrice ?: template.unitPrice
                    val unitCost = resolveUnitCost(product, template, productMap)
                    val isSaleWeight = product?.saleWeight ?: template.saleWeight
                    val multiplier = if (isSaleWeight == true) 10 else 1
                    template.copy(
                        quantity = quantity,
                        unitPrice = unitPrice,
                        subtotal = roundMoney(quantity * unitPrice * multiplier),
                        originalPrice = unitPrice,
                        promotionId = null,
                        promotionName = null,
                        promotionDiscount = null,
                        customerDiscount = null,
                        pricing = null,
                        unitCost = unitCost,
                        saleWeight = isSaleWeight
                    )
                }

        // --- MODO CONSUMO INTERNO (PRECIO AL COSTO EXACTO, SIN REDONDEO) ---
        if (policy.pricingMode == CustomerPricingMode.INTERNAL_COST) {
            val internalItems = normalizedItems.map { item ->
                val product = productMap[item.productId]
                val multiplier = if ((product?.saleWeight ?: item.saleWeight) == true) 10 else 1
                val baseUnitPrice = item.originalPrice ?: item.unitPrice
                val unitCost = roundMoney(resolveUnitCost(product, item, productMap))
                val finalSubtotal = roundMoney(item.quantity.toDouble() * unitCost * multiplier)
                item.copy(
                    originalPrice = baseUnitPrice,
                    unitPrice = unitCost,
                    unitCost = unitCost,
                    subtotal = finalSubtotal,
                    promotionId = null,
                    promotionName = null,
                    promotionDiscount = null,
                    customerDiscount = null,
                    pricing = OrderItemPricing(
                        baseUnitPrice = baseUnitPrice,
                        volumeUnitPrice = unitCost,
                        finalUnitPrice = unitCost,
                        quantity = item.quantity.toDouble(),
                        baseSubtotal = finalSubtotal,
                        volumeDiscount = 0.0,
                        promotionDiscount = 0.0,
                        customerDiscount = 0.0,
                        finalSubtotal = finalSubtotal
                    )
                )
            }

            val grossSubtotal = roundMoney(internalItems.sumOf(OrderItem::subtotal))
            val safeManualDiscount = roundMoney(manualDiscount.coerceIn(0.0, grossSubtotal))
            val totalBeforeRounding = roundMoney(grossSubtotal - safeManualDiscount)
            val rounding = OrderRounding(
                mode = "NONE",
                beforeRounding = totalBeforeRounding,
                adjustment = 0.0,
                finalTotal = totalBeforeRounding
            )
            val summary = OrderPricingSummary(
                pricingMode = CustomerPricingMode.INTERNAL_COST,
                grossSubtotal = grossSubtotal,
                volumeDiscount = 0.0,
                promotionDiscount = 0.0,
                customerDiscount = 0.0,
                customerDiscountPercent = 0.0,
                stackWithPromotions = false,
                stackWithVolumePrices = false,
                manualDiscount = safeManualDiscount,
                totalBeforeRounding = totalBeforeRounding,
                rounding = rounding,
                total = totalBeforeRounding
            )
            return Result(internalItems, summary, emptyList())
        }

        val volumePricedItems = normalizedItems.flatMap { item ->
            val product = productMap[item.productId]
            if (product == null) {
                val multiplier = if (item.saleWeight == true) 10 else 1
                val baseUnitPrice = item.originalPrice ?: item.unitPrice
                val baseSubtotal = roundMoney(item.quantity.toDouble() * baseUnitPrice * multiplier)
                return@flatMap listOf(
                    item.copy(
                        pricing = OrderItemPricing(
                            baseUnitPrice = baseUnitPrice,
                            volumeUnitPrice = baseUnitPrice,
                            finalUnitPrice = baseUnitPrice,
                            quantity = item.quantity.toDouble(),
                            baseSubtotal = baseSubtotal,
                            volumeDiscount = 0.0,
                            promotionDiscount = 0.0,
                            customerDiscount = 0.0,
                            finalSubtotal = baseSubtotal
                        )
                    )
                )
            }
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
                customerDiscount = null,
                pricing = OrderItemPricing(
                    baseUnitPrice = baseUnitPrice,
                    volumeUnitPrice = volumeUnitPrice,
                    finalUnitPrice = finalUnitPrice,
                    quantity = quantity.toDouble(),
                    baseSubtotal = roundMoney(baseSubtotal * (quantity / item.quantity)),
                    volumeDiscount = roundMoney((baseSubtotal - volumeSubtotal) * (quantity / item.quantity)),
                    promotionDiscount = discount,
                    customerDiscount = 0.0,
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
        val standardItems = comboPricedItems.map { item ->
            val product = productMap[item.productId]
            val multiplier = if ((product?.saleWeight ?: item.saleWeight) == true) 10 else 1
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

        val items = if (policy.discountPercent > 0.0) {
            applyCustomerDiscountPolicy(
                standardItems = standardItems,
                productMap = productMap,
                promotionMap = promotionMap,
                promotions = promotions,
                now = now,
                policy = policy
            )
        } else {
            standardItems
        }

        val grossSubtotal = roundMoney(items.sumOf { it.pricing?.baseSubtotal ?: it.subtotal })
        val volumeDiscount = roundMoney(items.sumOf { it.pricing?.volumeDiscount ?: 0.0 })
        val promotionDiscount = roundMoney(items.sumOf { it.pricing?.promotionDiscount ?: 0.0 })
        val customerDiscount =
            roundMoney(items.sumOf { it.pricing?.customerDiscount ?: it.customerDiscount ?: 0.0 })
        val itemsSubtotal = roundMoney(items.sumOf(OrderItem::subtotal))
        val safeManualDiscount = roundMoney(manualDiscount.coerceIn(0.0, itemsSubtotal))
        val totalBeforeRounding = roundMoney(itemsSubtotal - safeManualDiscount)
        val total = kotlin.math.floor(totalBeforeRounding / 10.0 + 0.5) * 10.0
        val rounding = OrderRounding(
            mode = "NEAREST_10",
            beforeRounding = totalBeforeRounding,
            adjustment = roundMoney(total - totalBeforeRounding),
            finalTotal = total
        )
        val summary = OrderPricingSummary(
            pricingMode = CustomerPricingMode.STANDARD,
            grossSubtotal = grossSubtotal,
            volumeDiscount = volumeDiscount,
            promotionDiscount = promotionDiscount,
            customerDiscount = customerDiscount,
            customerDiscountPercent = policy.discountPercent,
            stackWithPromotions = policy.stackWithPromotions,
            stackWithVolumePrices = policy.stackWithVolumePrices,
            manualDiscount = safeManualDiscount,
            totalBeforeRounding = totalBeforeRounding,
            rounding = rounding,
            total = total
        )

        return Result(items, summary, getAppliedPromotions(items, promotions))
    }

    private fun resolveUnitCost(
        product: Product?,
        item: OrderItem,
        productMap: Map<String, Product>
    ): Double {
        if (product != null) {
            val directCost = product.cost.toDouble()
            if (directCost > 0.0) return directCost
            if (!product.parentId.isNullOrBlank()) {
                val parentCost = productMap[product.parentId]?.cost?.toDouble() ?: 0.0
                if (parentCost > 0.0) {
                    return roundMoney(parentCost * (product.conversionFactor ?: 1.0))
                }
            }
            if (product.isCombo && product.comboComponents.isNotEmpty()) {
                val comboCost = product.comboComponents.sumOf { comp ->
                    val compCost = productMap[comp.productId]?.cost?.toDouble() ?: 0.0
                    compCost * comp.quantity
                }
                if (comboCost > 0.0) return roundMoney(comboCost)
            }
        }
        return (item.unitCost ?: 0.0).coerceAtLeast(0.0)
    }

    private fun applyCustomerDiscountUnitPrice(
        referenceUnitPrice: Double,
        discountPercent: Double,
        unitCost: Double
    ): Double {
        if (discountPercent <= 0.0 || referenceUnitPrice <= 0.0) return roundMoney(
            referenceUnitPrice
        )
        if (unitCost > 0.0 && referenceUnitPrice <= unitCost) return roundMoney(referenceUnitPrice)
        val proposed = roundMoney(referenceUnitPrice * (1.0 - discountPercent / 100.0))
        return if (unitCost > 0.0) roundMoney(maxOf(unitCost, proposed)) else proposed
    }

    private fun buildNonPromoCustomerItem(
        item: OrderItem,
        baseUnitPrice: Double,
        volumeUnitPrice: Double,
        unitCost: Double,
        multiplier: Int,
        discountPercent: Double,
        stackWithVolumePrices: Boolean
    ): OrderItem {
        val qty = item.quantity.toDouble()
        val baseSubtotal = roundMoney(qty * baseUnitPrice * multiplier)
        val volumeApplies = volumeUnitPrice < baseUnitPrice

        if (stackWithVolumePrices) {
            val finalUnitPrice =
                applyCustomerDiscountUnitPrice(volumeUnitPrice, discountPercent, unitCost)
            val volumeSubtotal = roundMoney(qty * volumeUnitPrice * multiplier)
            val finalSubtotal = roundMoney(qty * finalUnitPrice * multiplier)
            val volumeDiscount = roundMoney((baseSubtotal - volumeSubtotal).coerceAtLeast(0.0))
            val customerDiscount = roundMoney((volumeSubtotal - finalSubtotal).coerceAtLeast(0.0))
            return item.copy(
                originalPrice = baseUnitPrice,
                unitPrice = finalUnitPrice,
                unitCost = unitCost,
                subtotal = finalSubtotal,
                promotionId = null,
                promotionName = null,
                promotionDiscount = null,
                customerDiscount = customerDiscount.takeIf { it > 0.0 },
                pricing = OrderItemPricing(
                    baseUnitPrice = baseUnitPrice,
                    volumeUnitPrice = volumeUnitPrice,
                    finalUnitPrice = finalUnitPrice,
                    quantity = qty,
                    baseSubtotal = baseSubtotal,
                    volumeDiscount = volumeDiscount,
                    promotionDiscount = 0.0,
                    customerDiscount = customerDiscount,
                    finalSubtotal = finalSubtotal
                )
            )
        }

        val customerOnBaseUnitPrice =
            applyCustomerDiscountUnitPrice(baseUnitPrice, discountPercent, unitCost)
        val useCustomerOverVolume = !volumeApplies || customerOnBaseUnitPrice < volumeUnitPrice

        if (useCustomerOverVolume) {
            val finalSubtotal = roundMoney(qty * customerOnBaseUnitPrice * multiplier)
            val customerDiscount = roundMoney((baseSubtotal - finalSubtotal).coerceAtLeast(0.0))
            return item.copy(
                originalPrice = baseUnitPrice,
                unitPrice = customerOnBaseUnitPrice,
                unitCost = unitCost,
                subtotal = finalSubtotal,
                promotionId = null,
                promotionName = null,
                promotionDiscount = null,
                customerDiscount = customerDiscount.takeIf { it > 0.0 },
                pricing = OrderItemPricing(
                    baseUnitPrice = baseUnitPrice,
                    volumeUnitPrice = baseUnitPrice,
                    finalUnitPrice = customerOnBaseUnitPrice,
                    quantity = qty,
                    baseSubtotal = baseSubtotal,
                    volumeDiscount = 0.0,
                    promotionDiscount = 0.0,
                    customerDiscount = customerDiscount,
                    finalSubtotal = finalSubtotal
                )
            )
        }

        val finalSubtotal = roundMoney(qty * volumeUnitPrice * multiplier)
        val volumeDiscount = roundMoney((baseSubtotal - finalSubtotal).coerceAtLeast(0.0))
        return item.copy(
            originalPrice = baseUnitPrice,
            unitPrice = volumeUnitPrice,
            unitCost = unitCost,
            subtotal = finalSubtotal,
            promotionId = null,
            promotionName = null,
            promotionDiscount = null,
            customerDiscount = null,
            pricing = OrderItemPricing(
                baseUnitPrice = baseUnitPrice,
                volumeUnitPrice = volumeUnitPrice,
                finalUnitPrice = volumeUnitPrice,
                quantity = qty,
                baseSubtotal = baseSubtotal,
                volumeDiscount = volumeDiscount,
                promotionDiscount = 0.0,
                customerDiscount = 0.0,
                finalSubtotal = finalSubtotal
            )
        )
    }

    private fun applyCustomerDiscountPolicy(
        standardItems: List<OrderItem>,
        productMap: Map<String, Product>,
        promotionMap: Map<String, Promotion>,
        promotions: List<Promotion>,
        now: Long,
        policy: CustomerPricingPolicy
    ): List<OrderItem> {
        val comboIdsToDrop = mutableSetOf<String>()
        if (!policy.stackWithPromotions) {
            val comboLinesById = standardItems
                .filter { !it.promotionId.isNullOrBlank() && promotionMap[it.promotionId]?.type == "COMBO" }
                .groupBy { it.promotionId!! }

            comboLinesById.forEach { (promoId, comboLines) ->
                val comboSubtotal = roundMoney(comboLines.sumOf(OrderItem::subtotal))
                val customerAltSubtotal = roundMoney(comboLines.sumOf { line ->
                    val product = productMap[line.productId]
                    val multiplier = if ((product?.saleWeight ?: line.saleWeight) == true) 10 else 1
                    val baseUnitPrice =
                        line.pricing?.baseUnitPrice ?: line.originalPrice ?: line.unitPrice
                    val volumeUnitPrice = line.pricing?.volumeUnitPrice ?: baseUnitPrice
                    val unitCost = resolveUnitCost(product, line, productMap)
                    buildNonPromoCustomerItem(
                        item = line,
                        baseUnitPrice = baseUnitPrice,
                        volumeUnitPrice = volumeUnitPrice,
                        unitCost = unitCost,
                        multiplier = multiplier,
                        discountPercent = policy.discountPercent,
                        stackWithVolumePrices = policy.stackWithVolumePrices
                    ).subtotal
                })
                if (customerAltSubtotal < comboSubtotal) {
                    comboIdsToDrop.add(promoId)
                }
            }
        }

        val adjusted = standardItems.map { item ->
            val product = productMap[item.productId]
            val multiplier = if ((product?.saleWeight ?: item.saleWeight) == true) 10 else 1
            val baseUnitPrice = item.pricing?.baseUnitPrice ?: item.originalPrice ?: item.unitPrice
            val volumeUnitPrice = item.pricing?.volumeUnitPrice ?: baseUnitPrice
            val unitCost = resolveUnitCost(product, item, productMap)
            val nonPromoAlt = buildNonPromoCustomerItem(
                item = item,
                baseUnitPrice = baseUnitPrice,
                volumeUnitPrice = volumeUnitPrice,
                unitCost = unitCost,
                multiplier = multiplier,
                discountPercent = policy.discountPercent,
                stackWithVolumePrices = policy.stackWithVolumePrices
            )

            val promoId = item.promotionId
            if (promoId.isNullOrBlank()) {
                return@map nonPromoAlt
            }

            val isCombo = promotionMap[promoId]?.type == "COMBO"
            if (!policy.stackWithPromotions) {
                return@map if (isCombo) {
                    if (promoId in comboIdsToDrop) nonPromoAlt else item
                } else {
                    if (nonPromoAlt.subtotal < item.subtotal) nonPromoAlt else item
                }
            }

            val hasVolumeDiscount = (item.pricing?.volumeDiscount ?: 0.0) > 0.0
            if (!policy.stackWithVolumePrices && hasVolumeDiscount) {
                if (!isCombo && product != null) {
                    val basePromo = getBestPromotionForProduct(
                        product = product,
                        basePrice = baseUnitPrice,
                        quantity = item.quantity.toDouble(),
                        promotions = promotions,
                        now = now
                    )
                    if (basePromo != null) {
                        val promoOnBaseUnit = basePromo.unitPrice
                        val stackedUnit = applyCustomerDiscountUnitPrice(
                            promoOnBaseUnit,
                            policy.discountPercent,
                            unitCost
                        )
                        val qty = item.quantity.toDouble()
                        val promoOnBaseSubtotal = roundMoney(qty * promoOnBaseUnit * multiplier)
                        val stackedSubtotal = roundMoney(qty * stackedUnit * multiplier)
                        val promoDisc =
                            roundMoney(
                                ((baseUnitPrice - promoOnBaseUnit) * qty * multiplier).coerceAtLeast(
                                    0.0
                                )
                            )
                        val custDisc =
                            roundMoney((promoOnBaseSubtotal - stackedSubtotal).coerceAtLeast(0.0))
                        val candidate = if (stackedSubtotal <= nonPromoAlt.subtotal) {
                            item.copy(
                                originalPrice = baseUnitPrice,
                                unitPrice = stackedUnit,
                                unitCost = unitCost,
                                subtotal = stackedSubtotal,
                                promotionId = basePromo.promotion.id,
                                promotionName = basePromo.promotion.name,
                                promotionDiscount = promoDisc.takeIf { it > 0.0 },
                                customerDiscount = custDisc.takeIf { it > 0.0 },
                                pricing = OrderItemPricing(
                                    baseUnitPrice = baseUnitPrice,
                                    volumeUnitPrice = baseUnitPrice,
                                    finalUnitPrice = stackedUnit,
                                    quantity = qty,
                                    baseSubtotal = roundMoney(qty * baseUnitPrice * multiplier),
                                    volumeDiscount = 0.0,
                                    promotionDiscount = promoDisc,
                                    customerDiscount = custDisc,
                                    finalSubtotal = stackedSubtotal
                                )
                            )
                        } else {
                            nonPromoAlt
                        }
                        return@map if (candidate.subtotal < item.subtotal) candidate else item
                    }
                }
                return@map if (nonPromoAlt.subtotal < item.subtotal) nonPromoAlt else item
            }

            val prevSubtotal = roundMoney(item.subtotal)
            val stackedUnit = applyCustomerDiscountUnitPrice(
                item.unitPrice,
                policy.discountPercent,
                unitCost
            )
            val finalSubtotal = roundMoney(item.quantity.toDouble() * stackedUnit * multiplier)
            val addedCustomerDiscount =
                roundMoney((prevSubtotal - finalSubtotal).coerceAtLeast(0.0))
            if (addedCustomerDiscount <= 0.0) {
                return@map item
            }

            val prevPricing = item.pricing
            item.copy(
                unitPrice = stackedUnit,
                unitCost = unitCost,
                subtotal = finalSubtotal,
                customerDiscount = addedCustomerDiscount,
                pricing = prevPricing?.copy(
                    finalUnitPrice = stackedUnit,
                    customerDiscount = roundMoney(prevPricing.customerDiscount + addedCustomerDiscount),
                    finalSubtotal = finalSubtotal
                )
            )
        }

        return mergeUnpromotedDuplicateLines(adjusted)
    }

    private fun mergeUnpromotedDuplicateLines(items: List<OrderItem>): List<OrderItem> {
        val result = mutableListOf<OrderItem>()
        val indexByKey = mutableMapOf<String, Int>()

        for (item in items) {
            if (!item.promotionId.isNullOrBlank()) {
                result.add(item)
                continue
            }
            val baseKey = item.productId.ifBlank { "${item.barcode}-${item.article}" }
            val key = "$baseKey::${item.unitPrice}"
            val existingIdx = indexByKey[key]
            if (existingIdx == null) {
                indexByKey[key] = result.size
                result.add(item)
                continue
            }
            val existing = result[existingIdx]
            val mergedQty = (existing.quantity.toDouble() + item.quantity.toDouble()).toFloat()
            val mergedSubtotal = roundMoney(existing.subtotal + item.subtotal)
            val mergedCustDisc =
                roundMoney((existing.customerDiscount ?: 0.0) + (item.customerDiscount ?: 0.0))
            val prevPricing = existing.pricing
            val itemPricing = item.pricing
            result[existingIdx] = existing.copy(
                quantity = mergedQty,
                subtotal = mergedSubtotal,
                customerDiscount = mergedCustDisc.takeIf { it > 0.0 },
                pricing = if (prevPricing != null && itemPricing != null) {
                    prevPricing.copy(
                        quantity = mergedQty.toDouble(),
                        baseSubtotal = roundMoney(prevPricing.baseSubtotal + itemPricing.baseSubtotal),
                        volumeDiscount = roundMoney(prevPricing.volumeDiscount + itemPricing.volumeDiscount),
                        promotionDiscount = roundMoney(prevPricing.promotionDiscount + itemPricing.promotionDiscount),
                        customerDiscount = roundMoney(prevPricing.customerDiscount + itemPricing.customerDiscount),
                        finalSubtotal = mergedSubtotal
                    )
                } else existing.pricing
            )
        }
        return result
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
