package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteOrder
import com.feliapp.data.remote.toDomain
import com.feliapp.domain.entities.Page
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderQueryConfig
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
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
        const val COLLECTION_TRANSACTIONS = "customers_transactions"
        const val COLLECTION_CUSTOMERS = "customers"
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

    suspend fun commitOrderWithTransaction(
        order: RemoteOrder,
        transaction: CustomerTransaction?
    ): Boolean {
        return try {
            val batch = db.batch()

            // Referencia para la nueva orden (generamos ID automático)
            val orderRef = db.collection(COLLECTION_ORDERS).document()
            batch.set(orderRef, order)

            // Si hay transacción de cliente, la agregamos al mismo batch
            transaction?.let {
                val transRef = db.collection(COLLECTION_TRANSACTIONS).document()
                batch.set(transRef, it.copy(orderId = orderRef.id))

                // TAMBIÉN actualizamos el saldo en el perfil del cliente
                val customerRef = db.collection("customers").document(it.clientId)
                batch.update(
                    customerRef,
                    "currentBalance",
                    FieldValue.increment(it.amount.toDouble())
                )
            }

            batch.commit().await()
            true
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Order Servixe --- Error en commit con transacción", e)
            false
        }
    }

    suspend fun payOrderWithTransaction(
        order: RemoteOrder,
        transaction: CustomerTransaction?
    ): Boolean {
        return try {
            val batch = db.batch()

            // 1. Actualizar la Orden
            val orderRef = db.collection(COLLECTION_ORDERS).document(order.docId)
            batch.set(orderRef, order, SetOptions.merge())

            // 2. Si hay transacción (cliente real)
            transaction?.let {
                // Registrar el movimiento
                val transRef = db.collection(COLLECTION_TRANSACTIONS).document()
                batch.set(transRef, it)

                // RESTAR del saldo del cliente (usamos increment con valor negativo)
                val customerRef = db.collection(COLLECTION_CUSTOMERS).document(it.clientId)
                batch.update(
                    customerRef,
                    "currentBalance",
                    FieldValue.increment(it.amount.toDouble())
                )
            }

            batch.commit().await()
            true
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Error al procesar pago de orden", e)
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

    suspend fun loadNextPage(config: OrderQueryConfig, isFirstPage: Boolean): Page<OrderModel> {
        if (isFirstPage) lastDocument = null // Reset de paginación si es nueva búsqueda
        Log.i("FeliAppOnly", "OrderService --- loadNextPage: $config")

        // 1. Base de la consulta
        var query: Query = db.collection(COLLECTION_ORDERS)

        // 2. Filtros Opcionales Dinámicos
        config.payStatus?.let {
            query = query.whereEqualTo("payStatus", it)
        }

        config.clientId?.let {
            query = query.whereEqualTo("client", it)
        }

        config.dateRange?.let { (start, end) ->
            query = query.whereGreaterThanOrEqualTo("createdAt", start)
                .whereLessThanOrEqualTo("createdAt", end)
        }

        // 3. Orden y Paginación
        // IMPORTANTE: Si filtras por rango de fecha, el primer orderBy debe ser "createdAt"
        query = if (config.dateRange != null) {
            query.orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            query.orderBy("id", Query.Direction.DESCENDING)
        }

        query = query.limit(PAGE_SIZE.toLong())

        // 4. Continuar paginación
        lastDocument?.let {
            query = query.startAfter(it)
        }

        // 5. Ejecución con .await()
        return try {
            val snapshot = query.get().await()
            val orders = snapshot.documents.mapNotNull { it.toDomain() }

            lastDocument = snapshot.documents.lastOrNull()
            val hasMore = snapshot.size() == PAGE_SIZE

            Page(items = orders, hasMore = hasMore)
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Error en loadNextPage", e)
            Page(items = emptyList(), hasMore = false)
        }
    }

    fun resetPagination() {
        lastDocument = null
    }
}

fun DocumentSnapshot.toDomain(): OrderModel {
    val remote = toObject(RemoteOrder::class.java) ?: return OrderModel()
    return remote.toDomain().copy(docId = id)
}
