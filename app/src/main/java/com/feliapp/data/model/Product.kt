package com.feliapp.data.model

data class Product(
    var id: Int = 0, //codigo de barras
    var branch: String = "", // marca
    var article: String = "", //articulo
    var cost: Float = 0.0f, // precio de costo
    var gains: Float = 0.0f, //porcentaje de ganancia
    var price: Float = 0.0f//precio de venta
) {
    companion object {
        fun mapToDomain(dataProduct: Map<String, String>) = Product(
            id = dataProduct["id"]?.toInt() ?: 0,
            branch = dataProduct["branch"] ?: "",
            article = dataProduct["article"] ?: "",
            cost = dataProduct["cost"]?.toFloat() ?: 0.0f,
            gains = dataProduct["gains"]?.toFloat() ?: 0.0f,
            price = dataProduct["price"]?.toFloat() ?: 0.0f
        )
    }
}
