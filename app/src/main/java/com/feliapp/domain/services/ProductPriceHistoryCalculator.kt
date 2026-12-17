package com.feliapp.domain.services

import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.product.Product
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round

const val DEFAULT_PRICE_HISTORY_MONTHS = 12
const val DEFAULT_STALE_PRICE_DAYS = 60
private const val DAY_MS = 86_400_000L
private const val MIN_SIGNIFICANT_SAVINGS_PERCENT = 0.5

data class CanonicalProductInfo(
    val canonicalId: String,
    val divisor: Double,
    val saleWeight: Boolean
)

data class ProductPriceEntry(
    val purchaseId: String,
    val productId: String,
    val supplierId: String,
    val supplierName: String,
    val date: Long,
    val quantity: Double,
    val saleWeight: Boolean,
    val rawUnitCost: Double,
    val effectiveUnitCost: Double,
    val globalDiscountFactor: Double,
    val hasGlobalDiscount: Boolean,
    val deltaPercentVsPrev: Double? = null,
    val deltaPercentSameSupplier: Double? = null
)

data class SupplierPriceStanding(
    val supplierId: String,
    val supplierName: String,
    val lastEffectiveUnitCost: Double,
    val lastPurchaseDate: Long,
    val daysSinceLastPurchase: Int,
    val isStale: Boolean,
    val minCost: Double,
    val maxCost: Double,
    val avgCost: Double,
    val purchaseCount: Int,
    val isBestActive: Boolean,
    val isMostRecent: Boolean,
    val diffPercentVsBest: Double
)

data class PotentialSavings(
    val bestSupplierId: String,
    val bestSupplierName: String,
    val amount: Double,
    val percent: Double
)

data class ProductPriceSummary(
    val canonicalProductId: String,
    val saleWeight: Boolean,
    val entries: List<ProductPriceEntry>,
    val latestEntry: ProductPriceEntry?,
    val lastStepDeltaPercent: Double?,
    val periodVariationPercent: Double?,
    val minCost: Double,
    val maxCost: Double,
    val bestSupplier: SupplierPriceStanding?,
    val suppliersRanking: List<SupplierPriceStanding>,
    val allSuppliersStale: Boolean,
    val potentialSavings: PotentialSavings?
)

data class CheaperSupplierAlternative(
    val supplierId: String,
    val supplierName: String,
    val lastEffectiveUnitCost: Double,
    val daysSinceLastPurchase: Int,
    val savingsAmount: Double,
    val savingsPercent: Double
)

data class DraftCostComparison(
    val deltaVsSameSupplierPercent: Double?,
    val deltaVsLastOverallPercent: Double?,
    val cheaperAlternative: CheaperSupplierAlternative?
)

private fun roundDecimals(value: Double, decimals: Int): Double {
    val factor = 10.0.pow(decimals)
    return round(value * factor) / factor
}

fun getWindowStartTimestamp(
    windowMonths: Int = DEFAULT_PRICE_HISTORY_MONTHS,
    now: Long = System.currentTimeMillis()
): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.MONTH, -windowMonths.coerceAtLeast(1))
    }
    return cal.timeInMillis
}

fun calculatePercentDelta(current: Double, previous: Double): Double? {
    if (!current.isFinite() || !previous.isFinite() || previous <= 0.0) return null
    return roundDecimals(((current - previous) / previous) * 100.0, 1)
}

fun computePurchaseGlobalDiscountFactor(purchase: Purchase): Double {
    val itemsSubtotal = purchase.items.sumOf { it.subtotal.coerceAtLeast(0.0) }
    if (itemsSubtotal <= 0.005) return 1.0
    val total = purchase.total
    if (total.isFinite() && total >= 0.0 && total < itemsSubtotal - 0.005) {
        return (total / itemsSubtotal).coerceIn(0.0, 1.0)
    }
    return 1.0
}

fun resolveCanonicalProductInfo(
    productId: String,
    productsById: Map<String, Product>
): CanonicalProductInfo {
    val product = productsById[productId]
        ?: return CanonicalProductInfo(canonicalId = productId, divisor = 1.0, saleWeight = false)

    val parentId = product.parentId?.trim()?.takeIf(String::isNotEmpty)
    val factor = product.conversionFactor ?: 0.0
    if (product.stockLinked && parentId != null && factor.isFinite() && factor > 0.0) {
        val parent = productsById[parentId]
        return CanonicalProductInfo(
            canonicalId = parentId,
            divisor = factor,
            saleWeight = parent?.saleWeight ?: product.saleWeight
        )
    }

    return CanonicalProductInfo(
        canonicalId = product.id,
        divisor = 1.0,
        saleWeight = product.saleWeight
    )
}

fun getProductPriceSummary(
    index: Map<String, ProductPriceSummary>,
    product: Product?
): ProductPriceSummary? {
    if (product == null) return null
    index[product.id]?.let { return it }
    val parentId = product.parentId?.trim()?.takeIf(String::isNotEmpty)
    if (product.stockLinked && parentId != null) {
        return index[parentId]
    }
    return null
}

