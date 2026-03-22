package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteProduct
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

        val OBJECT_PRODUCT = RemoteProduct::class.java
    }

    private val db = firebaseService.getFirebaseService()

    suspend fun getCollection(): List<RemoteProduct> {
        return try {
            val data = db
                .collection(COLLECTION_PRODUCTS)
                .get()
                .await()
                .documents
                .mapNotNull { documentSnapshot ->
                    documentSnapshot.toObject(OBJECT_PRODUCT)
                }
            Log.i("Firestore", "Data from firestore: $data")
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
                Log.e("Firestore", "addProduct: Ya existe un producto con id ${product.id}")
                AddProductResult.AlreadyExists
            } else {
                docRef.set(product).await()
                Log.i("Firestore", "addProduct success")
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
            Log.i("Firestore", "deleteProduct successes")
            true
        } catch (e: Exception) {
            Log.e("Firestore", "delete product: $e")
            false
        }
    }

    suspend fun findProduct(query: String, field: String): List<RemoteProduct> {
        return try {
            Log.i("Firestore", "query: $query, field: $field")
            val data = db
                .collection(COLLECTION_PRODUCTS)
                .whereIn(field, listOf(query))
                .get()
                .await()
                .documents
                .mapNotNull { documentSnapshot ->
                    documentSnapshot.toObject(OBJECT_PRODUCT)
                }
            Log.i("Firestore", "Data from firestore: $data")
            data

        } catch (e: Exception) {
            Log.e("Firestore", "firestore getCollections: ", e)
            emptyList()
        }

    }

    suspend fun updateItem(toDomain: RemoteProduct): Boolean {
        return try {
            Log.i("FeliAppOnly", "Firestore --- update item: $toDomain")
            if (toDomain.id == null)
                return false
            db.collection(COLLECTION_PRODUCTS)
                .document(toDomain.id.toString())
                .set(toDomain)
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

                val products = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(RemoteProduct::class.java)?.copy(
                        id = doc.id
                    )
                } ?: emptyList()

                trySend(products)
                Log.i("Firestore", "observeProducts: $products")
            }

        awaitClose { listener.remove() }
    }

}