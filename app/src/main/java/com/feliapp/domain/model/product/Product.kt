package com.feliapp.domain.model.product

import com.feliapp.data.remote.RemoteProduct

data class VolumePrice(
    val fromQuantity: String = "",
    val specialPrice: String = "",
    val gains: String = ""
)

data class ComboComponent(
    val productId: String = "",
    val quantity: Int = 1,
    val priceCombo: Double = 0.0
)

data class Product(
    val id: String = "",              // barcode por ahora
    val branch: String = "",
    val article: String = "",
    val cost: Float = 0f,
    val gains: Float = 0f,
    val price: Float = 0f,
    val stock: Int = 0,
    val weight: Float = 0f,
    val active: Boolean = true,
    val saleWeight: Boolean = false,
    val quantitySold: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val weightSold: Float = 0f,
    val volumePrices: List<VolumePrice> = emptyList(),
    val isCombo: Boolean = false,
    val comboComponents: List<ComboComponent> = emptyList(),
    val expirationDate: Long? = null,
    val lastSoldAt: Long? = null,
    val unitsPerBulk: Int? = null,
    val bulkCost: Double? = null,
    val lastSupplierId: String? = null,
    val previousCost: Double? = null,
    val suggestedPrice: Double? = null,
    val pricingReviewPending: Boolean = false,
    val costUpdatedAt: Long? = null,
    val isParent: Boolean = false,
    val parentId: String? = null,
    val stockLinked: Boolean = false,
    val conversionFactor: Double? = null,
    val imageUrl: String? = null,
    val isEssential: Boolean = false,
    val minStock: Double? = null
)

fun Product.isValidForCreate(): Boolean {
    return id.isNotBlank() &&
            branch.isNotBlank() &&
            article.isNotBlank() &&
            parentId != id &&
            (!isParent || parentId == null) &&
            (!stockLinked || (parentId != null && (conversionFactor ?: 0.0) > 0.0)) &&
            (!isCombo || comboComponents.isNotEmpty()) &&
            comboComponents.all { it.productId.isNotBlank() && it.productId != id && it.quantity > 0 }
}

fun Product.isEmpty() =
    id.isEmpty() && branch.isEmpty() && article.isEmpty()

fun Product.toRemote() = RemoteProduct(
    id = id,
    branch = branch,
    article = article,
    cost = cost,
    gains = gains,
    price = price,
    stock = stock,
    active = active,
    saleWeight = saleWeight,
    quantitySold = quantitySold,
    createdAt = createdAt,
    updatedAt = updatedAt,
    weight = weight,
    weightSold = weightSold,
    volumePrices = volumePrices,
    isCombo = isCombo,
    comboComponents = comboComponents,
    expirationDate = expirationDate,
    lastSoldAt = lastSoldAt,
    unitsPerBulk = unitsPerBulk,
    bulkCost = bulkCost,
    lastSupplierId = lastSupplierId,
    previousCost = previousCost,
    suggestedPrice = suggestedPrice,
    pricingReviewPending = pricingReviewPending,
    costUpdatedAt = costUpdatedAt,
    isParent = isParent,
    parentId = parentId,
    stockLinked = stockLinked,
    conversionFactor = conversionFactor,
    imageUrl = imageUrl,
    isEssential = isEssential,
    minStock = minStock?.takeIf { it > 0.0 }
)

enum class ExpirationState {
    EXPIRED,
    EXPIRING_SOON
}

private const val EXPIRING_SOON_WINDOW_MS = 15L * 24 * 60 * 60 * 1000

fun Product.expirationState(now: Long = System.currentTimeMillis()): ExpirationState? {
    val date = expirationDate ?: return null
    return when {
        date <= now -> ExpirationState.EXPIRED
        date - now < EXPIRING_SOON_WINDOW_MS -> ExpirationState.EXPIRING_SOON
        else -> null
    }
}

fun Product.isSlowMover(
    now: Long = System.currentTimeMillis(),
    settings: RotationSettings = RotationSettings()
): Boolean {
    if (saleWeight && weight <= 0f || !saleWeight && stock <= 0) return false
    val inactivityMs = settings.inactivityDays * 24 * 60 * 60 * 1000L
    val lastSale = lastSoldAt?.takeIf { it > 0 }
    if (lastSale == null) {
        val created = createdAt.takeIf { it > 0 } ?: 0L
        return created == 0L || now - created > inactivityMs
    }
    return now - lastSale > inactivityMs
}

