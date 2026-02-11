package com.feliapp.domain.model.local

data class Product(
    val id: String = "",              // UUID o barcode si lo decidís así
    val barcode: String = "",          // código escaneable
    val branch: String = "",           // marca
    val article: String = "",          // nombre / descripción
    val cost: Float = 0f,
    val gains: Float = 0f,             // porcentaje
    val price: Float = 0f,
    val stock: Int = 0,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val quantitySold: Int = 0,
    val saleWeight: Boolean = false
)


fun Product.isEmpty() =
    id.isEmpty() && branch.isEmpty() && article.isEmpty()