fun buildProductPriceHistoryIndex(
    purchases: List<Purchase>,
    products: List<Product>,
    suppliers: List<Supplier>,
    windowMonths: Int = DEFAULT_PRICE_HISTORY_MONTHS,
    staleDays: Int = DEFAULT_STALE_PRICE_DAYS,
    now: Long = System.currentTimeMillis()
): Map<String, ProductPriceSummary> {
    val productsById = products.associateBy(Product::id)
    val supplierNamesById = suppliers.associate { it.id to it.name }
    val cutoffMs = if (windowMonths > 0) getWindowStartTimestamp(windowMonths, now) else 0L

    val rawEntriesByProduct = linkedMapOf<String, MutableList<ProductPriceEntry>>()

    for (purchase in purchases) {
        if (purchase.status != PurchaseStatus.RECEIVED) continue
        val date = purchase.receivedAt?.takeIf { it > 0L } ?: purchase.createdAt
        if (date <= 0L || date < cutoffMs || purchase.items.isEmpty()) continue

        val globalDiscountFactor = computePurchaseGlobalDiscountFactor(purchase)
        val hasGlobalDiscount = globalDiscountFactor < 0.9999
        val supplierId = purchase.supplierId.ifBlank { "unknown" }
        val supplierName = supplierNamesById[supplierId] ?: "Proveedor sin nombre"

        for (item in purchase.items) {
            if (item.productId.isBlank() || item.quantity <= 0.0 || item.unitCost <= 0.0) continue
            val canonical = resolveCanonicalProductInfo(item.productId, productsById)
            val rawUnitCost = roundDecimals(item.unitCost / canonical.divisor, 4)
            val effectiveUnitCost = roundDecimals(rawUnitCost * globalDiscountFactor, 4)

            rawEntriesByProduct.getOrPut(canonical.canonicalId) { mutableListOf() }.add(
                ProductPriceEntry(
                    purchaseId = purchase.docId,
                    productId = canonical.canonicalId,
                    supplierId = supplierId,
                    supplierName = supplierName,
                    date = date,
                    quantity = item.quantity,
                    saleWeight = canonical.saleWeight,
                    rawUnitCost = rawUnitCost,
                    effectiveUnitCost = effectiveUnitCost,
                    globalDiscountFactor = globalDiscountFactor,
                    hasGlobalDiscount = hasGlobalDiscount
                )
            )
        }
    }

    val result = linkedMapOf<String, ProductPriceSummary>()

    for ((canonicalId, rawEntries) in rawEntriesByProduct) {
        val entriesAsc = rawEntries.sortedBy(ProductPriceEntry::date)
        val prevCostBySupplier = mutableMapOf<String, Double>()
        var prevOverallCost: Double? = null
        var minCost = Double.POSITIVE_INFINITY
        var maxCost = Double.NEGATIVE_INFINITY

        val enrichedAsc = mutableListOf<ProductPriceEntry>()
        val costsBySupplier = mutableMapOf<String, MutableList<Double>>()
        val lastEntryBySupplier = mutableMapOf<String, ProductPriceEntry>()

        for (entry in entriesAsc) {
            val deltaOverall =
                prevOverallCost?.let { calculatePercentDelta(entry.effectiveUnitCost, it) }
            val deltaSupplier = prevCostBySupplier[entry.supplierId]?.let {
                calculatePercentDelta(entry.effectiveUnitCost, it)
            }
            val enriched = entry.copy(
                deltaPercentVsPrev = deltaOverall,
                deltaPercentSameSupplier = deltaSupplier
            )
            enrichedAsc.add(enriched)

            prevOverallCost = entry.effectiveUnitCost
            prevCostBySupplier[entry.supplierId] = entry.effectiveUnitCost
            if (entry.effectiveUnitCost < minCost) minCost = entry.effectiveUnitCost
            if (entry.effectiveUnitCost > maxCost) maxCost = entry.effectiveUnitCost

            costsBySupplier.getOrPut(entry.supplierId) { mutableListOf() }
                .add(entry.effectiveUnitCost)
            val prevLast = lastEntryBySupplier[entry.supplierId]
            if (prevLast == null || entry.date >= prevLast.date) {
                lastEntryBySupplier[entry.supplierId] = enriched
            }
        }

        val entriesDesc = enrichedAsc.reversed()
        val latestEntry = entriesDesc.firstOrNull()

        val rawStandings = lastEntryBySupplier.map { (supplierId, lastEntry) ->
            val costs = costsBySupplier.getValue(supplierId)
            val daysSince =
                floor(((now - lastEntry.date).coerceAtLeast(0L)).toDouble() / DAY_MS).toInt()
            val isStale = daysSince > staleDays
            SupplierPriceStanding(
                supplierId = supplierId,
                supplierName = lastEntry.supplierName,
                lastEffectiveUnitCost = lastEntry.effectiveUnitCost,
                lastPurchaseDate = lastEntry.date,
                daysSinceLastPurchase = daysSince,
                isStale = isStale,
                minCost = costs.min(),
                maxCost = costs.max(),
                avgCost = roundDecimals(costs.sum() / costs.size, 4),
                purchaseCount = costs.size,
                isBestActive = false,
                isMostRecent = latestEntry?.supplierId == supplierId,
                diffPercentVsBest = 0.0
            )
        }.sortedWith { a, b ->
            if (a.isStale != b.isStale) {
                if (a.isStale) 1 else -1
            } else if (abs(a.lastEffectiveUnitCost - b.lastEffectiveUnitCost) > 0.0001) {
                a.lastEffectiveUnitCost.compareTo(b.lastEffectiveUnitCost)
            } else {
                b.lastPurchaseDate.compareTo(a.lastPurchaseDate)
            }
        }

        val bestCandidate = rawStandings.firstOrNull()
        val standings = rawStandings.mapIndexed { idx, standing ->
            val diff = if (bestCandidate != null && idx > 0) {
                calculatePercentDelta(
                    standing.lastEffectiveUnitCost,
                    bestCandidate.lastEffectiveUnitCost
                ) ?: 0.0
            } else 0.0
            standing.copy(
                isBestActive = idx == 0,
                diffPercentVsBest = diff
            )
        }
        val bestSupplier = standings.firstOrNull()
        val allSuppliersStale =
            standings.isNotEmpty() && standings.all(SupplierPriceStanding::isStale)

        val periodVariation = if (enrichedAsc.size >= 2) {
            calculatePercentDelta(
                enrichedAsc.last().effectiveUnitCost,
                enrichedAsc.first().effectiveUnitCost
            )
        } else null

        val potentialSavings = if (
            latestEntry != null &&
            bestSupplier != null &&
            !bestSupplier.isStale &&
            bestSupplier.supplierId != latestEntry.supplierId &&
            bestSupplier.lastEffectiveUnitCost < latestEntry.effectiveUnitCost
        ) {
            val amount =
                roundDecimals(latestEntry.effectiveUnitCost - bestSupplier.lastEffectiveUnitCost, 4)
            val percent = roundDecimals((amount / latestEntry.effectiveUnitCost) * 100.0, 1)
            if (percent >= MIN_SIGNIFICANT_SAVINGS_PERCENT) {
                PotentialSavings(
                    bestSupplierId = bestSupplier.supplierId,
                    bestSupplierName = bestSupplier.supplierName,
                    amount = amount,
                    percent = percent
                )
            } else null
        } else null

        result[canonicalId] = ProductPriceSummary(
            canonicalProductId = canonicalId,
            saleWeight = latestEntry?.saleWeight ?: false,
            entries = entriesDesc,
            latestEntry = latestEntry,
            lastStepDeltaPercent = latestEntry?.deltaPercentVsPrev,
            periodVariationPercent = periodVariation,
            minCost = if (minCost.isFinite()) minCost else 0.0,
            maxCost = if (maxCost.isFinite()) maxCost else 0.0,
            bestSupplier = bestSupplier,
            suppliersRanking = standings,
            allSuppliersStale = allSuppliersStale,
            potentialSavings = potentialSavings
        )
    }

    return result
}

