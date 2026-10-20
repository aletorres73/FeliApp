package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteOrder
import com.feliapp.domain.entities.Page
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.customers.TransactionType
import com.feliapp.domain.model.order.AppliedPromotion
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderItemPricing
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderPricingSummary
import com.feliapp.domain.model.order.OrderQueryConfig
import com.feliapp.domain.model.order.OrderRounding
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.model.order.PromotionComponent
import com.feliapp.domain.model.order.PromotionSnapshot
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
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
        const val COLLECTION_TRANSACTIONS = "customers_transactions"
        const val COLLECTION_CUSTOMERS = "customers"
        private const val PAGE_SIZE = 20
    }

    private val db = firebaseService.getFirebaseService()

    suspend fun updateOrder(docId: String, order: RemoteOrder): Boolean {
        return try {
            db.collection(COLLECTION_ORDERS)
                .document(docId)
                .update(
                    mapOf(
                        "status" to order.status.name,
                        "payStatus" to order.payStatus.name,
                        "payed" to order.payed,
                        "paymentMethod" to order.paymentMethod
                    )
                )
                .await()
            true
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "OrderService --- update order failed", e)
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
                batch.set(transRef, it.toFirestoreData(orderId = orderRef.id))

                // TAMBIÉN actualizamos el saldo en el perfil del cliente
                if (it.clientId != null) {
                    val customerRef = db.collection(COLLECTION_CUSTOMERS).document(it.clientId)
                    batch.update(
                        customerRef,
                        "currentBalance",
                        FieldValue.increment(it.debt ?: 0.0)
                    )
                }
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
        amountPaid: Double,
        transaction: CustomerTransaction?
    ): Boolean {
        if (order.docId.isBlank() || amountPaid <= 0.0) return false

        return try {
            val orderRef = db.collection(COLLECTION_ORDERS).document(order.docId)
            val customerRef = transaction?.clientId?.let {
                db.collection(COLLECTION_CUSTOMERS).document(it)
            }
            val transactionRef = transaction?.let {
                db.collection(COLLECTION_TRANSACTIONS).document()
            }

            db.runTransaction { firestoreTransaction ->
                val orderSnapshot = firestoreTransaction.get(orderRef)
                if (!orderSnapshot.exists()) {
                    throw IllegalStateException("Order ${order.docId} does not exist")
                }

                val customerSnapshot = customerRef?.let { ref ->
                    firestoreTransaction.get(ref).also {
                        if (!it.exists()) {
                            throw IllegalStateException("Customer ${transaction?.clientId} does not exist")
                        }
                    }
                }
                val currentPayed = (orderSnapshot.get("payed") as? Number)?.toDouble() ?: 0.0
                val currentTotal =
                    (orderSnapshot.get("total") as? Number)?.toDouble() ?: order.total
                val remaining = (currentTotal - currentPayed).coerceAtLeast(0.0)
                if (amountPaid > remaining) {
                    throw IllegalArgumentException("Payment exceeds the remaining order balance")
                }

                val newPayed = currentPayed + amountPaid
                firestoreTransaction.update(
                    orderRef,
                    mapOf(
                        "payed" to newPayed,
                        "payStatus" to if (newPayed >= currentTotal) {
                            OrderPayStatus.PAID.name
                        } else {
                            OrderPayStatus.PENDING.name
                        },
                        "paymentMethod" to order.paymentMethod
                    )
                )

                if (transaction != null && transactionRef != null) {
                    val balanceAfter = customerSnapshot?.let {
                        ((it.get("currentBalance") as? Number)?.toDouble() ?: 0.0) - amountPaid
                    }
                    if (customerRef != null) {
                        firestoreTransaction.update(
                            customerRef,
                            "currentBalance",
                            FieldValue.increment(-amountPaid)
                        )
                    }
                    firestoreTransaction.set(
                        transactionRef,
                        transaction.copy(
                            amount = amountPaid,
                            balanceAfter = balanceAfter
                        ).toFirestoreData(orderId = order.docId)
                    )
                }
                true
            }.await()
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
                        Log.e("FeliAppOnly", "OrderService --- Error deserializing order", e)
                    }
                }

                trySend(orders)
            }

        awaitClose { listener.remove() }
    }

    private var lastDocument: DocumentSnapshot? = null

    suspend fun loadNextPage(config: OrderQueryConfig, isFirstPage: Boolean): Page<OrderModel> {
        if (isFirstPage) lastDocument = null // Reset de paginación si es nueva búsqueda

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
    return try {
        val data = data ?: return OrderModel()

        // 1. Montos básicos con Safe Cast (Evita fallos entre Double/Long de Firestore)
        val totalAmount = (data["total"] as? Number)?.toDouble() ?: 0.0
        val payedAmount = (data["payed"] as? Number)?.toDouble() ?: 0.0

        // 2. Normalización de paymentMethod (Manejo de Legacy Data)
        val rawPayment = data["paymentMethod"]
        val normalizedPayments: List<PaymentMethod>? = when (rawPayment) {
            is String -> listOf(
                PaymentMethod(
                    type = stringToPaymentType(rawPayment),
                    amount = payedAmount
                )
            )

            is List<*> -> rawPayment.mapNotNull { item ->
                val map = item as? Map<*, *>
                if (map != null) {
                    PaymentMethod(
                        type = stringToPaymentType(map["type"] as? String),
                        amount = (map["amount"] as? Number)?.toDouble() ?: 0.0
                    )
                } else null
            }

            else -> null
        }

        // 3. Mapeo de Items (Productos de la orden)
        val rawItems = data["items"] as? List<*>
        val itemsList = rawItems?.mapNotNull {
            mapToOrderItem(it as? Map<*, *>)
        } ?: emptyList()

        // 4. Construcción del modelo final alineado con OrderModel
        OrderModel(
            docId = id,
            id = (data["id"] as? Number)?.toInt() ?: 0,
            status = stringToOrderStatus(data["status"] as? String),
            payStatus = stringToOrderPayStatus(data["payStatus"] as? String),
            items = itemsList,
            total = totalAmount,
            payed = payedAmount,
            createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            confirmedAt = (data["confirmedAt"] as? Number)?.toLong(),
            cancelledAt = (data["cancelledAt"] as? Number)?.toLong(),
            client = data["client"] as? String,
            comments = data["comments"] as? String,
            customerPayment = (data["customerPayment"] as? Number)?.toDouble() ?: 0.0,
            paymentMethod = normalizedPayments,
            discount = (data["discount"] as? Number)?.toDouble() ?: 0.0,
            promotionIds = (data["promotionIds"] as? List<*>)?.mapNotNull { it as? String },
            promotionDiscount = (data["promotionDiscount"] as? Number)?.toDouble(),
            promotionSnapshot = (data["promotionSnapshot"] as? List<*>)
                ?.mapNotNull { mapToPromotionSnapshot(it as? Map<*, *>) },
            appliedPromotions = (data["appliedPromotions"] as? List<*>)
                ?.mapNotNull { mapToAppliedPromotion(it as? Map<*, *>) },
            pricing = mapToOrderPricingSummary(data["pricing"] as? Map<*, *>)
        )

    } catch (e: Exception) {
        Log.e("FeliAppOnly", "Error al deserializar orden", e)
        OrderModel(docId = id) // Retornamos modelo base resiliente
    }
}

