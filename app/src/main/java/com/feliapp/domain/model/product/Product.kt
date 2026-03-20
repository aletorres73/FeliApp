package com.feliapp.domain.model.product

import com.feliapp.data.remote.RemoteProduct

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
    val weightSold: Float = 0f
)

fun Product.isValidForCreate(): Boolean {
    return id.isNotBlank() &&
            branch.isNotBlank() &&
            article.isNotBlank()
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
    weightSold = weightSold
)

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

fun Product.stockLevel(remote: StockLevelRemote = StockLevelRemote()): StockLevel {
    return if (saleWeight) {
        when {
            weight <= remote.criticalWeight -> StockLevel.CRITICAL
            weight <= remote.lowWeight -> StockLevel.LOW
            else -> StockLevel.OK
        }
    } else {
        when {
            stock <= remote.criticalStock -> StockLevel.CRITICAL
            stock <= remote.lowStock -> StockLevel.LOW
            else -> StockLevel.OK
        }
    }
}