fun compareDraftCostAgainstHistory(
    summary: ProductPriceSummary?,
    draftUnitCost: Double,
    currentSupplierId: String?
): DraftCostComparison? {
    val latest = summary?.latestEntry ?: return null
    if (!draftUnitCost.isFinite() || draftUnitCost <= 0.0) return null

    val sameSupplierStanding = currentSupplierId?.let { sid ->
        summary.suppliersRanking.firstOrNull { it.supplierId == sid }
    }
    val deltaSameSupplier = sameSupplierStanding?.let {
        calculatePercentDelta(draftUnitCost, it.lastEffectiveUnitCost)
    }
    val deltaOverall = calculatePercentDelta(draftUnitCost, latest.effectiveUnitCost)

    val candidate = summary.suppliersRanking.firstOrNull {
        !it.isStale &&
                it.supplierId != currentSupplierId &&
                it.lastEffectiveUnitCost < draftUnitCost
    }
    val cheaperAlternative = candidate?.let {
        val savingsAmount = roundDecimals(draftUnitCost - it.lastEffectiveUnitCost, 4)
        val savingsPercent = roundDecimals((savingsAmount / draftUnitCost) * 100.0, 1)
        if (savingsPercent >= MIN_SIGNIFICANT_SAVINGS_PERCENT) {
            CheaperSupplierAlternative(
                supplierId = it.supplierId,
                supplierName = it.supplierName,
                lastEffectiveUnitCost = it.lastEffectiveUnitCost,
                daysSinceLastPurchase = it.daysSinceLastPurchase,
                savingsAmount = savingsAmount,
                savingsPercent = savingsPercent
            )
        } else null
    }

    return DraftCostComparison(
        deltaVsSameSupplierPercent = deltaSameSupplier,
        deltaVsLastOverallPercent = deltaOverall,
        cheaperAlternative = cheaperAlternative
    )
}
