package com.feliapp.data.repositories

import android.util.Log
import com.feliapp.data.service.FirebaseService
import com.feliapp.domain.interfaces.CustomerRepositoryInterface
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerPricingMode
import com.feliapp.domain.model.customers.CustomerProfileUpdate
import com.feliapp.domain.model.customers.normalizeDiscountPercent
import com.feliapp.domain.model.finance.BALANCE_EPSILON
import com.feliapp.domain.model.finance.CustomerLedger
import com.feliapp.domain.model.finance.CustomerLedgerTransaction
import com.feliapp.domain.model.finance.customerFullName
import com.feliapp.domain.model.finance.normalizeLedgerTransaction
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import com.feliapp.data.service.toDomain as orderToDomain

@Singleton
class CustomerRepository @Inject constructor(firebase: FirebaseService) :
    CustomerRepositoryInterface {

    companion object {
        const val CUSTOMER_COLLECTION = "customers"
        const val COUNTERS = "counters"
        const val ORDERS_COLLECTION = "orders"
        const val TRANSACTIONS_COLLECTION = "customers_transactions"
        private const val TAG = "CustomerRepository"

        fun DocumentSnapshot.toDomain(): Customer? {
            if (!exists()) return null
            val data = data ?: return null
            val resolvedId = (data["id"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: id
            val pricingMode = CustomerPricingMode.normalize(data["pricingMode"] as? String)
            val isInternal = pricingMode == CustomerPricingMode.INTERNAL_COST
            return Customer(
                id = resolvedId,
                name = (data["name"] as? String).orEmpty(),
                lastname = (data["lastname"] as? String).orEmpty(),
                phone = (data["phone"] as? String).orEmpty(),
                address = (data["address"] as? String).orEmpty(),
                currentBalance = data["currentBalance"].asDouble() ?: 0.0,
                lastPurchaseDate = data["lastPurchaseDate"].asLong(),
                pricingMode = pricingMode,
                isGenericInternal = data["isGenericInternal"] as? Boolean ?: false,
                discountPercent = if (isInternal) 0.0 else normalizeDiscountPercent(data["discountPercent"].asDouble()),
                stackWithPromotions = if (isInternal) false else (data["stackWithPromotions"] as? Boolean
                    ?: false),
                stackWithVolumePrices = if (isInternal) false else (data["stackWithVolumePrices"] as? Boolean
                    ?: false)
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
    }

    private val db = firebase.getFirebaseService()

    @Volatile
    private var cachedCustomers: List<Customer>? = null

    override fun invalidateCache() {
        cachedCustomers = null
    }

    override suspend fun saveClient(customer: Customer): String {
        val trimmedName = customer.name.trim()
        require(trimmedName.isNotEmpty()) { "El nombre del cliente es obligatorio." }

        val metadataRef = db.collection(COUNTERS).document("COUNTER_ID")
        val customersCol = db.collection(CUSTOMER_COLLECTION)

        return try {
            val newId = db.runTransaction { transaction ->
                val snapshot = transaction.get(metadataRef)
                val lastId = if (snapshot.exists()) {
                    snapshot.getLong("last_id") ?: 0L
                } else 0L

                val nextId = lastId + 1
                val nextIdStr = nextId.toString()
                val newDocRef = customersCol.document(nextIdStr)
                val pricingMode = CustomerPricingMode.normalize(customer.pricingMode)
                val isInternal = pricingMode == CustomerPricingMode.INTERNAL_COST
                val customerWithId = Customer(
                    id = nextIdStr,
                    name = trimmedName,
                    lastname = customer.lastname.trim(),
                    phone = customer.phone.trim(),
                    address = customer.address.trim(),
                    currentBalance = 0.0,
                    lastPurchaseDate = null,
                    pricingMode = pricingMode,
                    isGenericInternal = if (isInternal) customer.isGenericInternal else false,
                    discountPercent = if (isInternal) 0.0 else normalizeDiscountPercent(customer.discountPercent),
                    stackWithPromotions = if (isInternal) false else customer.stackWithPromotions,
                    stackWithVolumePrices = if (isInternal) false else customer.stackWithVolumePrices
                )

                transaction.set(newDocRef, customerWithId)
                transaction.set(
                    metadataRef,
                    mapOf("last_id" to nextId),
                    SetOptions.merge()
                )
                nextIdStr
            }.await()

            invalidateCache()
            newId
        } catch (e: Exception) {
            Firebase.crashlytics.recordException(e)
            Log.e(TAG, "Error en saveClient", e)
            throw e
        }
    }

    override suspend fun getCustomers(forceRefresh: Boolean): List<Customer> {
        if (!forceRefresh) {
            cachedCustomers?.let { return it }
        }
        return try {
            val querySnapshot = db.collection(CUSTOMER_COLLECTION).get().await()
            val customers = querySnapshot.documents
                .mapNotNull { it.toDomain() }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { customerFullName(it) })
            cachedCustomers = customers
            customers
        } catch (e: Exception) {
            Firebase.crashlytics.recordException(e)
            Log.e(TAG, "Error al obtener clientes", e)
            throw e
        }
    }

    override suspend fun updateCustomerProfile(id: String, profile: CustomerProfileUpdate) {
        val cleanId = id.trim()
        require(cleanId.isNotEmpty()) { "El cliente no tiene un identificador válido." }
        val trimmedName = profile.name.trim()
        require(trimmedName.isNotEmpty()) { "El nombre del cliente es obligatorio." }

        val pricingMode = CustomerPricingMode.normalize(profile.pricingMode)
        val isInternal = pricingMode == CustomerPricingMode.INTERNAL_COST
        val payload = mapOf(
            "id" to cleanId,
            "name" to trimmedName,
            "lastname" to profile.lastname.trim(),
            "phone" to profile.phone.trim(),
            "address" to profile.address.trim(),
            "pricingMode" to pricingMode,
            "isGenericInternal" to (if (isInternal) profile.isGenericInternal else false),
            "discountPercent" to (if (isInternal) 0.0 else normalizeDiscountPercent(profile.discountPercent)),
            "stackWithPromotions" to (if (isInternal) false else profile.stackWithPromotions),
            "stackWithVolumePrices" to (if (isInternal) false else profile.stackWithVolumePrices)
        )

        try {
            val directRef = db.collection(CUSTOMER_COLLECTION).document(cleanId)
            val directSnap = directRef.get().await()
            if (directSnap.exists()) {
                directRef.set(payload, SetOptions.merge()).await()
            } else {
                val querySnapshot = db.collection(CUSTOMER_COLLECTION)
                    .whereEqualTo("id", cleanId)
                    .get()
                    .await()
                val targetRef = querySnapshot.documents.firstOrNull()?.reference ?: directRef
                targetRef.set(payload, SetOptions.merge()).await()
            }
            invalidateCache()
        } catch (e: Exception) {
            Firebase.crashlytics.recordException(e)
            Log.e(TAG, "Error en updateCustomerProfile", e)
            throw e
        }
    }

    override suspend fun updateCustomer(customer: Customer) {
        updateCustomerProfile(
            id = customer.id.orEmpty(),
            profile = CustomerProfileUpdate(
                name = customer.name,
                lastname = customer.lastname,
                phone = customer.phone,
                address = customer.address
            )
        )
    }

    override suspend fun getCustomerLedger(
        customer: Customer,
        ordersLimit: Int,
        transactionsLimit: Int,
        onlyPending: Boolean
    ): CustomerLedger {
        val customerId = customer.id?.trim()?.takeIf(String::isNotEmpty)
            ?: throw IllegalArgumentException("El cliente seleccionado no tiene un identificador válido.")

        val ordersCol = db.collection(ORDERS_COLLECTION)
        val filteredOrders: List<OrderModel> = if (onlyPending) {
            fetchPendingOrders(ordersCol, customerId, ordersLimit)
        } else {
            ordersCol
                .whereEqualTo("client", customerId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(ordersLimit.toLong() + 1)
                .get()
                .await()
                .documents
                .map { it.orderToDomain() }
        }

        val hasMoreOrders = filteredOrders.size > ordersLimit
        val orders = filteredOrders.take(ordersLimit)
        val ordersById = orders.associateBy(OrderModel::docId).toMutableMap()

        val transactionsSnapshot = db.collection(TRANSACTIONS_COLLECTION)
            .whereEqualTo("clientId", customerId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(transactionsLimit.toLong() + 1)
            .get()
            .await()
            .documents

        val hasMoreTransactions = transactionsSnapshot.size > transactionsLimit
        val transactionsToMap = transactionsSnapshot.take(transactionsLimit)

        val missingOrderIds = transactionsToMap.mapNotNull { doc ->
            val type = doc.getString("type")?.uppercase() ?: "EXIT"
            val orderId = doc.getString("orderId")
            val storedDebt = doc.get("debt").asDouble()
            if (type == "SALE" && storedDebt == null && !orderId.isNullOrBlank() && !ordersById.containsKey(
                    orderId
                )
            ) {
                orderId
            } else {
                null
            }
        }.distinct()

        if (missingOrderIds.isNotEmpty()) {
            missingOrderIds.chunked(10).forEach { chunk ->
                val missingOrders = ordersCol
                    .whereIn(FieldPath.documentId(), chunk)
                    .get()
                    .await()
                    .documents
                    .map { it.orderToDomain() }
                missingOrders.forEach { ordersById[it.docId] = it }
            }
        }

        val transactions = transactionsToMap.mapNotNull { document ->
            document.toLedgerTransaction(ordersById)
        }

        return CustomerLedger(
            customer = customer,
            orders = orders,
            transactions = transactions,
            hasMoreOrders = hasMoreOrders,
            hasMoreTransactions = hasMoreTransactions
        )
    }

    private suspend fun fetchPendingOrders(
        ordersCol: com.google.firebase.firestore.CollectionReference,
        customerId: String,
        ordersLimit: Int
    ): List<OrderModel> {
        val isPendingActive: (OrderModel) -> Boolean = { order ->
            order.status != OrderStatus.CANCELLED &&
                    order.payStatus == OrderPayStatus.PENDING &&
                    (order.total - order.payed) > BALANCE_EPSILON
        }

        return try {
            // Pedimos margen extra para tolerar órdenes CANCELLED con payStatus=PENDING sin truncar prematuramente
            val queryLimit = (ordersLimit.toLong() + 1L) * 2L
            val docs = ordersCol
                .whereEqualTo("client", customerId)
                .whereEqualTo("payStatus", OrderPayStatus.PENDING.name)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(queryLimit)
                .get()
                .await()
                .documents

            val mapped = docs.map { it.orderToDomain() }
            val active = mapped.filter(isPendingActive)
            if (active.size > ordersLimit || docs.size < queryLimit) {
                active
            } else {
                // Si el margen estuvo lleno de anuladas, caemos a escaneo completo del cliente
                ordersCol
                    .whereEqualTo("client", customerId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .get()
                    .await()
                    .documents
                    .map { it.orderToDomain() }
                    .filter(isPendingActive)
            }
        } catch (_: Exception) {
            // Fallback sin índice compuesto (client, payStatus, createdAt)
            ordersCol
                .whereEqualTo("client", customerId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
                .documents
                .map { it.orderToDomain() }
                .filter(isPendingActive)
        }
    }

    private fun DocumentSnapshot.toLedgerTransaction(
        orders: Map<String, OrderModel>
    ): CustomerLedgerTransaction? {
        val data = data ?: return null
        val orderId = (data["orderId"] as? String).orEmpty()
        return normalizeLedgerTransaction(
            id = id,
            typeRaw = data["type"] as? String,
            orderId = orderId,
            rawAmount = data["amount"].asDouble() ?: 0.0,
            storedDebt = data["debt"].asDouble(),
            balanceAfter = data["balanceAfter"].asDouble(),
            createdAt = data["createdAt"].asLong() ?: 0L,
            note = (data["note"] as? String).orEmpty(),
            orderTotal = orders[orderId]?.total
        )
    }
}
