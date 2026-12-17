package com.feliapp.domain.model.product

import com.feliapp.domain.entities.roundMoney
import com.feliapp.domain.entities.toDoubleSafe
import com.feliapp.domain.entities.toFloatSafe
import java.util.Locale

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
    val editing: EditingField? = null,
    val sourceProduct: Product = Product(),
    val expirationDate: Long? = null,
    val isParent: Boolean = false,
    val parentId: String = "",
    val stockLinked: Boolean = false,
    val conversionFactor: String = "",
    val isCombo: Boolean = false,
    val comboComponents: List<ComboComponent> = emptyList(),
    val comboProductIdInput: String = "",
    val comboQuantityInput: String = "1",
    val comboPriceInput: String = "0",
    val unitsPerBulk: String = "",
    val bulkCost: String = "",
    val lastSupplierId: String = "",
    val volumePrices: List<VolumePrice> = emptyList(),
    val imageUrl: String? = null,
    val isEssential: Boolean = false,
    val minStockText: String = ""
)

fun Product.toFormState(): ProductFormState {
    return ProductFormState(
        id = id,
        branch = branch,
        article = article,
        cost = if (cost == 0f) "0.00" else "%.2f".format(Locale.US, cost),
        gains = if (gains == 0f) "0.00" else "%.2f".format(Locale.US, gains),
        price = if (price == 0f) "0.00" else "%.2f".format(Locale.US, price),
        stock = if (stock == 0) "0" else stock.toString(),
        weight = if (weight == 0f) "0.00" else weight.toString(),
        saleWeight = saleWeight,
        sourceProduct = this,
        expirationDate = expirationDate,
        isParent = isParent,
        parentId = parentId.orEmpty(),
        stockLinked = stockLinked,
        conversionFactor = conversionFactor?.toString().orEmpty(),
        isCombo = isCombo,
        comboComponents = comboComponents,
        unitsPerBulk = unitsPerBulk?.toString().orEmpty(),
        bulkCost = bulkCost?.let { "%.2f".format(Locale.US, it) }.orEmpty(),
        lastSupplierId = lastSupplierId.orEmpty(),
        volumePrices = volumePrices.map { vp ->
            val spDouble = vp.specialPrice.toDoubleSafe()
            val gainsFloat = vp.gains.toFloatSafe()
            vp.copy(
                specialPrice = if (spDouble != null) "%.2f".format(
                    Locale.US,
                    spDouble
                ) else vp.specialPrice,
                gains = if (gainsFloat != null) "%.2f".format(Locale.US, gainsFloat) else vp.gains
            )
        },
        imageUrl = imageUrl,
        isEssential = isEssential,
        minStockText = minStock?.takeIf { it > 0.0 }?.let {
            if (it % 1.0 == 0.0 && !saleWeight) it.toLong().toString()
            else "%.2f".format(Locale.US, it).trimEnd('0').trimEnd('.')
        }.orEmpty()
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
    data class ExpirationDateChanged(val value: Long?) : ProductFormEvent
    data class IsParentChanged(val value: Boolean) : ProductFormEvent
    data class ParentIdChanged(val value: String, val parent: Product? = null) : ProductFormEvent
    data class StockLinkedChanged(val value: Boolean) : ProductFormEvent
    data class ConversionFactorChanged(val value: String) : ProductFormEvent
    data class IsComboChanged(val value: Boolean) : ProductFormEvent
    data class ComboProductIdChanged(val value: String) : ProductFormEvent
    data class ComboQuantityChanged(val value: String) : ProductFormEvent
    data class ComboPriceChanged(val value: String) : ProductFormEvent
    data object AddComboComponent : ProductFormEvent
    data class RemoveComboComponent(val index: Int) : ProductFormEvent
    data class UnitsPerBulkChanged(val value: String) : ProductFormEvent
    data class BulkCostChanged(val value: String) : ProductFormEvent
    data class LastSupplierIdChanged(val value: String) : ProductFormEvent
    data object AddVolumePriceScale : ProductFormEvent
    data class RemoveVolumePriceScale(val index: Int) : ProductFormEvent
    data class VolumePriceFromQuantityChanged(val index: Int, val value: String) : ProductFormEvent
    data class StepVolumePriceFromQuantity(val index: Int, val delta: Double) : ProductFormEvent
    data class VolumePriceGainsChanged(val index: Int, val value: String) : ProductFormEvent
    data class VolumePriceSpecialPriceChanged(val index: Int, val value: String) : ProductFormEvent
    data class ImageUrlChanged(val value: String?) : ProductFormEvent
    data class IsEssentialChanged(val value: Boolean) : ProductFormEvent
    data class MinStockChanged(val value: String) : ProductFormEvent
}

private fun updateVolumePricesForNewCost(
    volumePrices: List<VolumePrice>,
    costValue: Float?
): List<VolumePrice> {
    if (costValue == null || costValue <= 0f) return volumePrices
    return volumePrices.map { scale ->
        val scaleGains = scale.gains.toFloatSafe()
        val specialPriceValue = scale.specialPrice.toFloatSafe()
        if (scaleGains != null) {
            val specialPriceVal = (costValue + (costValue * scaleGains / 100f)).roundMoney()
            scale.copy(specialPrice = "%.2f".format(Locale.US, specialPriceVal))
        } else if (specialPriceValue != null && specialPriceValue > 0f) {
            val newGains = (((specialPriceValue - costValue) / costValue) * 100f).roundMoney()
            scale.copy(gains = "%.2f".format(Locale.US, newGains))
        } else {
            scale
        }
    }
}

fun ProductFormState.reduce(event: ProductFormEvent): ProductFormState {

    return when (event) {

        is ProductFormEvent.CostChanged -> {
            val newCost = event.value
            val costValue = newCost.toFloatSafe()
            val gainsValue = gains.toFloatSafe()

            val newPrice =
                if (costValue != null && gainsValue != null)
                    "%.2f".format(
                        Locale.US,
                        (costValue + (costValue * gainsValue / 100f)).roundMoney()
                    )
                else price

            val updatedVolumePrices = updateVolumePricesForNewCost(volumePrices, costValue)

            copy(
                cost = newCost,
                price = newPrice,
                volumePrices = updatedVolumePrices,
                editing = EditingField.COST
            )
        }

        is ProductFormEvent.GainsChanged -> {
            val newGains = event.value
            val costValue = cost.toFloatSafe()
            val gainsValue = newGains.toFloatSafe()

            val newPrice =
                if (costValue != null && gainsValue != null)
                    "%.2f".format(
                        Locale.US,
                        (costValue + (costValue * gainsValue / 100f)).roundMoney()
                    )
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
                    "%.2f".format(
                        Locale.US,
                        (((priceValue - costValue) / costValue) * 100f).roundMoney()
                    )
                else gains

            copy(
                price = newPrice,
                gains = newGains,
                editing = EditingField.PRICE
            )
        }

        is ProductFormEvent.IdChanged ->
            copy(id = event.value)

        is ProductFormEvent.ImageUrlChanged ->
            copy(imageUrl = event.value)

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

        is ProductFormEvent.ExpirationDateChanged ->
            copy(expirationDate = event.value)

        is ProductFormEvent.IsParentChanged ->
            copy(
                isParent = event.value,
                parentId = if (event.value) "" else parentId,
                stockLinked = if (event.value) false else stockLinked,
                conversionFactor = if (event.value) "" else conversionFactor
            )

        is ProductFormEvent.ParentIdChanged -> {
            val nextParentId = event.value
            val parent = event.parent
            val baseState = copy(
                parentId = nextParentId,
                isParent = if (nextParentId.isBlank()) isParent else false,
                stockLinked = if (nextParentId.isBlank()) false else stockLinked,
                conversionFactor = if (nextParentId.isBlank()) "" else conversionFactor
            )
            if (parent != null) {
                baseState.copy(
                    branch = parent.branch,
                    cost = if (parent.cost == 0f) "0.00" else "%.2f".format(Locale.US, parent.cost),
                    gains = if (parent.gains == 0f) "0.00" else "%.2f".format(
                        Locale.US,
                        parent.gains
                    ),
                    price = if (parent.price == 0f) "0.00" else "%.2f".format(
                        Locale.US,
                        parent.price
                    )
                )
            } else {
                baseState
            }
        }

        is ProductFormEvent.StockLinkedChanged ->
            copy(stockLinked = event.value)

        is ProductFormEvent.IsEssentialChanged ->
            copy(isEssential = event.value)

        is ProductFormEvent.MinStockChanged ->
            copy(minStockText = event.value)

        is ProductFormEvent.ConversionFactorChanged ->
            copy(conversionFactor = event.value)

        is ProductFormEvent.IsComboChanged ->
            copy(isCombo = event.value)

        is ProductFormEvent.ComboProductIdChanged ->
            copy(comboProductIdInput = event.value)

        is ProductFormEvent.ComboQuantityChanged ->
            copy(comboQuantityInput = event.value)

        is ProductFormEvent.ComboPriceChanged ->
            copy(comboPriceInput = event.value)

        ProductFormEvent.AddComboComponent -> {
            val quantity = comboQuantityInput.toIntOrNull()
            val price = comboPriceInput.toDoubleSafe()?.roundMoney()
            if (comboProductIdInput.isBlank() || quantity == null || quantity <= 0 || price == null || price < 0) {
                this
            } else {
                copy(
                    comboComponents = comboComponents + ComboComponent(
                        productId = comboProductIdInput,
                        quantity = quantity,
                        priceCombo = price
                    ),
                    comboProductIdInput = "",
                    comboQuantityInput = "1",
                    comboPriceInput = "0"
                )
            }
        }

        is ProductFormEvent.RemoveComboComponent ->
            copy(comboComponents = comboComponents.filterIndexed { index, _ -> index != event.index })

        is ProductFormEvent.UnitsPerBulkChanged -> {
            val nextState = copy(unitsPerBulk = event.value)
            val units = event.value.toIntOrNull()
            val bulk = bulkCost.toDoubleSafe()?.roundMoney()
            if (units != null && units > 0 && bulk != null && bulk > 0.0) {
                val unitCost = (bulk / units).toFloat().roundMoney()
                nextState.reduce(ProductFormEvent.CostChanged("%.2f".format(Locale.US, unitCost)))
                    .copy(unitsPerBulk = event.value)
            } else {
                nextState
            }
        }

        is ProductFormEvent.BulkCostChanged -> {
            val nextState = copy(bulkCost = event.value)
            val bulk = event.value.toDoubleSafe()?.roundMoney()
            val units = unitsPerBulk.toIntOrNull()
            if (units != null && units > 0 && bulk != null && bulk > 0.0) {
                val unitCost = (bulk / units).toFloat().roundMoney()
                nextState.reduce(ProductFormEvent.CostChanged("%.2f".format(Locale.US, unitCost)))
                    .copy(bulkCost = event.value)
            } else {
                nextState
            }
        }

        is ProductFormEvent.LastSupplierIdChanged ->
            copy(lastSupplierId = event.value)

        ProductFormEvent.AddVolumePriceScale ->
            copy(volumePrices = volumePrices + VolumePrice())

        is ProductFormEvent.RemoveVolumePriceScale ->
            copy(volumePrices = volumePrices.filterIndexed { index, _ -> index != event.index })

        is ProductFormEvent.VolumePriceFromQuantityChanged -> {
            val updated = volumePrices.mapIndexed { index, scale ->
                if (index == event.index) scale.copy(fromQuantity = event.value) else scale
            }
            copy(volumePrices = updated)
        }

        is ProductFormEvent.StepVolumePriceFromQuantity -> {
            val updated = volumePrices.mapIndexed { index, scale ->
                if (index == event.index) {
                    val currVal = scale.fromQuantity.toDoubleSafe() ?: 0.0
                    val minVal = if (saleWeight) 0.5 else 1.0
                    val calculated = (currVal + event.delta).roundMoney()
                    val newVal = maxOf(minVal, calculated)
                    val formatted =
                        if (newVal % 1.0 == 0.0) "%.0f".format(
                            Locale.US,
                            newVal
                        ) else "%.1f".format(Locale.US, newVal)
                    scale.copy(fromQuantity = formatted)
                } else scale
            }
            copy(volumePrices = updated)
        }

        is ProductFormEvent.VolumePriceGainsChanged -> {
            val updated = volumePrices.mapIndexed { index, scale ->
                if (index == event.index) {
                    val newGains = event.value
                    val costValue = cost.toFloatSafe()
                    val gainsValue = newGains.toFloatSafe()
                    val newSpecialPrice =
                        if (costValue != null && gainsValue != null && costValue > 0f) {
                        "%.2f".format(
                            Locale.US,
                            (costValue + (costValue * gainsValue / 100f)).roundMoney()
                        )
                    } else {
                        scale.specialPrice
                    }
                    scale.copy(gains = newGains, specialPrice = newSpecialPrice)
                } else scale
            }
            copy(volumePrices = updated)
        }

        is ProductFormEvent.VolumePriceSpecialPriceChanged -> {
            val updated = volumePrices.mapIndexed { index, scale ->
                if (index == event.index) {
                    val newSpecialPrice = event.value
                    val costValue = cost.toFloatSafe()
                    val specialPriceValue = newSpecialPrice.toFloatSafe()
                    val newGains =
                        if (costValue != null && specialPriceValue != null && costValue > 0f) {
                            "%.2f".format(
                                Locale.US,
                                (((specialPriceValue - costValue) / costValue) * 100f).roundMoney()
                            )
                        } else {
                            scale.gains
                        }
                    scale.copy(specialPrice = newSpecialPrice, gains = newGains)
                } else scale
            }
            copy(volumePrices = updated)
        }
    }
}

fun ProductFormState.toProductOrNull(): Product? {
    val rawCostValue = cost.toFloatSafe() ?: return null
    val rawPriceValue = price.toFloatSafe() ?: return null
    val rawGainsValue = gains.toFloatSafe() ?: return null

    val costValue = rawCostValue.roundMoney()
    val priceValue = rawPriceValue.roundMoney()
    val gainsValue = rawGainsValue.roundMoney()

    val stockValue = if (saleWeight) 0 else stock.toIntOrNull() ?: return null
    val weightValue = if (saleWeight) weight.toFloatSafe() ?: return null else 0f
    val parentIdValue = parentId.trim().takeIf { it.isNotEmpty() }
    val conversionFactorValue = conversionFactor.trim().takeIf { it.isNotEmpty() }?.toDoubleSafe()
        ?: if (conversionFactor.isBlank()) null else return null
    val unitsPerBulkValue = unitsPerBulk.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        ?: if (unitsPerBulk.isBlank()) null else return null
    val bulkCostValue = bulkCost.trim().takeIf { it.isNotEmpty() }?.toDoubleSafe()?.roundMoney()
        ?: if (bulkCost.isBlank()) null else return null
    val rawMinStock = if (minStockText.isBlank()) {
        null
    } else {
        minStockText.trim().toDoubleSafe() ?: return null
    }
    if (rawMinStock != null && rawMinStock < 0.0) return null
    val minStockValue = rawMinStock?.takeIf { it > 0.0 }

    if (id.isBlank() || branch.isBlank() || article.isBlank()) return null
    if (parentIdValue == id.trim() || isParent && parentIdValue != null) return null
    if (stockLinked && (parentIdValue == null || conversionFactorValue == null || conversionFactorValue <= 0.0)) return null
    if (conversionFactorValue != null && conversionFactorValue <= 0.0) return null
    if (unitsPerBulkValue != null && unitsPerBulkValue <= 0) return null
    if (bulkCostValue != null && bulkCostValue < 0.0) return null
    if (isCombo && comboComponents.isEmpty()) return null
    if (comboComponents.any { it.productId.isBlank() || it.productId == id.trim() || it.quantity <= 0 || it.priceCombo < 0.0 }) return null

    val validatedVolumePrices = mutableListOf<VolumePrice>()
    for (scale in volumePrices) {
        val fromQty = scale.fromQuantity.toDoubleSafe() ?: return null
        val spVal = scale.specialPrice.toDoubleSafe() ?: return null
        if (fromQty <= 0.0 || spVal <= 0.0) return null

        val roundedSp = spVal.roundMoney()
        val gainsVal = scale.gains.toFloatSafe()?.roundMoney()
        val gainsStr = if (gainsVal != null) "%.2f".format(Locale.US, gainsVal) else scale.gains

        validatedVolumePrices.add(
            scale.copy(
                fromQuantity = scale.fromQuantity.trim(),
                specialPrice = "%.2f".format(Locale.US, roundedSp),
                gains = gainsStr
            )
        )
    }

    return sourceProduct.copy(
        id = id.trim(),
        branch = branch.trim(),
        article = article.trim(),
        cost = costValue,
        gains = gainsValue,
        price = priceValue,
        stock = stockValue,
        weight = weightValue,
        saleWeight = saleWeight,
        expirationDate = expirationDate,
        isParent = isParent,
        parentId = parentIdValue,
        stockLinked = stockLinked,
        conversionFactor = conversionFactorValue,
        isCombo = isCombo,
        comboComponents = comboComponents,
        unitsPerBulk = unitsPerBulkValue,
        bulkCost = bulkCostValue,
        lastSupplierId = lastSupplierId.trim().takeIf { it.isNotEmpty() },
        volumePrices = validatedVolumePrices,
        imageUrl = imageUrl,
        isEssential = isEssential,
        minStock = minStockValue
    )
}

fun ProductFormState.toProductPartial(): Product {
    val validated = toProductOrNull()
    if (validated != null) return validated

    return sourceProduct.copy(
        id = id.trim(),
        branch = branch.trim(),
        article = article.trim(),
        cost = cost.toFloatSafe() ?: sourceProduct.cost,
        gains = gains.toFloatSafe() ?: sourceProduct.gains,
        price = price.toFloatSafe() ?: sourceProduct.price,
        stock = stock.toIntOrNull() ?: sourceProduct.stock,
        weight = weight.toFloatSafe() ?: sourceProduct.weight,
        saleWeight = saleWeight,
        expirationDate = expirationDate,
        isParent = isParent,
        parentId = parentId.trim().takeIf { it.isNotEmpty() },
        stockLinked = stockLinked,
        conversionFactor = conversionFactor.toDoubleSafe() ?: sourceProduct.conversionFactor,
        isCombo = isCombo,
        comboComponents = comboComponents,
        unitsPerBulk = unitsPerBulk.toIntOrNull() ?: sourceProduct.unitsPerBulk,
        bulkCost = bulkCost.toDoubleSafe()?.roundMoney() ?: sourceProduct.bulkCost,
        lastSupplierId = lastSupplierId.trim().takeIf { it.isNotEmpty() }
            ?: sourceProduct.lastSupplierId,
        volumePrices = volumePrices,
        imageUrl = imageUrl,
        isEssential = isEssential,
        minStock = if (minStockText.isBlank()) null else minStockText.trim().toDoubleSafe()
            ?.takeIf { it > 0.0 } ?: sourceProduct.minStock
    )
}
