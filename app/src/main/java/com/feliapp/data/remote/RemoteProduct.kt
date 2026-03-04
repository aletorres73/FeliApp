package com.feliapp.data.remote

import com.feliapp.domain.model.product.Product
import com.google.firebase.firestore.PropertyName

data class RemoteProduct(
    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String? = null,

    @get:PropertyName("marca")
    @set:PropertyName("marca")
    var branch: String? = null,

    @get:PropertyName("articulo")
    @set:PropertyName("articulo")
    var article: String? = null,

    @get:PropertyName("costo")
    @set:PropertyName("costo")
    var cost: Float? = null,

    @get:PropertyName("ganancia")
    @set:PropertyName("ganancia")
    var gains: Float? = null,

    @get:PropertyName("precio")
    @set:PropertyName("precio")
    var price: Float? = null,

    @get:PropertyName("stock")
    @set:PropertyName("stock")
    var stock: Int? = null,

    @get:PropertyName("activo")
    @set:PropertyName("activo")
    var active: Boolean? = null,

    @get:PropertyName("ventaPorPeso")
    @set:PropertyName("ventaPorPeso")
    var saleWeight: Boolean? = null,

    @get:PropertyName("cantidadVendida")
    @set:PropertyName("cantidadVendida")
    var quantitySold: Int? = null,

    @get:PropertyName("pesoVendido")
    @set:PropertyName("pesoVendido")
    var weightSold: Float? = null,

    @get:PropertyName("createdAt")
    @set:PropertyName("createdAt")
    var createdAt: Long? = null,

    @get:PropertyName("updatedAt")
    @set:PropertyName("updatedAt")
    var updatedAt: Long? = null,

    @get:PropertyName("peso")
    @set:PropertyName("peso")
    var weight: Float? = null
)

fun RemoteProduct.toDomain() = Product(
    id = id ?: "",
    branch = branch ?: "",
    article = article ?: "",
    cost = cost ?: 0f,
    gains = gains ?: 0f,
    price = price ?: 0f,
    stock = stock ?: 0,
    active = active ?: true,
    saleWeight = saleWeight ?: false,
    quantitySold = quantitySold ?: 0,
    createdAt = createdAt ?: 0L,
    updatedAt = updatedAt ?: 0L,
    weight = weight ?: 0f,
    weightSold = weightSold ?: 0f
)


