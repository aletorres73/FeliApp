package com.feliapp.domain.service

import android.util.Log
import com.feliapp.data.remote.RemoteProduct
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

    suspend fun addProduct(product: RemoteProduct): Boolean {
        return try {
            db.collection(COLLECTION_PRODUCTS)
                .document(product.id.let { it.toString() })
                .set(product)
                .await()
            Log.i("Firestore", "addProduct successes")
            true
        } catch (e: Exception) {
            Log.e("Firestore", "add product: $e")
            false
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
}