package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteOrder
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OrderService @Inject constructor(
    firebaseService: FirebaseService
) {
    companion object {
        const val COLLECTION_ORDERS = "orders"
    }

    private val db = firebaseService.getFirebaseService()

    suspend fun commitOrder(order: RemoteOrder): Boolean {
        return try {
            db.collection(COLLECTION_ORDERS)
                .document()
                .set(order)
                .await()
            Log.i("Firestore", "commit order success")
            true

        } catch (e: Exception) {
            Log.e("Firestore", "commit order: $e")
            false
        }
    }
}