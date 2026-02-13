package com.feliapp.domain.model.local

import com.feliapp.domain.model.remote.RemoteProduct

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
    val updatedAt: Long = 0L
)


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
    weight = weight
)