package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteOrder
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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


    fun observeOrders(): Flow<List<RemoteOrder>> = callbackFlow {
        val listener = db.collection(COLLECTION_ORDERS)
            .orderBy("id", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val orders = mutableListOf<RemoteOrder>()

                snapshot?.documents?.forEach { doc ->
                    try {
                        val order = doc.toObject(RemoteOrder::class.java)
                        if (order != null) {
                            orders.add(order)
                        }
                    } catch (e: Exception) {
                        Log.e(
                            "Firestore",
                            "Error deserializando docId=${doc.id}, data=${doc.data}",
                            e
                        )
                    }
                }

                trySend(orders)
            }

        awaitClose { listener.remove() }
    }
}