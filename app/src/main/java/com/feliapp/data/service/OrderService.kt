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
import com.feliapp.domain.model.order.OrderCreditNote
import com.feliapp.domain.model.order.OrderCreditNoteItem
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
import com.feliapp.domain.model.order.calculateCancellationBalanceImpact
import com.feliapp.domain.model.order.calculateOrderDeliveryProgress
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
    firebaseService: FirebaseService,
    private val treasuryAccountResolver: TreasuryAccountResolver
) {
    companion object {
        const val COLLECTION_ORDERS = "orders"
        const val COLLECTION_TRANSACTIONS = "customers_transactions"
        const val COLLECTION_CUSTOMERS = "customers"
        const val COLLECTION_PRODUCTS = "products"
        const val COLLECTION_TREASURY_MOVEMENTS = "treasury_movements"
        private const val PAGE_SIZE = 20
    }

    private val db = firebaseService.getFirebaseService()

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

    private suspend fun prepareOrderForCommit(
        orderRefId: String,
        order: RemoteOrder
    ): Pair<RemoteOrder, List<PaymentMethod>?> {
        val resolvedPayments = treasuryAccountResolver.attachDefaultAccounts(order.paymentMethod)
        val resolvedInitialPayments = treasuryAccountResolver.attachDefaultAccounts(
            order.initialPaymentMethod ?: order.paymentMethod
        )
        val orderToWrite = order.copy(
            docId = orderRefId,
            paymentMethod = resolvedPayments,
            initialPayed = order.initialPayed ?: order.payed,
            initialPaymentMethod = resolvedInitialPayments,
            deliveryStatus = order.deliveryStatus ?: "DELIVERED",
            deliveredAt = order.deliveredAt ?: order.createdAt
        )
        return orderToWrite to resolvedPayments
    }

    suspend fun commitOrder(order: RemoteOrder): Boolean {
        return try {
            assertValidAnonymousPayment(order)
            val orderRef = if (order.docId.isNotBlank()) {
                db.collection(COLLECTION_ORDERS).document(order.docId)
            } else {
                db.collection(COLLECTION_ORDERS).document()
            }
            val (orderToWrite, _) = prepareOrderForCommit(orderRef.id, order)
            orderRef.set(orderToWrite).await()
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
            val orderRef = if (order.docId.isNotBlank()) {
                db.collection(COLLECTION_ORDERS).document(order.docId)
            } else {
                db.collection(COLLECTION_ORDERS).document()
            }
            val (orderToWrite, resolvedPayments) = prepareOrderForCommit(orderRef.id, order)
            val batch = db.batch()
            batch.set(orderRef, orderToWrite)

            val cleanClientId = orderToWrite.client?.trim()?.takeUnless(::isAnonymousCustomerId)

            transaction?.let {
                val resolvedTx = it.copy(paymentMethod = resolvedPayments)
                val transRef =
                    db.collection(COLLECTION_TRANSACTIONS).document("sale-${orderRef.id}")
                batch.set(transRef, resolvedTx.toFirestoreData(orderId = orderRef.id))

                if (it.clientId != null && it.clientId != cleanClientId) {
                    val txCustomerRef = db.collection(COLLECTION_CUSTOMERS).document(it.clientId)
                    batch.update(
                        txCustomerRef,
                        "currentBalance",
                        FieldValue.increment(it.debt ?: 0.0)
                    )
                }
            }

            if (cleanClientId != null) {
                val customerRef = db.collection(COLLECTION_CUSTOMERS).document(cleanClientId)
                val customerUpdates = mutableMapOf<String, Any>(
                    "lastPurchaseDate" to orderToWrite.createdAt
                )
                if (transaction?.clientId == cleanClientId) {
                    customerUpdates["currentBalance"] =
                        FieldValue.increment(transaction.debt ?: 0.0)
                }
                batch.update(customerRef, customerUpdates)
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
            val incomingBase = transaction?.paymentMethod ?: order.paymentMethod
            val resolvedIncoming = treasuryAccountResolver.attachDefaultAccounts(incomingBase)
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
                val mergedMethods = mergePaymentMethods(existingMethods, resolvedIncoming)
                val orderUpdates = mutableMapOf<String, Any?>(
                    "payed" to newPayed,
                    "payStatus" to if (newPayed >= newTotal - 0.001) {
                        OrderPayStatus.PAID.name
                    } else {
                        OrderPayStatus.PENDING.name
                    },
                    "paymentMethod" to mergedMethods.map { it.toFirestoreMap() }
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
                            discount = appliedDiscount.takeIf { it > 0.0 },
                            paymentMethod = resolvedIncoming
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

    suspend fun cancelOrder(
        orderDocId: String,
        reason: String,
        returnStock: Boolean,
        depositDisposition: String?
    ): Boolean {
        val cleanReason = reason.trim()
        if (orderDocId.isBlank() || cleanReason.isBlank()) return false

        return try {
            val orderRef = db.collection(COLLECTION_ORDERS).document(orderDocId)
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                check(orderSnap.exists()) { "Orden no encontrada." }

                val statusStr = orderSnap.getString("status")?.uppercase()
                check(statusStr != OrderStatus.CANCELLED.name) { "La orden ya se encuentra anulada." }

                val total = orderSnap.get("total").asDouble() ?: 0.0
                val payed = orderSnap.get("payed").asDouble() ?: 0.0
                val payStatusStr = orderSnap.getString("payStatus")?.uppercase()
                val isPaid =
                    payStatusStr == OrderPayStatus.PAID.name || (total > 0.0 && payed >= total)
                check(!isPaid) {
                    "Solo se pueden anular órdenes pendientes de cobro. Usá Nota de Crédito para órdenes cobradas."
                }

                val stockWasDeducted = statusStr == OrderStatus.CONFIRMED.name
                val rawItems = orderSnap.get("items") as? List<*>
                val itemsToRestore = if (returnStock && stockWasDeducted && rawItems != null) {
                    rawItems.mapNotNull { raw ->
                        val map = raw as? Map<*, *> ?: return@mapNotNull null
                        val pid = (map["productId"] as? String).orEmpty()
                        val qty = map["quantity"].asDouble() ?: 0.0
                        pid to qty
                    }
                } else emptyList()

                val productReads = readProductsToRestoreInTx(tx, itemsToRestore)

                val cleanClientId =
                    (orderSnap.getString("client") ?: orderSnap.getString("clientId"))
                        ?.trim()
                        .orEmpty()
                val hasCustomer = cleanClientId.isNotEmpty() && cleanClientId != "0"
                val customerRef = if (hasCustomer) {
                    db.collection(COLLECTION_CUSTOMERS).document(cleanClientId)
                } else null
                val customerSnap = customerRef?.let { tx.get(it) }

                val now = System.currentTimeMillis()
                val didReturnStock = applyProductsRestoreInTx(tx, productReads, now)

                val effectiveDepositDisposition = if (payed > 0.0) {
                    depositDisposition?.trim()?.uppercase()
                        ?.takeIf { it == "CREDIT" || it == "REFUNDED" }
                        ?: "REFUNDED"
                } else null

                if (customerRef != null && customerSnap != null && customerSnap.exists()) {
                    val prevBalance = customerSnap.get("currentBalance").asDouble() ?: 0.0
                    val impact = calculateCancellationBalanceImpact(
                        orderTotal = total,
                        orderPayed = payed,
                        depositDisposition = effectiveDepositDisposition
                    )
                    val newBalance =
                        kotlin.math.round((prevBalance - impact.totalBalanceReduction) * 100.0) / 100.0
                    tx.update(customerRef, "currentBalance", newBalance)

                    val orderLabel = orderSnap.get("id")?.toString() ?: orderDocId
                    val depositText = if (payed > 0.0) {
                        if (effectiveDepositDisposition == "CREDIT") " · Seña acreditada a favor"
                        else " · Seña devuelta al cliente"
                    } else ""
                    val stockText =
                        if (didReturnStock) " · Stock devuelto" else " · Sin devolución de stock"

                    val transRef = db.collection(COLLECTION_TRANSACTIONS).document()
                    tx.set(
                        transRef,
                        mapOf(
                            "clientId" to cleanClientId,
                            "orderId" to orderDocId,
                            "type" to TransactionType.CANCEL.name,
                            "amount" to impact.totalBalanceReduction,
                            "debt" to 0.0,
                            "balanceAfter" to newBalance,
                            "createdAt" to now,
                            "paymentMethod" to null,
                            "note" to "Anulación orden #$orderLabel: $cleanReason$stockText$depositText"
                        )
                    )
                }

                if (payed > 0.0 && effectiveDepositDisposition == "CREDIT") {
                    val rawMethods = orderSnap.get("paymentMethod") as? List<*>
                    val firstAccountId = rawMethods
                        ?.mapNotNull { (it as? Map<*, *>)?.get("accountId") as? String }
                        ?.firstOrNull { it.isNotBlank() }
                    val mvRef = db.collection(COLLECTION_TREASURY_MOVEMENTS).document()
                    val orderLabel = orderSnap.get("id")?.toString() ?: orderDocId
                    tx.set(
                        mvRef,
                        mapOf(
                            "id" to mvRef.id,
                            "type" to "CUSTOMER_CREDIT_DEPOSIT",
                            "amount" to kotlin.math.round(payed * 100.0) / 100.0,
                            "direction" to "IN",
                            "accountId" to firstAccountId,
                            "orderId" to orderDocId,
                            "createdAt" to now,
                            "note" to "Seña retenida de orden anulada #$orderLabel",
                            "voided" to false
                        )
                    )
                }

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "cancelledAt" to now,
                        "cancelReason" to cleanReason,
                        "stockReturned" to didReturnStock,
                        "depositDisposition" to effectiveDepositDisposition,
                        "updatedAt" to now
                    )
                )
                true
            }.await()
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Error al anular orden $orderDocId", e)
            false
        }
    }

    suspend fun updateOrderDelivery(
        orderDocId: String,
        deliveredQuantitiesByIndex: List<Double>
    ): Boolean {
        if (orderDocId.isBlank()) return false
        return try {
            val orderRef = db.collection(COLLECTION_ORDERS).document(orderDocId)
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                check(orderSnap.exists()) { "Orden no encontrada." }
                check(orderSnap.getString("status")?.uppercase() != OrderStatus.CANCELLED.name) {
                    "No se puede modificar el retiro de una orden anulada."
                }

                val rawItems = (orderSnap.get("items") as? List<*>).orEmpty()
                val updatedRawItems = rawItems.mapIndexedNotNull { idx, raw ->
                    val map = raw as? Map<*, *> ?: return@mapIndexedNotNull null
                    val qty = (map["quantity"].asDouble() ?: 0.0).coerceAtLeast(0.0)
                    val requested = deliveredQuantitiesByIndex.getOrNull(idx)
                        ?: map["deliveredQuantity"].asDouble()
                        ?: 0.0
                    val safeReq = if (requested.isFinite()) requested else 0.0
                    val clamped = safeReq.coerceIn(0.0, qty)
                    buildMap<String, Any?> {
                        map.forEach { (k, v) ->
                            val key = k as? String ?: return@forEach
                            put(key, v)
                        }
                        put("deliveredQuantity", clamped)
                    }
                }

                val domainItems = updatedRawItems.map { mapToOrderItem(it) }
                val progress = calculateOrderDeliveryProgress(
                    items = domainItems,
                    deliveryStatus = orderSnap.getString("deliveryStatus")
                )
                val now = System.currentTimeMillis()
                tx.update(
                    orderRef,
                    mapOf(
                        "items" to updatedRawItems,
                        "deliveryStatus" to progress.nextDeliveryStatus,
                        "deliveredAt" to if (progress.isFullyDelivered) now else null,
                        "updatedAt" to now
                    )
                )
                true
            }.await()
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Error al actualizar entrega de orden $orderDocId", e)
            false
        }
    }

    suspend fun createOrderCreditNote(
        orderDocId: String,
        clientId: String?,
        amount: Double,
        reason: String,
        returnStock: Boolean,
        returnedItems: List<OrderCreditNoteItem>,
        refundDisposition: String = "CREDIT",
        refundAccountId: String? = null,
        reopenPayment: Boolean = false
    ): Boolean {
        val cleanReason = reason.trim()
        val safeAmount = (kotlin.math.round(amount * 100.0) / 100.0).coerceAtLeast(0.0)
        val disposition =
            if (refundDisposition.uppercase() == "CASH_REFUND") "CASH_REFUND" else "CREDIT"
        if (orderDocId.isBlank() || cleanReason.isBlank()) return false
        if (disposition == "CASH_REFUND" && safeAmount > 0.0 && refundAccountId.isNullOrBlank()) return false

        return try {
            val orderRef = db.collection(COLLECTION_ORDERS).document(orderDocId)
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                check(orderSnap.exists()) { "Orden no encontrada." }
                val statusStr = orderSnap.getString("status")?.uppercase()
                check(statusStr != OrderStatus.CANCELLED.name) {
                    "No se puede emitir nota de crédito sobre una orden anulada."
                }

                val stockWasDeducted = statusStr == OrderStatus.CONFIRMED.name
                val normalizedReturned = if (returnStock) {
                    returnedItems.mapNotNull { item ->
                        val qty = item.quantity.coerceAtLeast(0.0)
                        if (qty <= 0.0 || item.productId.isBlank()) null
                        else item.copy(quantity = qty)
                    }
                } else emptyList()

                val productReads = if (returnStock && stockWasDeducted) {
                    readProductsToRestoreInTx(
                        tx,
                        normalizedReturned.map { it.productId to it.quantity }
                    )
                } else emptyList()

                val willReturnStock = productReads.isNotEmpty()
                val shouldReopenPayment = reopenPayment &&
                        disposition == "CASH_REFUND" &&
                        !willReturnStock &&
                        safeAmount > 0.0

                val cleanClientId = (clientId?.takeIf(String::isNotBlank)
                    ?: orderSnap.getString("client")
                    ?: orderSnap.getString("clientId"))?.trim().orEmpty()
                val hasCustomer = cleanClientId.isNotEmpty() && cleanClientId != "0"
                if (disposition == "CREDIT" && safeAmount > 0.0 && !hasCustomer) {
                    throw IllegalStateException("Seleccioná un cliente registrado para acreditar el saldo a favor.")
                }

                val customerRef =
                    if ((disposition == "CREDIT" || shouldReopenPayment) && hasCustomer) {
                        db.collection(COLLECTION_CUSTOMERS).document(cleanClientId)
                    } else null
                val customerSnap = customerRef?.let { tx.get(it) }

                val now = System.currentTimeMillis()
                val didReturnStock = applyProductsRestoreInTx(tx, productReads, now)
                val orderLabel = orderSnap.get("id")?.toString() ?: orderDocId
                val currentPayed = orderSnap.get("payed").asDouble() ?: 0.0
                val orderTotal = orderSnap.get("total").asDouble() ?: 0.0
                val reopenedAmount = if (shouldReopenPayment && !didReturnStock) {
                    kotlin.math.round(minOf(currentPayed, safeAmount) * 100.0) / 100.0
                } else 0.0

                if (disposition == "CREDIT" && customerRef != null && customerSnap != null && customerSnap.exists() && safeAmount > 0.0) {
                    val prevBalance = customerSnap.get("currentBalance").asDouble() ?: 0.0
                    val newBalance = kotlin.math.round((prevBalance - safeAmount) * 100.0) / 100.0
                    tx.update(customerRef, "currentBalance", newBalance)

                    val transRef = db.collection(COLLECTION_TRANSACTIONS).document()
                    tx.set(
                        transRef,
                        mapOf(
                            "clientId" to cleanClientId,
                            "orderId" to orderDocId,
                            "type" to TransactionType.CREDIT_NOTE.name,
                            "amount" to safeAmount,
                            "debt" to 0.0,
                            "balanceAfter" to newBalance,
                            "createdAt" to now,
                            "paymentMethod" to null,
                            "note" to "Nota de crédito / Cambio orden #$orderLabel: $cleanReason"
                        )
                    )
                } else if (disposition == "CASH_REFUND" && safeAmount > 0.0 && !refundAccountId.isNullOrBlank()) {
                    val mvRef = db.collection(COLLECTION_TREASURY_MOVEMENTS).document()
                    tx.set(
                        mvRef,
                        mapOf(
                            "id" to mvRef.id,
                            "type" to "ORDER_REFUND",
                            "amount" to safeAmount,
                            "direction" to "OUT",
                            "accountId" to refundAccountId,
                            "orderId" to orderDocId,
                            "createdAt" to now,
                            "note" to "Reintegro Nota de Crédito orden #$orderLabel: $cleanReason",
                            "voided" to false
                        )
                    )

                    if (reopenedAmount > 0.0 && customerRef != null && customerSnap != null && customerSnap.exists()) {
                        val prevBalance = customerSnap.get("currentBalance").asDouble() ?: 0.0
                        val newBalance =
                            kotlin.math.round((prevBalance + reopenedAmount) * 100.0) / 100.0
                        tx.update(customerRef, "currentBalance", newBalance)

                        val transRef = db.collection(COLLECTION_TRANSACTIONS).document()
                        tx.set(
                            transRef,
                            mapOf(
                                "clientId" to cleanClientId,
                                "orderId" to orderDocId,
                                "type" to TransactionType.PAYMENT_REOPEN.name,
                                "amount" to 0.0,
                                "debt" to reopenedAmount,
                                "balanceAfter" to newBalance,
                                "createdAt" to now,
                                "paymentMethod" to null,
                                "note" to "Saldo reabierto por Nota de Crédito orden #$orderLabel: $cleanReason"
                            )
                        )
                    }
                }

                val existingNotes =
                    ((orderSnap.get("creditNotes") as? List<*>) ?: emptyList<Any?>())
                        .mapNotNull { it as? Map<*, *> }
                val newNoteMap = mapOf(
                    "id" to "nc-$now",
                    "amount" to safeAmount,
                    "reason" to cleanReason,
                    "stockReturned" to didReturnStock,
                    "returnedItems" to normalizedReturned.map {
                        mapOf(
                            "productId" to it.productId,
                            "article" to it.article,
                            "quantity" to it.quantity
                        )
                    },
                    "clientId" to if (hasCustomer) cleanClientId else null,
                    "refundDisposition" to disposition,
                    "refundAccountId" to if (disposition == "CASH_REFUND") refundAccountId else null,
                    "reopenedPayment" to (reopenedAmount > 0.0),
                    "reopenedAmount" to if (reopenedAmount > 0.0) reopenedAmount else 0.0,
                    "createdAt" to now
                )

                val orderUpdates = mutableMapOf<String, Any?>(
                    "creditNotes" to (existingNotes + newNoteMap),
                    "updatedAt" to now
                )
                if (reopenedAmount > 0.0) {
                    val newPayed =
                        (kotlin.math.round((currentPayed - reopenedAmount).coerceAtLeast(0.0) * 100.0) / 100.0)
                    orderUpdates["payed"] = newPayed
                    orderUpdates["payStatus"] = if (newPayed >= orderTotal) {
                        OrderPayStatus.PAID.name
                    } else {
                        OrderPayStatus.PENDING.name
                    }
                }

                tx.update(orderRef, orderUpdates)
                true
            }.await()
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Error al emitir nota de crédito en $orderDocId", e)
            false
        }
    }

    suspend fun reopenOrderPaymentFromCreditNote(
        orderDocId: String,
        creditNoteId: String
    ): Boolean {
        if (orderDocId.isBlank() || creditNoteId.isBlank()) return false
        return try {
            val orderRef = db.collection(COLLECTION_ORDERS).document(orderDocId)
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                check(orderSnap.exists()) { "Orden no encontrada." }
                check(orderSnap.getString("status")?.uppercase() != OrderStatus.CANCELLED.name) {
                    "La orden está anulada."
                }

                val existingNotes =
                    ((orderSnap.get("creditNotes") as? List<*>) ?: emptyList<Any?>())
                        .mapNotNull { it as? Map<*, *> }
                val noteIndex = existingNotes.indexOfFirst { (it["id"] as? String) == creditNoteId }
                check(noteIndex >= 0) { "Nota de crédito no encontrada." }

                val targetNote = existingNotes[noteIndex]
                check((targetNote["refundDisposition"] as? String) == "CASH_REFUND") {
                    "Solo se puede reabrir saldo en reintegros de caja."
                }
                check((targetNote["stockReturned"] as? Boolean) != true) {
                    "La nota devolvió stock y no requiere reabrir cobro."
                }
                check((targetNote["reopenedPayment"] as? Boolean) != true) {
                    "El saldo de esta nota ya fue reabierto."
                }

                val currentPayed = orderSnap.get("payed").asDouble() ?: 0.0
                val orderTotal = orderSnap.get("total").asDouble() ?: 0.0
                val noteAmount = targetNote["amount"].asDouble() ?: 0.0
                val reopenedAmount = kotlin.math.round(
                    minOf(
                        currentPayed,
                        noteAmount
                    ).coerceAtLeast(0.0) * 100.0
                ) / 100.0
                check(reopenedAmount > 0.0) { "La orden no tiene monto cobrado para reabrir." }

                val cleanClientId =
                    (orderSnap.getString("client") ?: orderSnap.getString("clientId"))
                        ?.trim().orEmpty()
                val hasCustomer = cleanClientId.isNotEmpty() && cleanClientId != "0"
                val customerRef = if (hasCustomer) {
                    db.collection(COLLECTION_CUSTOMERS).document(cleanClientId)
                } else null
                val customerSnap = customerRef?.let { tx.get(it) }

                val now = System.currentTimeMillis()
                val orderLabel = orderSnap.get("id")?.toString() ?: orderDocId
                val noteReason = (targetNote["reason"] as? String).orEmpty()

                if (customerRef != null && customerSnap != null && customerSnap.exists()) {
                    val prevBalance = customerSnap.get("currentBalance").asDouble() ?: 0.0
                    val newBalance =
                        kotlin.math.round((prevBalance + reopenedAmount) * 100.0) / 100.0
                    tx.update(customerRef, "currentBalance", newBalance)

                    val transRef = db.collection(COLLECTION_TRANSACTIONS).document()
                    tx.set(
                        transRef,
                        mapOf(
                            "clientId" to cleanClientId,
                            "orderId" to orderDocId,
                            "type" to TransactionType.PAYMENT_REOPEN.name,
                            "amount" to 0.0,
                            "debt" to reopenedAmount,
                            "balanceAfter" to newBalance,
                            "createdAt" to now,
                            "paymentMethod" to null,
                            "note" to "Saldo reabierto por Nota de Crédito orden #$orderLabel: $noteReason"
                        )
                    )
                }

                val updatedNotes = existingNotes.mapIndexed { idx, noteMap ->
                    if (idx != noteIndex) noteMap
                    else buildMap<String, Any?> {
                        noteMap.forEach { (k, v) ->
                            val key = k as? String ?: return@forEach
                            put(key, v)
                        }
                        put("reopenedPayment", true)
                        put("reopenedAmount", reopenedAmount)
                    }
                }
                val newPayed =
                    kotlin.math.round((currentPayed - reopenedAmount).coerceAtLeast(0.0) * 100.0) / 100.0
                tx.update(
                    orderRef,
                    mapOf(
                        "payed" to newPayed,
                        "payStatus" to if (newPayed >= orderTotal) OrderPayStatus.PAID.name else OrderPayStatus.PENDING.name,
                        "creditNotes" to updatedNotes,
                        "updatedAt" to now
                    )
                )
                true
            }.await()
        } catch (e: Exception) {
            Log.e("FeliAppOnly", "Error al reabrir cobro por NC en $orderDocId", e)
            false
        }
    }

    private data class ProductRestoreRead(
        val ref: com.google.firebase.firestore.DocumentReference,
        val snapshot: DocumentSnapshot,
        val qty: Double
    )

    private fun readProductsToRestoreInTx(
        tx: com.google.firebase.firestore.Transaction,
        items: List<Pair<String, Double>>
    ): List<ProductRestoreRead> {
        if (items.isEmpty()) return emptyList()
        val qtyByProduct = linkedMapOf<String, Double>()
        for ((rawPid, rawQty) in items) {
            val pid = rawPid.trim()
            if (pid.isEmpty() || pid.startsWith("MANUAL-") || rawQty <= 0.0 || !rawQty.isFinite()) continue
            val summed = (qtyByProduct[pid] ?: 0.0) + rawQty
            qtyByProduct[pid] = kotlin.math.round(summed * 1000.0) / 1000.0
        }
        return qtyByProduct.map { (pid, qty) ->
            val ref = db.collection(COLLECTION_PRODUCTS).document(pid)
            ProductRestoreRead(ref = ref, snapshot = tx.get(ref), qty = qty)
        }
    }

    private fun applyProductsRestoreInTx(
        tx: com.google.firebase.firestore.Transaction,
        reads: List<ProductRestoreRead>,
        now: Long
    ): Boolean {
        var didReturnStock = false
        for (read in reads) {
            if (!read.snapshot.exists()) continue
            didReturnStock = true
            val isWeight = read.snapshot.getBoolean("ventaPorPeso") == true
            if (isWeight) {
                val currentPeso = read.snapshot.get("peso").asDouble() ?: 0.0
                val currentSold = read.snapshot.get("pesoVendido").asDouble() ?: 0.0
                val nextPeso = kotlin.math.round((currentPeso + read.qty) * 1000.0) / 1000.0
                val nextSold =
                    kotlin.math.round((currentSold - read.qty).coerceAtLeast(0.0) * 1000.0) / 1000.0
                tx.update(
                    read.ref,
                    mapOf(
                        "peso" to nextPeso,
                        "pesoVendido" to nextSold,
                        "updatedAt" to now
                    )
                )
            } else {
                val currentStock = read.snapshot.get("stock").asDouble() ?: 0.0
                val currentSold = read.snapshot.get("cantidadVendida").asDouble() ?: 0.0
                val nextStock = kotlin.math.round(currentStock + read.qty).toLong()
                val nextSold =
                    kotlin.math.round((currentSold - read.qty).coerceAtLeast(0.0)).toLong()
                tx.update(
                    read.ref,
                    mapOf(
                        "stock" to nextStock,
                        "cantidadVendida" to nextSold,
                        "updatedAt" to now
                    )
                )
            }
        }
        return didReturnStock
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
        pricingMode = dataMap["pricingMode"] as? String,
        internalSettlement = dataMap["internalSettlement"] as? String,
        customerDiscount = dataMap["customerDiscount"].asDouble(),
        customerDiscountPercent = dataMap["customerDiscountPercent"].asDouble(),
        pricing = try {
            mapToOrderPricingSummary(dataMap["pricing"] as? Map<*, *>)
        } catch (e: Exception) {
            null
        },
        initialPayed = dataMap["initialPayed"].asDouble(),
        initialPaymentMethod = parsePaymentMethods(
            dataMap["initialPaymentMethod"],
            dataMap["initialPayed"].asDouble() ?: payedAmount
        ).takeIf { it.isNotEmpty() },
        deliveryStatus = dataMap["deliveryStatus"] as? String,
        deliveredAt = dataMap["deliveredAt"].asLong(),
        cancelReason = dataMap["cancelReason"] as? String,
        stockReturned = dataMap["stockReturned"] as? Boolean,
        depositDisposition = dataMap["depositDisposition"] as? String,
        creditNotes = (dataMap["creditNotes"] as? List<*>)?.mapNotNull { mapToCreditNote(it as? Map<*, *>) }
    )
}

