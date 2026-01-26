package com.feliapp.data.model

data class Product(
    var id: String = "", //codigo de barras
    var branch: String = "", // marca
    var article: String = "", //articulo
    var cost: Float = 0.0f, // precio de costo
    var gains: Float = 0.0f, //porcentaje de ganancia
    var price: Float = 0.0f//precio de venta
)

fun Product.isEmpty() =
    id.isEmpty() && branch.isEmpty() && article.isEmpty()
