package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteProduct
import com.feliapp.data.remote.toDomain
import com.feliapp.data.remote.toRemoteProduct
import com.feliapp.domain.model.product.AddProductResult
import com.feliapp.domain.model.product.Product
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductService @Inject constructor(firebaseService: FirebaseService) {
    companion object {
        const val COLLECTION_PRODUCTS = "products"

    }

    private val db = firebaseService.getFirebaseService()


    suspend fun getCollection(): List<RemoteProduct> {
        return try {
            val data = db
                .collection(COLLECTION_PRODUCTS)
                .get()
                .await()
                .documents
                .map { documentSnapshot -> documentSnapshot.toRemoteProduct() }
            data
        } catch (e: Exception) {
            Log.e("Firestore", "firestore getCollections: ", e)
            emptyList()
        }
    }

    suspend fun addProduct(product: RemoteProduct): AddProductResult {
        return try {
            val productId = requireNotNull(product.id).trim().takeIf { it.isNotEmpty() }
                ?: throw IllegalArgumentException("El producto no tiene un ID valido")
            val productRef = db.collection(COLLECTION_PRODUCTS).document(productId)
            val parentId = product.parentId?.trim()?.takeIf(String::isNotEmpty)

            db.runTransaction { transaction ->
                if (transaction.get(productRef).exists()) {
                    AddProductResult.AlreadyExists
                } else {
                    check(parentId != productId) { "Un producto no puede ser su propio padre" }
                    check(product.isParent != true || parentId == null) {
                        "Un producto padre no puede tener otro padre"
                    }
                    check(
                        product.stockLinked != true ||
                                (parentId != null && (product.conversionFactor ?: 0.0) > 0.0)
                    ) { "El stock vinculado requiere un padre y un factor de conversion positivo" }

                    val parentRef =
                        parentId?.let { db.collection(COLLECTION_PRODUCTS).document(it) }
                    val parentProduct = parentRef?.let { reference ->
                        val snapshot = transaction.get(reference)
                        check(snapshot.exists()) { "El producto padre $parentId no existe" }
                        snapshot.toRemoteProduct().toDomain()
                    }
                    check(parentProduct?.parentId.isNullOrBlank()) {
                        "No se permiten grupos jerarquicos anidados"
                    }

                    val now = System.currentTimeMillis()
                    val productToCreate = if (parentProduct != null) {
                        product.copy(
                            price = parentProduct.price,
                            cost = parentProduct.cost,
                            gains = parentProduct.gains,
                            isParent = false,
                            parentId = parentId,
                            updatedAt = now
                        )
                    } else {
                        product.copy(parentId = parentId, updatedAt = now)
                    }

                    if (parentRef != null) {
                        transaction.update(parentRef, mapOf("isParent" to true, "updatedAt" to now))
                    }
                    transaction.set(productRef, productToCreate)
                    AddProductResult.Success
                }
            }.await()
        } catch (e: Exception) {
            Log.e("Firestore", "addProduct error", e)
            AddProductResult.Error(e)
        }
    }

    suspend fun deleteProduct(productId: String): Boolean {
        return try {
            val products = db.collection(COLLECTION_PRODUCTS)
            val productRef = products.document(productId)
            val startingSnapshot = productRef.get().await()
            if (!startingSnapshot.exists()) return false
            val startingUpdatedAt = startingSnapshot.get("updatedAt")
            val childRefs = products.whereEqualTo("parentId", productId)
                .get()
                .await()
                .documents
                .map { it.reference }
            db.runTransaction { transaction ->
                val product = transaction.get(productRef)
                check(product.get("updatedAt") == startingUpdatedAt) {
                    "El producto cambio mientras se intentaba eliminarlo"
                }
                val children = childRefs.map { transaction.get(it) }
                if (children.any { it.exists() }) return@runTransaction false
                transaction.delete(productRef)
                true
            }.await()
        } catch (e: Exception) {
            Log.e("Firestore", "delete product failed", e)
            false
        }
    }

    suspend fun assignProductsToGroup(parentId: String, productIds: List<String>): Boolean {
        return try {
            val normalizedParentId = parentId.trim().takeIf(String::isNotEmpty)
                ?: throw IllegalArgumentException("El producto padre no tiene un ID valido")
            val childIds = productIds.map(String::trim).filter(String::isNotEmpty).distinct()
                .filterNot { it == normalizedParentId }
            require(childIds.size <= 499) { "Un grupo no puede asignar mas de 499 productos a la vez" }

            val products = db.collection(COLLECTION_PRODUCTS)
            val parentRef = products.document(normalizedParentId)
            val childRefs = childIds.map { products.document(it) }

            db.runTransaction { transaction ->
                val parentSnapshot = transaction.get(parentRef)
                check(parentSnapshot.exists()) { "El producto padre seleccionado no existe" }
                check(parentSnapshot.getString("parentId").isNullOrBlank()) {
                    "No se permiten grupos jerarquicos anidados"
                }
                val childrenSnapshots = childRefs.map { transaction.get(it) }
                check(childrenSnapshots.all { it.exists() }) { "Uno o mas productos seleccionados ya no existen" }
                check(childrenSnapshots.none { it.getBoolean("isParent") == true }) {
                    "Disuelve los grupos seleccionados antes de asignarlos a otro grupo"
                }

                val now = System.currentTimeMillis()
                transaction.update(parentRef, mapOf("isParent" to true, "updatedAt" to now))
                childrenSnapshots.forEach { child ->
                    transaction.update(
                        child.reference,
                        mapOf(
                            "parentId" to normalizedParentId,
                            "isParent" to false,
                            "precio" to parentSnapshot.get("precio"),
                            "costo" to parentSnapshot.get("costo"),
                            "ganancia" to parentSnapshot.get("ganancia"),
                            "updatedAt" to now
                        )
                    )
                }
                true
            }.await()
        } catch (e: Exception) {
            Log.e("Firestore", "assign products to group failed", e)
            false
        }
    }

    suspend fun destroyGroup(parentId: String): Boolean {
        return try {
            val normalizedParentId = parentId.trim().takeIf(String::isNotEmpty)
                ?: throw IllegalArgumentException("El producto padre no tiene un ID valido")
            val products = db.collection(COLLECTION_PRODUCTS)
            val parentRef = products.document(normalizedParentId)
            val startingSnapshot = parentRef.get().await()
            check(startingSnapshot.exists()) { "El producto padre no existe" }
            val startingUpdatedAt = startingSnapshot.get("updatedAt")
            val childRefs = products.whereEqualTo("parentId", normalizedParentId)
                .get()
                .await()
                .documents
                .map { it.reference }
            require(childRefs.size <= 499) { "El grupo excede el limite de productos para disolverlo" }

            db.runTransaction { transaction ->
                val parentSnapshot = transaction.get(parentRef)
                check(parentSnapshot.get("updatedAt") == startingUpdatedAt) {
                    "El grupo cambio mientras se intentaba disolverlo"
                }
                val children = childRefs.map { transaction.get(it) }

                val now = System.currentTimeMillis()
                transaction.update(parentRef, mapOf("isParent" to false, "updatedAt" to now))
                children
                    .filter { it.exists() && it.getString("parentId") == normalizedParentId }
                    .forEach { child ->
                        transaction.update(
                            child.reference,
                            mapOf(
                                "parentId" to null,
                                "stockLinked" to false,
                                "conversionFactor" to null,
                                "updatedAt" to now
                            )
                        )
                    }
                true
            }.await()
        } catch (e: Exception) {
            Log.e("Firestore", "destroy product group failed", e)
            false
        }
    }

    suspend fun findProduct(query: String, field: String): List<RemoteProduct> {
        return try {
            val data = db
                .collection(COLLECTION_PRODUCTS)
                .whereIn(field, listOf(query))
                .get()
                .await()
                .documents
                .map { documentSnapshot -> documentSnapshot.toRemoteProduct() }
            data

        } catch (e: Exception) {
            Log.e("Firestore", "firestore getCollections: ", e)
            emptyList()
        }

    }

    suspend fun updateItem(remoteProduct: RemoteProduct): Boolean {
        return try {
            val productId = requireNotNull(remoteProduct.id).takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("El producto no tiene un ID v?lido")
            val product = remoteProduct.toDomain()
                .copy(parentId = remoteProduct.parentId?.trim()?.takeIf(String::isNotEmpty))
            val productCollection = db.collection(COLLECTION_PRODUCTS)
            val productRef = productCollection.document(productId)
            val startingSnapshot = productRef.get().await()
            check(startingSnapshot.exists()) { "El producto $productId no existe" }
            val startingUpdatedAt = startingSnapshot.get("updatedAt")
            val childReferences = productCollection
                .whereEqualTo("parentId", productId)
                .get()
                .await()
                .documents
                .map { it.reference }

            db.runTransaction { transaction ->
                val currentSnapshot = transaction.get(productRef)
                check(currentSnapshot.exists()) { "El producto $productId no existe" }
                check(currentSnapshot.get("updatedAt") == startingUpdatedAt) {
                    "El producto cambio mientras se editaba; vuelve a cargarlo e intenta de nuevo"
                }
                val childrenSnapshots = childReferences.map { transaction.get(it) }

                val parentRef = product.parentId?.let { parentId ->
                    require(parentId != productId) { "Un producto no puede ser su propio padre" }
                    db.collection(COLLECTION_PRODUCTS).document(parentId)
                }
                val parentSnapshot = parentRef?.let { transaction.get(it) }
                val parentProduct = parentSnapshot?.let { snapshot ->
                    check(snapshot.exists()) { "El producto padre ${product.parentId} no existe" }
                    val parent = snapshot.toRemoteProduct().toDomain()
                    check(parent.parentId.isNullOrBlank()) { "No se permiten grupos jer?rquicos anidados" }
                    parent
                }

                check(!product.isParent || product.parentId == null) {
                    "Un producto padre no puede tener otro padre"
                }
                check(product.parentId == null || childrenSnapshots.none { it.exists() }) {
                    "Primero disuelve el grupo antes de asignar un padre a este producto"
                }
                check(
                    !product.stockLinked || (product.parentId != null && (product.conversionFactor
                        ?: 0.0) > 0.0)
                ) {
                    "El stock vinculado requiere un producto padre y un factor de conversi?n positivo"
                }

                val currentProduct = currentSnapshot.toRemoteProduct().toDomain()
                val now = System.currentTimeMillis()
                val productUpdates = mutableMapOf<String, Any?>(
                    "articulo" to product.article,
                    "marca" to product.branch,
                    "precio" to product.price,
                    "costo" to product.cost,
                    "ganancia" to product.gains,
                    "stock" to product.stock,
                    "peso" to product.weight,
                    "ventaPorPeso" to product.saleWeight,
                    "activo" to product.active,
                    "updatedAt" to now,
                    "vencimiento" to product.expirationDate,
                    "unitsPerBulk" to product.unitsPerBulk,
                    "bulkCost" to product.bulkCost,
                    "lastSupplierId" to product.lastSupplierId,
                    "isParent" to product.isParent,
                    "parentId" to product.parentId,
                    "stockLinked" to product.stockLinked,
                    "conversionFactor" to product.conversionFactor,
                    "isCombo" to product.isCombo,
                    "comboComponents" to product.comboComponents,
                    "volumePrices" to product.volumePrices,
                    "pricingReviewPending" to product.pricingReviewPending,
                    "imageUrl" to product.imageUrl
                )

                if (product.parentId != currentProduct.parentId && parentProduct != null) {
                    productUpdates["isParent"] = false
                    productUpdates["precio"] = parentProduct.price
                    productUpdates["costo"] = parentProduct.cost
                    productUpdates["ganancia"] = parentProduct.gains
                    transaction.update(parentRef, mapOf("isParent" to true, "updatedAt" to now))
                }

                transaction.update(productRef, productUpdates)

                if (currentProduct.isParent && !product.isParent) {
                    childrenSnapshots
                        .filter { it.exists() && it.id != productId }
                        .forEach { child ->
                            transaction.update(
                                child.reference,
                                mapOf(
                                    "parentId" to null,
                                    "stockLinked" to false,
                                    "conversionFactor" to null,
                                    "updatedAt" to now
                                )
                            )
                        }
                } else if (product.isParent) {
                    val childUpdates =
                        parentSynchronizationUpdates(currentProduct, product).toMutableMap()
                    if (childUpdates.isNotEmpty()) {
                        childUpdates["updatedAt"] = now
                        childrenSnapshots
                            .filter { it.exists() && it.id != productId }
                            .forEach { child -> transaction.update(child.reference, childUpdates) }
                    }
                }
                true
            }.await()
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Firestore --- update item failed", e)
            false
        }
    }

    private fun parentSynchronizationUpdates(
        current: Product,
        updated: Product
    ): Map<String, Any?> = buildMap {
        if (current.price != updated.price) put("precio", updated.price)
        if (current.cost != updated.cost) put("costo", updated.cost)
        if (current.active != updated.active) put("activo", updated.active)
        if (current.gains != updated.gains) put("ganancia", updated.gains)
        if (current.pricingReviewPending != updated.pricingReviewPending) {
            put("pricingReviewPending", updated.pricingReviewPending)
        }
        if (current.unitsPerBulk != updated.unitsPerBulk) put("unitsPerBulk", updated.unitsPerBulk)
        if (current.bulkCost != updated.bulkCost) put("bulkCost", updated.bulkCost)
        if (current.volumePrices != updated.volumePrices) put("volumePrices", updated.volumePrices)
    }

    fun observeProducts(): Flow<List<RemoteProduct>> = callbackFlow {
        val listener = db.collection(COLLECTION_PRODUCTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val products = try {
                    snapshot?.documents?.map { doc -> doc.toRemoteProduct().copy(id = doc.id) }
                        .orEmpty()
                } catch (e: Exception) {
                    close(e)
                    return@addSnapshotListener
                }

                trySend(products)
            }

        awaitClose { listener.remove() }
    }

}