private fun stringToPaymentType(type: String?): PaymentType {
    return try {
        if (type == null) PaymentType.CASH
        else PaymentType.valueOf(type.uppercase())
    } catch (e: Exception) {
        PaymentType.CASH // Fallback seguro para Feli App
    }
}

private fun stringToOrderStatus(status: String?): OrderStatus {
    return try {
        if (status == null) OrderStatus.DRAFT
        else OrderStatus.valueOf(status.uppercase())
    } catch (e: Exception) {
        OrderStatus.DRAFT
    }
}

private fun stringToOrderPayStatus(payStatus: String?): OrderPayStatus {
    return try {
        if (payStatus == null) OrderPayStatus.PENDING
        else OrderPayStatus.valueOf(payStatus.uppercase())
    } catch (e: Exception) {
        OrderPayStatus.PENDING
    }
}

private fun mapToOrderItem(data: Map<*, *>?): OrderItem {
    if (data == null) return OrderItem()

    return OrderItem(
        productId = data["productId"] as? String ?: "",
        barcode = data["barcode"] as? String ?: "",
        branch = data["branch"] as? String ?: "MAIN",
        article = data["article"] as? String ?: "Producto desconocido",
        unitPrice = (data["unitPrice"] as? Number)?.toDouble() ?: 0.0,
        quantity = (data["quantity"] as? Number)?.toFloat() ?: 0f,
        subtotal = (data["subtotal"] as? Number)?.toDouble() ?: 0.0,
        originalPrice = (data["originalPrice"] as? Number)?.toDouble(),
        promotionId = data["promotionId"] as? String,
        promotionName = data["promotionName"] as? String,
        promotionDiscount = (data["promotionDiscount"] as? Number)?.toDouble(),
        pricing = mapToOrderItemPricing(data["pricing"] as? Map<*, *>)
    )
}

