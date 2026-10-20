package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteProduct
import com.feliapp.data.remote.toRemoteProduct
import com.feliapp.domain.model.product.AddProductResult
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
            val docRef = db.collection(COLLECTION_PRODUCTS)
                .document(product.id.toString())

            val documentSnapshot = docRef.get().await()

            if (documentSnapshot.exists()) {
                Log.e("Firestore", "addProduct: product already exists")
                AddProductResult.AlreadyExists
            } else {
                docRef.set(product).await()
                AddProductResult.Success
            }
        } catch (e: Exception) {
            Log.e("Firestore", "addProduct error: $e")
            AddProductResult.Error(e)
        }
    }

    suspend fun deleteProduct(productId: String): Boolean {
        return try {
            db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .delete()
                .await()
            true
        } catch (e: Exception) {
            Log.e("Firestore", "delete product: $e")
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

    suspend fun updateItem(toDomain: RemoteProduct): Boolean {
        return try {
            val productId = toDomain.id ?: return false
            val editableFields = mapOf<String, Any>(
                "articulo" to requireNotNull(toDomain.article),
                "marca" to requireNotNull(toDomain.branch),
                "precio" to requireNotNull(toDomain.price),
                "costo" to requireNotNull(toDomain.cost),
                "ganancia" to requireNotNull(toDomain.gains),
                "peso" to requireNotNull(toDomain.weight),
                "ventaPorPeso" to requireNotNull(toDomain.saleWeight),
                "activo" to requireNotNull(toDomain.active),
                "updatedAt" to System.currentTimeMillis()
            )
            db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .update(editableFields)
                .await()
            true
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Firestore --- update item: $e")
            false
        }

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