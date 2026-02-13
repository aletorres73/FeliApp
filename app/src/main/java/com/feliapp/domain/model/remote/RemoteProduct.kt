package com.feliapp.domain.model.remote

import com.feliapp.domain.model.local.Product
import com.google.firebase.firestore.PropertyName

data class RemoteProduct(
    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String? = null, //codigo de barras
    @get:PropertyName("marca")
    @set:PropertyName("marca")
    var branch: String? = null, // marca
    @get:PropertyName("articulo")
    @set:PropertyName("articulo")
    var article: String? = null, //articulo
    @get:PropertyName("costo")
    @set:PropertyName("costo")
    var cost: Float? = null, // precio de costo
    @get:PropertyName("ganancia")
    @set:PropertyName("ganancia")
    var gains: Float? = null, //porcentaje de ganancia
    @get:PropertyName("precio")
    @set:PropertyName("precio")
    var price: Float? = null //precio de venta
) {
    companion object {
        fun toDomain(dataProduct: Product) = RemoteProduct(
            id = dataProduct.id,
            branch = dataProduct.branch,
            article = dataProduct.article,
            cost = dataProduct.cost,
            gains = dataProduct.gains,
            price = dataProduct.price
        )
    }

    fun toProductModel() = Product(
        id = id ?: "",
        barcode = id ?: "",
        branch = branch ?: "",
        article = article ?: "",
        cost = cost ?: 0.0f,
        gains = gains ?: 0.0f,
        price = price ?: 0.0f
    )
}