private fun mapToOrderItemPricing(data: Map<*, *>?): OrderItemPricing? = data?.let {
    OrderItemPricing(
        baseUnitPrice = (it["baseUnitPrice"] as? Number)?.toDouble() ?: 0.0,
        volumeUnitPrice = (it["volumeUnitPrice"] as? Number)?.toDouble() ?: 0.0,
        finalUnitPrice = (it["finalUnitPrice"] as? Number)?.toDouble() ?: 0.0,
        quantity = (it["quantity"] as? Number)?.toDouble() ?: 0.0,
        baseSubtotal = (it["baseSubtotal"] as? Number)?.toDouble() ?: 0.0,
        volumeDiscount = (it["volumeDiscount"] as? Number)?.toDouble() ?: 0.0,
        promotionDiscount = (it["promotionDiscount"] as? Number)?.toDouble() ?: 0.0,
        finalSubtotal = (it["finalSubtotal"] as? Number)?.toDouble() ?: 0.0
    )
}

private fun mapToPromotionSnapshot(data: Map<*, *>?): PromotionSnapshot? = data?.let {
    PromotionSnapshot(
        id = it["id"] as? String ?: "",
        name = it["name"] as? String ?: "",
        type = it["type"] as? String ?: ""
    )
}

private fun mapToAppliedPromotion(data: Map<*, *>?): AppliedPromotion? = data?.let {
    val components = (it["components"] as? List<*>)?.mapNotNull { component ->
        val componentData = component as? Map<*, *> ?: return@mapNotNull null
        PromotionComponent(
            productId = componentData["productId"] as? String ?: "",
            quantity = (componentData["quantity"] as? Number)?.toDouble() ?: 0.0,
            unitPrice = (componentData["unitPrice"] as? Number)?.toDouble() ?: 0.0
        )
    }
    AppliedPromotion(
        id = it["id"] as? String ?: "",
        name = it["name"] as? String ?: "",
        type = it["type"] as? String ?: "",
        discount = (it["discount"] as? Number)?.toDouble() ?: 0.0,
        comboUses = (it["comboUses"] as? Number)?.toInt(),
        components = components
    )
}

private fun mapToOrderPricingSummary(data: Map<*, *>?): OrderPricingSummary? = data?.let {
    val roundingData = it["rounding"] as? Map<*, *>
    OrderPricingSummary(
        grossSubtotal = (it["grossSubtotal"] as? Number)?.toDouble() ?: 0.0,
        volumeDiscount = (it["volumeDiscount"] as? Number)?.toDouble() ?: 0.0,
        promotionDiscount = (it["promotionDiscount"] as? Number)?.toDouble() ?: 0.0,
        manualDiscount = (it["manualDiscount"] as? Number)?.toDouble() ?: 0.0,
        totalBeforeRounding = (it["totalBeforeRounding"] as? Number)?.toDouble() ?: 0.0,
        rounding = roundingData?.let { rounding ->
            OrderRounding(
                mode = rounding["mode"] as? String ?: "NEAREST_10",
                beforeRounding = (rounding["beforeRounding"] as? Number)?.toDouble() ?: 0.0,
                adjustment = (rounding["adjustment"] as? Number)?.toDouble() ?: 0.0,
                finalTotal = (rounding["finalTotal"] as? Number)?.toDouble() ?: 0.0
            )
        } ?: OrderRounding(),
        total = (it["total"] as? Number)?.toDouble() ?: 0.0
    )
}

private fun CustomerTransaction.toFirestoreData(orderId: String): Map<String, Any> {
    val data = mutableMapOf<String, Any>(
        "orderId" to orderId,
        "amount" to amount,
        "type" to type.name,
        "createdAt" to createdAt,
        "note" to note
    )
    clientId?.let { data["clientId"] = it }
    paymentMethod?.let { data["paymentMethod"] = it }
    when (type) {
        TransactionType.SALE -> debt?.let { data["debt"] = it }
        TransactionType.PAY -> balanceAfter?.let { data["balanceAfter"] = it }
        TransactionType.EXIT -> Unit
    }
    return data
}