private fun mapToCreditNote(data: Map<*, *>?): OrderCreditNote? = data?.let {
    val returned = (it["returnedItems"] as? List<*>)?.mapNotNull { item ->
        val m = item as? Map<*, *> ?: return@mapNotNull null
        OrderCreditNoteItem(
            productId = m["productId"] as? String ?: "",
            article = m["article"] as? String ?: "",
            quantity = m["quantity"].asDouble() ?: 0.0
        )
    }.orEmpty()
    OrderCreditNote(
        id = it["id"] as? String ?: "",
        amount = it["amount"].asDouble() ?: 0.0,
        reason = it["reason"] as? String ?: "",
        stockReturned = it["stockReturned"] as? Boolean ?: false,
        returnedItems = returned,
        clientId = it["clientId"] as? String,
        refundDisposition = it["refundDisposition"] as? String ?: "CREDIT",
        refundAccountId = it["refundAccountId"] as? String,
        reopenedPayment = it["reopenedPayment"] as? Boolean ?: false,
        reopenedAmount = it["reopenedAmount"].asDouble() ?: 0.0,
        createdAt = it["createdAt"].asLong() ?: 0L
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
        customerDiscount = data["customerDiscount"].asDouble(),
        pricing = try {
            mapToOrderItemPricing(data["pricing"] as? Map<*, *>)
        } catch (e: Exception) {
            null
        },
        unitCost = data["unitCost"].asDouble(),
        saleWeight = data["saleWeight"] as? Boolean,
        deliveredQuantity = data["deliveredQuantity"].asDouble()?.toFloat()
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
        customerDiscount = (it["customerDiscount"] as? Number)?.toDouble() ?: 0.0,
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
        pricingMode = it["pricingMode"] as? String ?: "STANDARD",
        internalSettlement = it["internalSettlement"] as? String,
        grossSubtotal = (it["grossSubtotal"] as? Number)?.toDouble() ?: 0.0,
        volumeDiscount = (it["volumeDiscount"] as? Number)?.toDouble() ?: 0.0,
        promotionDiscount = (it["promotionDiscount"] as? Number)?.toDouble() ?: 0.0,
        customerDiscount = (it["customerDiscount"] as? Number)?.toDouble() ?: 0.0,
        customerDiscountPercent = (it["customerDiscountPercent"] as? Number)?.toDouble() ?: 0.0,
        stackWithPromotions = it["stackWithPromotions"] as? Boolean ?: false,
        stackWithVolumePrices = it["stackWithVolumePrices"] as? Boolean ?: false,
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
                    amount = map["amount"].asDouble() ?: 0.0,
                    accountId = (map["accountId"] as? String)?.trim()?.takeIf(String::isNotEmpty)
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
    paymentMethod?.let { methods ->
        data["paymentMethod"] = methods.map { it.toFirestoreMap() }
    }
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

private fun PaymentMethod.toFirestoreMap(): Map<String, Any> = buildMap {
    put("type", type.name)
    put("amount", amount)
    accountId?.trim()?.takeIf(String::isNotEmpty)?.let { put("accountId", it) }
}
