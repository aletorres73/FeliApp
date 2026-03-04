package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteOrder
import com.feliapp.domain.entities.Page
import com.google.firebase.firestore.DocumentSnapshot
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
        private const val PAGE_SIZE = 20
    }

    private val db = firebaseService.getFirebaseService()

    suspend fun updateOrder(orderId: Int, order: RemoteOrder): Boolean {
        return try {
            val snap = db.collection(COLLECTION_ORDERS)
                .whereEqualTo("id", orderId)
                .get()
                .await()

            if (snap.isEmpty) {
                Log.e("Firestore", "update order: no existe orden con id $orderId")
                false
            } else {
                db.collection(COLLECTION_ORDERS)
                    .document(snap.first().reference.id)
                    .set(order)
                    .await()
                Log.i("Firestore", "update order success")
                true
            }
        } catch (e: Exception) {
            Log.e("Firestore", "update order: $e")
            false
        }

    }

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

    private var lastDocument: DocumentSnapshot? = null

    suspend fun loadNextPage(): Page<RemoteOrder> {

        var query = db.collection(COLLECTION_ORDERS)
            .orderBy("id", Query.Direction.DESCENDING)
            .limit(PAGE_SIZE.toLong())

        lastDocument?.let {
            query = query.startAfter(it)
        }

        val snapshot = query.get().await()

        val orders = snapshot.documents.mapNotNull { doc ->
            try {
                doc.toObject(RemoteOrder::class.java)
            } catch (e: Exception) {
                Log.e("Firestore", "Error en ${doc.id}", e)
                null
            }
        }

        lastDocument = snapshot.documents.lastOrNull()

        val hasMore = snapshot.size() == PAGE_SIZE

        return Page(
            items = orders,
            hasMore = hasMore
        )
    }

    fun resetPagination() {
        lastDocument = null
    }

}