enum class StockLevel {
    CRITICAL,
    LOW,
    OK,
}

data class StockLevelRemote(
    val criticalWeight: Float = 0f,
    val lowWeight: Float = 0.3f,
    val criticalStock: Int = 0,
    val lowStock: Int = 3
)

fun Product.stockLevel(
    remote: StockLevelRemote = StockLevelRemote(),
    settings: RotationSettings? = null
): StockLevel {
    val customMin = minStock?.takeIf { it > 0.0 }
    val lWeight = customMin?.toFloat() ?: settings?.lowWeight ?: remote.lowWeight
    val lStock = customMin?.toInt() ?: settings?.lowStock ?: remote.lowStock

    return if (saleWeight) {
        when {
            weight <= 0f -> StockLevel.CRITICAL
            weight <= lWeight -> StockLevel.LOW
            else -> StockLevel.OK
        }
    } else {
        when {
            stock <= 0 -> StockLevel.CRITICAL
            stock.toDouble() <= (customMin ?: lStock.toDouble()) -> StockLevel.LOW
            else -> StockLevel.OK
        }
    }
}

fun Product.stockLevel(settings: RotationSettings): StockLevel =
    stockLevel(remote = StockLevelRemote(), settings = settings)

fun Product.daysSinceCreation(now: Long = System.currentTimeMillis()): Long {
    val days = (now - createdAt) / (1000L * 60 * 60 * 24)
    return maxOf(1L, days)
}

fun Product.analysisDaysWindow(
    now: Long = System.currentTimeMillis(),
    settings: RotationSettings = RotationSettings()
): Long {
    val totalDays = daysSinceCreation(now)
    return minOf(totalDays, settings.analysisWindowDays.toLong())
}

fun Product.salesPerDay(
    now: Long = System.currentTimeMillis(),
    settings: RotationSettings = RotationSettings(),
    recentSales: Float? = null
): Float {
    if (recentSales == null && isSlowMover(now, settings)) return 0f
    val totalSold = recentSales ?: if (saleWeight) weightSold else quantitySold.toFloat()
    val daysWindow = analysisDaysWindow(now, settings)
    return totalSold / maxOf(1L, daysWindow)
}

fun Product.daysOfStockCoverage(
    now: Long = System.currentTimeMillis(),
    settings: RotationSettings = RotationSettings(),
    recentSales: Float? = null
): Float? {
    val daily = salesPerDay(now, settings, recentSales)
    if (daily <= 0f) return null
    val currentStock = if (saleWeight) weight else stock.toFloat()
    return currentStock / daily
}

fun Product.unitProfit(): Float {
    return if (price > 0f && cost > 0f && price >= cost) {
        price - cost
    } else if (cost > 0f && gains > 0f) {
        cost * (gains / 100f)
    } else {
        gains
    }
}

fun Product.salesMarginPercent(): Float {
    if (price <= 0f) return 0f
    val profit = unitProfit()
    return (profit / price) * 100f
}

fun Product.dailyProfitImpact(
    now: Long = System.currentTimeMillis(),
    settings: RotationSettings = RotationSettings(),
    recentSales: Float? = null
): Float {
    return salesPerDay(now, settings, recentSales) * unitProfit()
}

enum class UrgencyLevel { HIGH, MEDIUM, LOW }

fun Product.urgencyLevel(
    now: Long = System.currentTimeMillis(),
    settings: RotationSettings = RotationSettings(),
    recentSales: Float? = null
): UrgencyLevel {
    if (recentSales == null && isSlowMover(now, settings)) return UrgencyLevel.LOW

    val impact = dailyProfitImpact(now, settings, recentSales)
    val sales = salesPerDay(now, settings, recentSales)

    return when {
        impact >= settings.highDailyProfitThreshold || sales >= settings.highRotationThreshold -> UrgencyLevel.HIGH
        impact >= settings.mediumDailyProfitThreshold || sales >= settings.mediumRotationThreshold -> UrgencyLevel.MEDIUM
        else -> UrgencyLevel.LOW
    }
}
