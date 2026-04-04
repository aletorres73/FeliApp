package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteOrder
import com.feliapp.data.remote.toDomain
import com.feliapp.domain.entities.Page
import com.feliapp.domain.model.order.OrderFilter
import com.feliapp.domain.model.order.OrderModel
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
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

    suspend fun updateOrder(docId: String, order: RemoteOrder): Boolean {
        return try {
                db.collection(COLLECTION_ORDERS)
                    .document(docId)
                    .set(order, SetOptions.merge())
                    .await()
            Log.i("FeliAppOnly", "OrderService --- update order success")
                true
//            }
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "OrderService --- update order: $e")
            false
        }

    }

    suspend fun commitOrder(order: RemoteOrder): Boolean {
        return try {
            db.collection(COLLECTION_ORDERS)
                .document()
                .set(order)
                .await()
            Log.i("FeliAppOnly", "Order Service --- commit order success")
            true

        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Order Service ---  commit order: $e")
            false
        }
    }


    fun observeOrders(): Flow<List<OrderModel>> = callbackFlow {
        val listener = db.collection(COLLECTION_ORDERS)
            .orderBy("id", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val orders = mutableListOf<OrderModel>()

                snapshot?.documents?.forEach { doc ->
                    try {
                        val order = doc.toDomain()
                        orders.add(order)
                    } catch (e: Exception) {
                        Log.e(
                            "FeliAppOnly",
                            "OrderService --- Error deserializando docId=${doc.id}, data=${doc.data}",
                            e
                        )
                    }
                }

                trySend(orders)
            }

        awaitClose { listener.remove() }
    }

    private var lastDocument: DocumentSnapshot? = null

    suspend fun loadNextPage(filter: OrderFilter): Page<OrderModel> {
        Log.i("FeliAppOnly", "OrderService --- loadNextPage filter: $filter")

        var query = db.collection(COLLECTION_ORDERS)
            .whereEqualTo(filter.field, filter.value)
            .orderBy("id", Query.Direction.DESCENDING)
            .limit(PAGE_SIZE.toLong())
        Log.i("FeliAppOnly", "OrderService --- query: ${query.get()}")

        lastDocument?.let {
            query = query.startAfter(it)
        }

        val snapshot = query.get().await()

        val orders = snapshot.documents.mapNotNull { doc ->
            try {
                doc.toDomain()
            } catch (e: Exception) {
                Log.e("FeliAppOnly", "OrderService --- Error en ${doc.id}", e)
                null
            }
        }

        lastDocument = snapshot.documents.lastOrNull()

        val hasMore = snapshot.size() == PAGE_SIZE
        Log.i("FeliAppOnly", "OrderService --- orders: $orders")
        Log.i("FeliAppOnly", "OrderService --- hasMore: $hasMore")

        return Page(
            items = orders,
            hasMore = hasMore
        )
    }

    fun resetPagination() {
        lastDocument = null
    }

}

fun DocumentSnapshot.toDomain(): OrderModel {
    val remote = toObject(RemoteOrder::class.java) ?: return OrderModel()
    return remote.toDomain().copy(docId = id)
}
