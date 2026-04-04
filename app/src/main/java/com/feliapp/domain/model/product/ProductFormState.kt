package com.feliapp.domain.model.product

import android.util.Log
import com.feliapp.domain.entities.toFloatSafe

data class ProductFormState(
    val id: String = "",
    val branch: String = "",
    val article: String = "",
    val cost: String = "",
    val gains: String = "",
    val price: String = "",
    val stock: String = "",
    val weight: String = "",
    val saleWeight: Boolean = false,
    val editing: EditingField? = null
)

fun Product.toFormState(): ProductFormState {
    return ProductFormState(
        id = id,
        branch = branch,
        article = article,
        cost = if (cost == 0f) "0.00" else "%.2f".format(cost),
        gains = if (gains == 0f) "0" else "%.0f".format(gains),
        price = if (price == 0f) "0.00" else "%.2f".format(price),
        stock = if (stock == 0) "0" else stock.toString(),
        weight = if (weight == 0f) "0.00" else weight.toString(),
        saleWeight = saleWeight
    )
}

enum class EditingField {
    COST, GAINS, PRICE
}

sealed interface ProductFormEvent {
    data class IdChanged(val value: String) : ProductFormEvent
    data class BranchChanged(val value: String) : ProductFormEvent
    data class ArticleChanged(val value: String) : ProductFormEvent
    data class CostChanged(val value: String) : ProductFormEvent
    data class GainsChanged(val value: String) : ProductFormEvent
    data class PriceChanged(val value: String) : ProductFormEvent
    data class StockChanged(val value: String) : ProductFormEvent
    data class WeightChanged(val value: String) : ProductFormEvent
    data class SaleWeightChanged(val value: Boolean) : ProductFormEvent
}

fun ProductFormState.reduce(event: ProductFormEvent): ProductFormState {

    return when (event) {

        is ProductFormEvent.CostChanged -> {
            val newCost = event.value
            val costValue = newCost.toFloatSafe()
            val gainsValue = gains.toFloatSafe()

            val newPrice =
                if (costValue != null && gainsValue != null)
                    "%.2f".format(costValue + (costValue * gainsValue / 100f))
                else price

            copy(
                cost = newCost,
                price = newPrice,
                editing = EditingField.COST
            )
        }

        is ProductFormEvent.GainsChanged -> {
            val newGains = event.value
            val costValue = cost.toFloatSafe()
            val gainsValue = newGains.toFloatSafe()

            val newPrice =
                if (costValue != null && gainsValue != null)
                    "%.2f".format(costValue + (costValue * gainsValue / 100f))
                else price

            copy(
                gains = newGains,
                price = newPrice,
                editing = EditingField.GAINS
            )
        }

        is ProductFormEvent.PriceChanged -> {
            val newPrice = event.value
            val costValue = cost.toFloatSafe()
            val priceValue = newPrice.toFloatSafe()

            val newGains =
                if (costValue != null && priceValue != null && costValue != 0f)
                    "%.0f".format(((priceValue - costValue) / costValue) * 100f)
                else gains

            copy(
                price = newPrice,
                gains = newGains,
                editing = EditingField.PRICE
            )
        }

        is ProductFormEvent.IdChanged ->
            copy(id = event.value)

        is ProductFormEvent.BranchChanged ->
            copy(branch = event.value)

        is ProductFormEvent.ArticleChanged ->
            copy(article = event.value)

        is ProductFormEvent.StockChanged ->
            copy(stock = event.value)

        is ProductFormEvent.WeightChanged ->
            copy(weight = event.value)

        is ProductFormEvent.SaleWeightChanged ->
            copy(saleWeight = event.value)
    }
}

fun ProductFormState.toProductOrNull(): Product? {

    Log.i("FeliAppOnly", "ProductFormState --- toProductOrNull: $this")

    val costValue = cost.toFloatSafe() ?: return null
    val priceValue = price.toFloatSafe() ?: return null
    val gainsValue = gains.toFloatSafe() ?: return null

    return Product(
        id = id.trim(),
        branch = branch.trim(),
        article = article.trim(),
        cost = costValue,
        gains = gainsValue,
        price = priceValue,
        stock = if (saleWeight) 0 else stock.toIntOrNull() ?: 0,
        weight = if (saleWeight) weight.toFloatSafe() ?: 0f else 0f,
        saleWeight = saleWeight
    )
}