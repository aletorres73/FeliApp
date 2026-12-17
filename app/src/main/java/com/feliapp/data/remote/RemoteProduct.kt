package com.feliapp.data.remote

import com.feliapp.domain.model.product.ComboComponent
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.VolumePrice
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.PropertyName
import java.util.Date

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
    var weight: Float? = null,

    @get:PropertyName("volumePrices")
    @set:PropertyName("volumePrices")
    var volumePrices: List<VolumePrice>? = null,

    @get:PropertyName("isCombo")
    @set:PropertyName("isCombo")
    var isCombo: Boolean? = null,

    @get:PropertyName("comboComponents")
    @set:PropertyName("comboComponents")
    var comboComponents: List<ComboComponent>? = null,

    @get:PropertyName("vencimiento")
    @set:PropertyName("vencimiento")
    var expirationDate: Long? = null,

    @get:PropertyName("ultimaVentaAt")
    @set:PropertyName("ultimaVentaAt")
    var lastSoldAt: Long? = null,

    @get:PropertyName("unitsPerBulk")
    @set:PropertyName("unitsPerBulk")
    var unitsPerBulk: Int? = null,

    @get:PropertyName("bulkCost")
    @set:PropertyName("bulkCost")
    var bulkCost: Double? = null,

    @get:PropertyName("lastSupplierId")
    @set:PropertyName("lastSupplierId")
    var lastSupplierId: String? = null,

    @get:PropertyName("previousCost")
    @set:PropertyName("previousCost")
    var previousCost: Double? = null,

    @get:PropertyName("suggestedPrice")
    @set:PropertyName("suggestedPrice")
    var suggestedPrice: Double? = null,

    @get:PropertyName("pricingReviewPending")
    @set:PropertyName("pricingReviewPending")
    var pricingReviewPending: Boolean? = null,

    @get:PropertyName("costUpdatedAt")
    @set:PropertyName("costUpdatedAt")
    var costUpdatedAt: Long? = null,

    @get:PropertyName("isParent")
    @set:PropertyName("isParent")
    var isParent: Boolean? = null,

    @get:PropertyName("parentId")
    @set:PropertyName("parentId")
    var parentId: String? = null,

    @get:PropertyName("stockLinked")
    @set:PropertyName("stockLinked")
    var stockLinked: Boolean? = null,

    @get:PropertyName("conversionFactor")
    @set:PropertyName("conversionFactor")
    var conversionFactor: Double? = null,

    @get:PropertyName("imageUrl")
    @set:PropertyName("imageUrl")
    var imageUrl: String? = null,

    @get:PropertyName("isEssential")
    @set:PropertyName("isEssential")
    var isEssential: Boolean? = null,

    @get:PropertyName("minStock")
    @set:PropertyName("minStock")
    var minStock: Double? = null
)


fun DocumentSnapshot.toRemoteProduct(): RemoteProduct {
    val volumePrices = (get("volumePrices") as? List<*>)?.mapNotNull { value ->
        val fields = value as? Map<*, *> ?: return@mapNotNull null
        VolumePrice(
            fromQuantity = fields["fromQuantity"].asFirestoreText().orEmpty(),
            specialPrice = fields["specialPrice"].asFirestoreText().orEmpty(),
            gains = fields["gains"].asFirestoreText().orEmpty()
        )
    }
    val comboComponents = (get("comboComponents") as? List<*>)?.mapNotNull { value ->
        val fields = value as? Map<*, *> ?: return@mapNotNull null
        ComboComponent(
            productId = fields["productId"].asFirestoreText().orEmpty(),
            quantity = fields["quantity"].asFirestoreLong()?.toInt() ?: 1,
            priceCombo = fields["priceCombo"].asFirestoreDouble() ?: 0.0
        )
    }

    return RemoteProduct(
        id = get("id").asFirestoreText() ?: id,
        branch = get("marca").asFirestoreText(),
        article = get("articulo").asFirestoreText(),
        cost = get("costo").asFirestoreFloat() ?: get("cost").asFirestoreFloat(),
        gains = get("ganancia").asFirestoreFloat(),
        price = get("precio").asFirestoreFloat(),
        stock = get("stock").asFirestoreLong()?.toInt(),
        active = get("activo") as? Boolean,
        saleWeight = get("ventaPorPeso") as? Boolean,
        quantitySold = get("cantidadVendida").asFirestoreLong()?.toInt(),
        weightSold = get("pesoVendido").asFirestoreFloat(),
        createdAt = get("createdAt").asFirestoreLong(),
        updatedAt = get("updatedAt").asFirestoreLong(),
        weight = get("peso").asFirestoreFloat(),
        volumePrices = volumePrices,
        isCombo = get("isCombo") as? Boolean,
        comboComponents = comboComponents,
        expirationDate = get("vencimiento").asFirestoreLong(),
        lastSoldAt = get("ultimaVentaAt").asFirestoreLong(),
        unitsPerBulk = get("unitsPerBulk").asFirestoreLong()?.toInt(),
        bulkCost = get("bulkCost").asFirestoreDouble(),
        lastSupplierId = get("lastSupplierId").asFirestoreText(),
        previousCost = get("previousCost").asFirestoreDouble(),
        suggestedPrice = get("suggestedPrice").asFirestoreDouble(),
        pricingReviewPending = get("pricingReviewPending") as? Boolean,
        costUpdatedAt = get("costUpdatedAt").asFirestoreLong(),
        isParent = get("isParent") as? Boolean,
        parentId = get("parentId").asFirestoreText(),
        stockLinked = get("stockLinked") as? Boolean,
        conversionFactor = get("conversionFactor").asFirestoreDouble(),
        imageUrl = get("imageUrl").asFirestoreText(),
        isEssential = get("isEssential") as? Boolean,
        minStock = get("minStock").asFirestoreDouble()?.takeIf { it > 0.0 }
    )
}

private fun Any?.asFirestoreText(): String? = when (this) {
    is String -> this
    is Number -> toString()
    else -> null
}

private fun Any?.asFirestoreFloat(): Float? = when (this) {
    is Number -> toFloat()
    is String -> toFloatOrNull()
    else -> null
}

private fun Any?.asFirestoreDouble(): Double? = when (this) {
    is Number -> toDouble()
    is String -> toDoubleOrNull()
    else -> null
}

private fun Any?.asFirestoreLong(): Long? = when (this) {
    is Number -> toLong()
    is String -> toLongOrNull()
    is Timestamp -> toDate().time
    is Date -> time
    else -> null
}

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
    weightSold = weightSold ?: 0f,
    volumePrices = volumePrices.orEmpty(),
    isCombo = isCombo ?: false,
    comboComponents = comboComponents.orEmpty(),
    expirationDate = expirationDate,
    lastSoldAt = lastSoldAt,
    unitsPerBulk = unitsPerBulk,
    bulkCost = bulkCost,
    lastSupplierId = lastSupplierId,
    previousCost = previousCost,
    suggestedPrice = suggestedPrice,
    pricingReviewPending = pricingReviewPending ?: false,
    costUpdatedAt = costUpdatedAt,
    isParent = isParent ?: false,
    parentId = parentId,
    stockLinked = stockLinked ?: false,
    conversionFactor = conversionFactor,
    imageUrl = imageUrl,
    isEssential = isEssential ?: false,
    minStock = minStock?.takeIf { it > 0.0 }
)


