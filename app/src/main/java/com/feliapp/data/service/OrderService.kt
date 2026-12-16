package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteOrder
import com.feliapp.data.remote.toDomain
import com.feliapp.domain.entities.Page
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.customers.TransactionType
import com.feliapp.domain.model.customers.isAnonymousCustomerId
import com.feliapp.domain.model.finance.BALANCE_EPSILON
import com.feliapp.domain.model.finance.mergePaymentMethods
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
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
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

    private fun assertValidAnonymousPayment(order: RemoteOrder) {
        if (
            isAnonymousCustomerId(order.client) &&
            (order.payStatus != OrderPayStatus.PAID || (order.total - order.payed) > BALANCE_EPSILON)
        ) {
            throw IllegalArgumentException(
                "No se aceptan pagos parciales ni deuda a Consumidor Final."
            )
        }
    }

    suspend fun commitOrder(order: RemoteOrder): Boolean {
        return try {
            assertValidAnonymousPayment(order)
            db.collection(COLLECTION_ORDERS)
                .document()
                .set(order)
                .await()
            Log.i("FeliAppOnly", "Order Service --- commit order success")
            true

        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Order Service ---  commit order", e)
            false
        }
    }

    suspend fun commitOrderWithTransaction(
        order: RemoteOrder,
        transaction: CustomerTransaction?
    ): Boolean {
        return try {
            assertValidAnonymousPayment(order)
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
        transaction: CustomerTransaction?,
        discountAmount: Double = 0.0
    ): Boolean {
        if (order.docId.isBlank() || (amountPaid <= 0.0 && discountAmount <= 0.0)) return false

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
                val currentStatus = orderSnapshot.getString("status")?.uppercase()
                if (currentStatus == OrderStatus.CANCELLED.name) {
                    throw IllegalStateException("Cannot pay a cancelled order (${order.docId})")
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
                val currentDiscount = (orderSnapshot.get("discount") as? Number)?.toDouble() ?: 0.0
                val originalRemaining = (currentTotal - currentPayed).coerceAtLeast(0.0)
                val appliedDiscount =
                    kotlin.math.round(
                        discountAmount.coerceIn(
                            0.0,
                            originalRemaining
                        ) * 100.0
                    ) / 100.0
                val newTotal =
                    kotlin.math.round((currentTotal - appliedDiscount).coerceAtLeast(currentPayed) * 100.0) / 100.0
                val remainingAfterDiscount =
                    kotlin.math.round((newTotal - currentPayed).coerceAtLeast(0.0) * 100.0) / 100.0
                if (amountPaid > remainingAfterDiscount + 0.01) {
                    throw IllegalArgumentException("Payment exceeds the remaining order balance")
                }
                val appliedAmount =
                    kotlin.math.round(
                        amountPaid.coerceIn(
                            0.0,
                            remainingAfterDiscount
                        ) * 100.0
                    ) / 100.0
                if (appliedAmount <= 0.0 && appliedDiscount <= 0.0) {
                    throw IllegalArgumentException("No payment or discount to apply")
                }

                val newPayed = kotlin.math.round((currentPayed + appliedAmount) * 100.0) / 100.0
                val existingMethods = parsePaymentMethods(
                    orderSnapshot.get("paymentMethod"),
                    currentPayed
                )
                val incomingMethods = transaction?.paymentMethod ?: order.paymentMethod
                val mergedMethods = mergePaymentMethods(existingMethods, incomingMethods)
                val orderUpdates = mutableMapOf<String, Any?>(
                    "payed" to newPayed,
                    "payStatus" to if (newPayed >= newTotal - 0.001) {
                        OrderPayStatus.PAID.name
                    } else {
                        OrderPayStatus.PENDING.name
                    },
                    "paymentMethod" to mergedMethods
                )

                if (appliedDiscount > 0.0) {
                    orderUpdates["total"] = newTotal
                    orderUpdates["discount"] =
                        kotlin.math.round((currentDiscount + appliedDiscount) * 100.0) / 100.0
                    val existingPricing = orderSnapshot.get("pricing") as? Map<*, *>
                    if (existingPricing != null) {
                        val prevManual =
                            (existingPricing["manualDiscount"] as? Number)?.toDouble()
                                ?: currentDiscount
                        orderUpdates["pricing.manualDiscount"] =
                            kotlin.math.round((prevManual + appliedDiscount) * 100.0) / 100.0
                        orderUpdates["pricing.total"] = newTotal
                    }
                }

                firestoreTransaction.update(orderRef, orderUpdates)

                if (transaction != null && transactionRef != null) {
                    val totalReduction =
                        kotlin.math.round((appliedAmount + appliedDiscount) * 100.0) / 100.0
                    val balanceAfter = customerSnapshot?.let {
                        val prev = (it.get("currentBalance") as? Number)?.toDouble() ?: 0.0
                        kotlin.math.round((prev - totalReduction) * 100.0) / 100.0
                    }
                    if (customerRef != null) {
                        firestoreTransaction.update(
                            customerRef,
                            "currentBalance",
                            FieldValue.increment(-totalReduction)
                        )
                    }
                    firestoreTransaction.set(
                        transactionRef,
                        transaction.copy(
                            amount = appliedAmount,
                            balanceAfter = balanceAfter,
                            discount = appliedDiscount.takeIf { it > 0.0 }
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

    suspend fun getRecentSalesByProduct(daysHistory: Int = 90): Map<String, Float> {
        return try {
            val cutoffTimestamp =
                System.currentTimeMillis() - (daysHistory.toLong() * 24 * 60 * 60 * 1000L)
            val snapshot = db.collection(COLLECTION_ORDERS)
                .whereGreaterThanOrEqualTo("createdAt", cutoffTimestamp)
                .get()
                .await()

            val salesMap = mutableMapOf<String, Float>()
            for (doc in snapshot.documents) {
                try {
                    val order = doc.toDomain()
                    if (order.status == OrderStatus.CANCELLED) continue
                    for (item in order.items) {
                        if (item.productId.isNotBlank()) {
                            salesMap[item.productId] =
                                (salesMap[item.productId] ?: 0f) + item.quantity
                        }
                    }
                } catch (e: Exception) {
                    Log.e("FeliAppOnly", "OrderService --- Error parsing order for recent sales", e)
                }
            }
            salesMap
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "OrderService --- Error fetching recent sales by product", e)
            emptyMap()
        }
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
    // 1. Intentar deserialización POJO de Firebase Firestore primero
    try {
        val remote = toObject(RemoteOrder::class.java)
        if (remote != null) {
            val domain = remote.toDomain().copy(docId = id)
            val dataMap = data
            val parsedId = if (domain.id == 0) (dataMap?.get("id").asInt(id) ?: 0) else domain.id
            val parsedCreated = if (domain.createdAt <= 0L) (dataMap?.get("createdAt").asLong()
                ?: System.currentTimeMillis()) else domain.createdAt
            val parsedTotal =
                if (domain.total == 0.0) (dataMap?.get("total").asDouble() ?: 0.0) else domain.total
            val parsedPayed =
                if (domain.payed == 0.0) (dataMap?.get("payed").asDouble() ?: 0.0) else domain.payed
            val parsedPayStatus =
                if (domain.payStatus == OrderPayStatus.PENDING && parsedPayed >= parsedTotal && parsedTotal > 0) OrderPayStatus.PAID else domain.payStatus

            return domain.copy(
                id = parsedId,
                createdAt = parsedCreated,
                total = parsedTotal,
                payed = parsedPayed,
                payStatus = parsedPayStatus
            )
        }
    } catch (e: Exception) {
        Log.w("FeliAppOnly", "toObject(RemoteOrder) failed for doc $id, using manual fallback", e)
    }

    // 2. Deserialización manual ultra resiliente (sin que un fallo en un campo opcional invalide el resto)
    val dataMap = data ?: return OrderModel(docId = id)

    val totalAmount = dataMap["total"].asDouble() ?: 0.0
    val payedAmount = dataMap["payed"].asDouble() ?: 0.0
    val orderId = dataMap["id"].asInt(id) ?: 0
    val createdAt = dataMap["createdAt"].asLong() ?: System.currentTimeMillis()

    val rawStatus = dataMap["status"] as? String
    val rawPayStatus = dataMap["payStatus"] as? String

    val status = stringToOrderStatus(rawStatus)
    var payStatus = stringToOrderPayStatus(rawPayStatus)
    if (payStatus == OrderPayStatus.PENDING && payedAmount >= totalAmount && totalAmount > 0) {
        payStatus = OrderPayStatus.PAID
    }

    // Normalización resiliente de paymentMethod
    val normalizedPayments: List<PaymentMethod>? = parsePaymentMethods(
        dataMap["paymentMethod"],
        payedAmount
    ).takeIf { it.isNotEmpty() }

    // Mapeo resiliente de Items
    val itemsList: List<OrderItem> = try {
        (dataMap["items"] as? List<*>)?.mapNotNull { mapToOrderItem(it as? Map<*, *>) }
            ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    return OrderModel(
        docId = id,
        id = orderId,
        status = status,
        payStatus = payStatus,
        items = itemsList,
        total = totalAmount,
        payed = payedAmount,
        createdAt = createdAt,
        confirmedAt = dataMap["confirmedAt"].asLong(),
        cancelledAt = dataMap["cancelledAt"].asLong(),
        client = dataMap["client"] as? String ?: dataMap["clientId"] as? String,
        comments = dataMap["comments"] as? String ?: dataMap["note"] as? String,
        customerPayment = dataMap["customerPayment"].asDouble() ?: 0.0,
        paymentMethod = normalizedPayments,
        discount = dataMap["discount"].asDouble() ?: 0.0,
        promotionIds = try {
            (dataMap["promotionIds"] as? List<*>)?.mapNotNull { it as? String }
        } catch (e: Exception) {
            null
        },
        promotionDiscount = dataMap["promotionDiscount"].asDouble(),
        promotionSnapshot = try {
            (dataMap["promotionSnapshot"] as? List<*>)?.mapNotNull { mapToPromotionSnapshot(it as? Map<*, *>) }
        } catch (e: Exception) {
            null
        },
        appliedPromotions = try {
            (dataMap["appliedPromotions"] as? List<*>)?.mapNotNull { mapToAppliedPromotion(it as? Map<*, *>) }
        } catch (e: Exception) {
            null
        },
        pricing = try {
            mapToOrderPricingSummary(dataMap["pricing"] as? Map<*, *>)
        } catch (e: Exception) {
            null
        }
    )
}

private fun Any?.asDouble(): Double? = when (this) {
    is Number -> toDouble()
    is String -> toDoubleOrNull()
    else -> null
}

private fun Any?.asLong(): Long? = when (this) {
    is Number -> toLong()
    is String -> toLongOrNull()
    is Timestamp -> toDate().time
    is Date -> time
    else -> null
}

private fun Any?.asInt(docId: String = ""): Int? = when (this) {
    is Number -> toInt()
    is String -> toIntOrNull() ?: docId.filter { it.isDigit() }.toIntOrNull()
    else -> docId.filter { it.isDigit() }.toIntOrNull()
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
        unitPrice = data["unitPrice"].asDouble() ?: data["price"].asDouble() ?: 0.0,
        quantity = data["quantity"].asDouble()?.toFloat() ?: 1f,
        subtotal = data["subtotal"].asDouble() ?: 0.0,
        originalPrice = data["originalPrice"].asDouble(),
        promotionId = data["promotionId"] as? String,
        promotionName = data["promotionName"] as? String,
        promotionDiscount = data["promotionDiscount"].asDouble(),
        pricing = try {
            mapToOrderItemPricing(data["pricing"] as? Map<*, *>)
        } catch (e: Exception) {
            null
        }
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

private fun parsePaymentMethods(rawPayment: Any?, fallbackPayed: Double): List<PaymentMethod> =
    try {
        when (rawPayment) {
            is String -> listOf(
                PaymentMethod(
                    type = stringToPaymentType(rawPayment),
                    amount = fallbackPayed
                )
            )

            is List<*> -> rawPayment.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                PaymentMethod(
                    type = stringToPaymentType(map["type"] as? String),
                    amount = map["amount"].asDouble() ?: 0.0
                )
            }

            else -> emptyList()
        }
    } catch (_: Exception) {
        emptyList()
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
        TransactionType.SALE, TransactionType.PAYMENT_REOPEN -> {
            debt?.let { data["debt"] = it }
            balanceAfter?.let { data["balanceAfter"] = it }
        }

        TransactionType.PAY, TransactionType.CANCEL, TransactionType.CREDIT_NOTE -> {
            balanceAfter?.let { data["balanceAfter"] = it }
            discount?.takeIf { it > 0.0 }?.let { data["discount"] = it }
        }
        TransactionType.EXIT -> Unit
    }
    return data
}
