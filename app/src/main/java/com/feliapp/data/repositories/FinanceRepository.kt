package com.feliapp.data.repositories

import com.feliapp.data.remote.toRemoteProduct
import com.feliapp.data.service.FirebaseService
import com.feliapp.data.service.TreasuryAccountResolver
import com.feliapp.di.ApplicationScope
import com.feliapp.domain.interfaces.CustomerRepositoryInterface
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerProfileUpdate
import com.feliapp.domain.model.customers.isGenericInternalProfile
import com.feliapp.domain.model.customers.isInternal
import com.feliapp.domain.model.finance.AppNotification
import com.feliapp.domain.model.finance.AppNotificationType
import com.feliapp.domain.model.finance.CustomerLedger
import com.feliapp.domain.model.finance.Expense
import com.feliapp.domain.model.finance.ExpenseCategory
import com.feliapp.domain.model.finance.FinanceDashboard
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseItem
import com.feliapp.domain.model.finance.PurchasePayStatus
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.PurchaseType
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.finance.TopProductSales
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.model.order.isAbsorbedInternal
import com.feliapp.domain.model.order.isInternalConsumption
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.services.DEFAULT_PRICE_HISTORY_MONTHS
import com.feliapp.domain.services.getWindowStartTimestamp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.round
import com.feliapp.data.remote.toDomain as productToDomain
import com.feliapp.data.repositories.CustomerRepository.Companion.toDomain as customerToDomain
import com.feliapp.data.service.toDomain as orderToDomain

@Singleton
class FinanceRepository @Inject constructor(
    firebase: FirebaseService,
    private val customerRepository: CustomerRepositoryInterface,
    private val treasuryAccountResolver: TreasuryAccountResolver,
    @ApplicationScope private val externalScope: CoroutineScope
) {
    private val db: FirebaseFirestore = firebase.getFirebaseService()

    private var cachedSuppliers: List<Supplier>? = null
    private var cachedReceivedPurchases12m: List<Purchase>? = null

    suspend fun getCustomers(forceRefresh: Boolean = false): List<Customer> =
        customerRepository.getCustomers(forceRefresh = forceRefresh)

    suspend fun getCustomerLedger(
        customer: Customer,
        ordersLimit: Int = 20,
        transactionsLimit: Int = 20,
        onlyPending: Boolean = false
    ): CustomerLedger = customerRepository.getCustomerLedger(
        customer = customer,
        ordersLimit = ordersLimit,
        transactionsLimit = transactionsLimit,
        onlyPending = onlyPending
    )

    suspend fun saveCustomer(customer: Customer): String {
        val cleanId = customer.id?.trim().orEmpty()
        return if (cleanId.isEmpty()) {
            customerRepository.saveClient(customer)
        } else {
            customerRepository.updateCustomerProfile(
                id = cleanId,
                profile = CustomerProfileUpdate(
                    name = customer.name,
                    lastname = customer.lastname,
                    phone = customer.phone,
                    address = customer.address
                )
            )
            cleanId
        }
    }

    suspend fun getSuppliers(forceRefresh: Boolean = false): List<Supplier> {
        if (!forceRefresh && cachedSuppliers != null) {
            return cachedSuppliers!!
        }
        val result = db.collection("suppliers").get().await().documents
            .map { document ->
                val data = document.data.orEmpty()
                Supplier(
                    id = document.id,
                    name = data["name"] as? String ?: "",
                    contact = data["contact"] as? String ?: "",
                    currentBalance = data["currentBalance"].asDouble() ?: 0.0
                )
            }.sortedBy { it.name.lowercase() }
        cachedSuppliers = result
        return result
    }

    suspend fun getProducts(): List<Product> = db.collection("products").get().await().documents
        .map { it.toRemoteProduct().productToDomain() }
        .sortedBy { it.article.lowercase() }

    suspend fun getPurchases(): List<Purchase> = db.collection("purchases").get().await().documents
        .mapNotNull { it.toPurchase() }
        .sortedByDescending(Purchase::createdAt)

    suspend fun getReceivedPurchasesLast12Months(forceRefresh: Boolean = false): List<Purchase> {
        if (!forceRefresh) {
            cachedReceivedPurchases12m?.let { return it }
        }
        val sinceMs = getWindowStartTimestamp(DEFAULT_PRICE_HISTORY_MONTHS)
        val loaded = try {
            db.collection("purchases")
                .whereGreaterThanOrEqualTo("createdAt", sinceMs)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .await()
                .documents
                .mapNotNull { it.toPurchase() }
        } catch (_: Exception) {
            getPurchases()
        }
        val received = loaded.filter { purchase ->
            val effectiveDate = purchase.receivedAt?.takeIf { it > 0L } ?: purchase.createdAt
            purchase.status == PurchaseStatus.RECEIVED && effectiveDate >= sinceMs
        }
        cachedReceivedPurchases12m = received
        return received
    }

    suspend fun getPurchasesForSupplier(
        supplierId: String,
        limit: Int = 10
    ): Pair<List<Purchase>, Boolean> {
        require(supplierId.isNotBlank()) { "El proveedor no es válido." }
        val snapshot = db.collection("purchases")
            .whereEqualTo("supplierId", supplierId)
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit((limit + 1).toLong())
            .get().await()

        val documents = snapshot.documents
        val hasMore = documents.size > limit
        val purchasesToMap = documents.take(limit)
        val purchases = purchasesToMap.mapNotNull { it.toPurchase() }
        return Pair(purchases, hasMore)
    }

    suspend fun saveSupplier(supplier: Supplier): String {
        require(supplier.name.isNotBlank()) { "El nombre del proveedor es obligatorio." }
        val ref = if (supplier.id.isBlank()) db.collection("suppliers").document()
        else db.collection("suppliers").document(supplier.id)
        val values = mapOf("name" to supplier.name.trim(), "contact" to supplier.contact.trim())
        if (supplier.id.isBlank()) {
            ref.set(values + ("currentBalance" to 0.0)).await()
        } else {
            ref.update(values).await()
        }
        cachedSuppliers = null // Invalida el cache
        return ref.id
    }

    suspend fun savePurchaseDraft(purchase: Purchase): String {
        validatePurchase(purchase, allowPayment = false)
        val ref = if (purchase.docId.isBlank()) db.collection("purchases").document()
        else db.collection("purchases").document(purchase.docId)
        val draft = purchase.copy(
            docId = ref.id,
            status = PurchaseStatus.DRAFT,
            payed = 0.0,
            debt = purchase.total,
            payStatus = PurchasePayStatus.PENDING,
            paymentMethod = null,
            receivedAt = null
        )
        return db.runTransaction { transaction ->
            val current = transaction.get(ref)
            if (current.exists() && current.getString("status")?.uppercase() != "DRAFT") {
                throw IllegalStateException("Solo se pueden editar borradores de compra.")
            }
            if (current.exists()) {
                transaction.set(ref, draft.toFirestoreMap(), SetOptions.merge())
            } else {
                transaction.set(ref, draft.toFirestoreMap())
            }
            ref.id
        }.await().also {
            cachedReceivedPurchases12m = null
        }
    }

    suspend fun deletePurchaseDraft(purchaseId: String) {
        require(purchaseId.isNotBlank()) { "El borrador no tiene identificador." }
        val ref = db.collection("purchases").document(purchaseId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            if (!snapshot.exists()) throw IllegalStateException("No se encontr? el borrador.")
            if (snapshot.getString("status")?.uppercase() != "DRAFT") {
                throw IllegalStateException("Solo se pueden eliminar borradores.")
            }
            transaction.delete(ref)
        }.await()
        cachedReceivedPurchases12m = null
    }

    suspend fun confirmPurchase(purchase: Purchase): String {
        validatePurchase(purchase, allowPayment = true)
        val purchaseRef = if (purchase.docId.isBlank()) db.collection("purchases").document()
        else db.collection("purchases").document(purchase.docId)
        val supplierRef = db.collection("suppliers").document(purchase.supplierId)
        val groupedItems = purchase.items.groupBy(PurchaseItem::productId)
        val productRefs = groupedItems.keys.associateWith { db.collection("products").document(it) }
        val expenseRef = if (purchase.payed > 0.0) db.collection("expenses").document() else null
        val paymentDate = purchase.receivedAt?.takeIf { it > 0 } ?: System.currentTimeMillis()
        val resolvedPayments = treasuryAccountResolver.attachDefaultAccounts(purchase.paymentMethod)
        val received = purchase.copy(
            docId = purchaseRef.id,
            status = PurchaseStatus.RECEIVED,
            debt = money(purchase.total - purchase.payed),
            payStatus = if (purchase.total - purchase.payed <= 0.0) PurchasePayStatus.PAID else PurchasePayStatus.PENDING,
            paymentMethod = resolvedPayments,
            receivedAt = paymentDate
        )

        val resultId = db.runTransaction { transaction ->
            val existing = transaction.get(purchaseRef)
            val supplierSnapshot = transaction.get(supplierRef)
            val products = productRefs.mapValues { (_, ref) -> transaction.get(ref) }
            if (existing.exists()) {
                if (existing.getString("status")?.uppercase() != "DRAFT") {
                    throw IllegalStateException("Solo se pueden confirmar borradores de compra.")
                }
                if (existing.getString("supplierId") != purchase.supplierId) {
                    throw IllegalArgumentException("El proveedor no coincide con el borrador.")
                }
            }
            if (!supplierSnapshot.exists()) throw IllegalStateException("No se encontró el proveedor.")
            products.forEach { (productId, snapshot) ->
                if (!snapshot.exists()) throw IllegalStateException("No se encontró el producto $productId.")
            }

            if (existing.exists()) {
                transaction.set(purchaseRef, received.toFirestoreMap(), SetOptions.merge())
            } else {
                transaction.set(purchaseRef, received.toFirestoreMap())
            }
            if (abs(received.debt) > 0.001) {
                transaction.update(
                    supplierRef,
                    "currentBalance",
                    FieldValue.increment(received.debt)
                )
            }
            groupedItems.forEach { (productId, entries) ->
                val lastItem = entries.last()
                val stockField = if (lastItem.saleWeight) "peso" else "stock"
                val quantity = entries.sumOf(PurchaseItem::quantity)
                val stockIncrement = if (lastItem.saleWeight) {
                    FieldValue.increment(quantity)
                } else {
                    FieldValue.increment(quantity.toLong())
                }
                val data = mutableMapOf<String, Any>(
                    "costo" to lastItem.unitCost,
                    "cost" to lastItem.unitCost,
                    "costChangeSource" to "PURCHASE",
                    "updatedAt" to System.currentTimeMillis(),
                    "lastSupplierId" to purchase.supplierId,
                    stockField to stockIncrement
                )
                lastItem.unitsPerBulk?.let { data["unitsPerBulk"] = it }
                if (lastItem.purchaseType == PurchaseType.BULK) lastItem.bulkCost?.let {
                    data["bulkCost"] = it
                }
                transaction.update(productRefs.getValue(productId), data)
            }
            expenseRef?.let { ref ->
                transaction.set(
                    ref, mapOf(
                        "category" to ExpenseCategory.SUPPLIER.name,
                        "amount" to purchase.payed,
                        "paymentMethod" to received.paymentMethod.orEmpty()
                            .map { it.toFirestoreMap() },
                        "createdAt" to paymentDate,
                        "note" to "Compra ${purchaseRef.id} - proveedor ${
                            supplierSnapshot.getString(
                                "name"
                            ).orEmpty()
                        }",
                        "purchaseId" to purchaseRef.id
                    )
                )
            }
            purchaseRef.id
        }.await()
        cachedSuppliers = null
        cachedReceivedPurchases12m = null
        return resultId
    }

    suspend fun registerPurchasePayment(
        purchaseId: String,
        supplierId: String,
        amount: Double,
        paymentMethods: List<PaymentMethod>,
        paymentDate: Long = System.currentTimeMillis()
    ) {
        require(purchaseId.isNotBlank() && supplierId.isNotBlank()) { "Compra o proveedor inválido." }
        validatePayments(amount, paymentMethods)
        val resolvedMethods =
            treasuryAccountResolver.attachDefaultAccounts(paymentMethods).orEmpty()
        val purchaseRef = db.collection("purchases").document(purchaseId)
        val supplierRef = db.collection("suppliers").document(supplierId)
        val expenseRef = db.collection("expenses").document()
        db.runTransaction { transaction ->
            val purchaseSnapshot = transaction.get(purchaseRef)
            val supplierSnapshot = transaction.get(supplierRef)
            if (!purchaseSnapshot.exists()) throw IllegalStateException("Compra no encontrada.")
            if (!supplierSnapshot.exists()) throw IllegalStateException("Proveedor no encontrado.")
            val purchase = purchaseSnapshot.toPurchase()
                ?: throw IllegalStateException("La compra no es válida.")
            if (purchase.supplierId != supplierId) throw IllegalArgumentException("La compra no pertenece a este proveedor.")
            if (purchase.status != PurchaseStatus.RECEIVED) {
                throw IllegalStateException("La compra debe estar recepcionada.")
            }
            if (amount > purchase.debt + 0.009) {
                throw IllegalArgumentException("El pago supera la deuda pendiente de la compra.")
            }
            val newPaid = money(purchase.payed + amount)
            val newDebt = money((purchase.total - newPaid).coerceAtLeast(0.0))
            transaction.update(
                purchaseRef, mapOf(
                    "payed" to newPaid,
                    "debt" to newDebt,
                    "payStatus" to if (newDebt <= 0.0) PurchasePayStatus.PAID.name else PurchasePayStatus.PENDING.name,
                    "paymentMethod" to ((purchase.paymentMethod.orEmpty() + resolvedMethods).map { it.toFirestoreMap() })
                )
            )
            transaction.update(supplierRef, "currentBalance", FieldValue.increment(-amount))
            transaction.set(
                expenseRef, mapOf(
                    "category" to ExpenseCategory.SUPPLIER.name,
                    "amount" to amount,
                    "paymentMethod" to resolvedMethods.map { it.toFirestoreMap() },
                    "createdAt" to (paymentDate.takeIf { it > 0 } ?: System.currentTimeMillis()),
                    "note" to "Pago de compra $purchaseId",
                    "purchaseId" to purchaseId
                )
            )
        }.await()
        cachedSuppliers = null
        cachedReceivedPurchases12m = null
    }

    suspend fun getTreasuryAccounts(): List<TreasuryAccountOption> =
        treasuryAccountResolver.getAccountOptions()

    suspend fun getExpenses(): List<Expense> = db.collection("expenses").get().await().documents
        .mapNotNull { it.toExpense() }
        .sortedByDescending(Expense::createdAt)

    suspend fun saveExpense(expense: Expense): String {
        require(expense.amount > 0.0) { "El gasto debe ser mayor que cero." }
        validatePayments(expense.amount, expense.paymentMethod)
        val resolvedMethods =
            treasuryAccountResolver.attachDefaultAccounts(expense.paymentMethod).orEmpty()
        val ref = db.collection("expenses").document()
        ref.set(expense.copy(paymentMethod = resolvedMethods).toFirestoreMap()).await()
        return ref.id
    }

    suspend fun updateExpense(expense: Expense) {
        require(expense.id.isNotBlank()) { "El gasto no tiene identificador." }
        require(expense.amount > 0.0) { "El gasto debe ser mayor que cero." }
        validatePayments(expense.amount, expense.paymentMethod)
        val resolvedMethods =
            treasuryAccountResolver.attachDefaultAccounts(expense.paymentMethod).orEmpty()
        db.collection("expenses")
            .document(expense.id)
            .update(
                mapOf(
                    "category" to expense.category.name,
                    "amount" to expense.amount,
                    "paymentMethod" to resolvedMethods.map { it.toFirestoreMap() },
                    "note" to expense.note,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
    }

    suspend fun deleteExpense(expenseId: String) {
        require(expenseId.isNotBlank()) { "El gasto no tiene identificador." }
        db.collection("expenses").document(expenseId).delete().await()
    }

    private val notificationsSharedFlow: Flow<List<AppNotification>> by lazy {
        callbackFlow {
            val listener = db.collection("notifications")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val notifications = snapshot?.documents
                        ?.mapNotNull { it.toNotification() }
                        ?.sortedByDescending { it.createdAt }
                        ?: emptyList()
                    trySend(notifications)
                }
            awaitClose { listener.remove() }
        }.shareIn(
            scope = externalScope,
            started = SharingStarted.WhileSubscribed(5000),
            replay = 1
        )
    }

    fun observeNotifications(): Flow<List<AppNotification>> = notificationsSharedFlow

    suspend fun getNotifications(): List<AppNotification> =
        db.collection("notifications").get().await().documents
            .mapNotNull { it.toNotification() }
            .sortedByDescending(AppNotification::createdAt)

    suspend fun markNotificationRead(id: String) {
        require(id.isNotBlank()) { "La notificaci?n no tiene identificador." }
        db.collection("notifications").document(id).update("read", true).await()
    }

    suspend fun deleteNotification(id: String) {
        require(id.isNotBlank()) { "La notificaci?n no tiene identificador." }
        db.collection("notifications").document(id).delete().await()
    }

    suspend fun clearNotifications() {
        val references = db.collection("notifications").get().await().documents.map { it.reference }
        references.chunked(450).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { reference -> batch.delete(reference) }
            batch.commit().await()
        }
    }

    suspend fun getDashboard(startAt: Long, endAt: Long): FinanceDashboard {
        require(startAt <= endAt) { "El per?odo de consulta no es v?lido." }
        val orders = db.collection("orders")
            .whereEqualTo("status", "CONFIRMED")
            .whereGreaterThanOrEqualTo("createdAt", startAt)
            .whereLessThanOrEqualTo("createdAt", endAt)
            .orderBy("createdAt")
            .get().await().documents.map { it.orderToDomain() }
        val expenses = db.collection("expenses")
            .whereGreaterThanOrEqualTo("createdAt", startAt)
            .whereLessThanOrEqualTo("createdAt", endAt)
            .orderBy("createdAt")
            .get().await().documents.mapNotNull { it.toExpense() }
        val products = getProducts()
        val customersById = runCatching {
            db.collection("customers").get().await().documents
                .mapNotNull { it.customerToDomain() }
                .filter { !it.id.isNullOrBlank() }
                .associateBy { it.id!!.trim() }
        }.getOrDefault(emptyMap())
        val normalizedOrders = orders.map { order ->
            if (order.isInternalConsumption()) return@map order
            val clientId = order.client?.trim().orEmpty()
            val customer =
                if (clientId.isNotEmpty() && clientId != "0") customersById[clientId] else null
            when {
                customer != null && customer.isGenericInternalProfile() -> order.copy(
                    pricingMode = "INTERNAL_COST",
                    internalSettlement = "ABSORBED"
                )

                customer != null && customer.isInternal() -> order.copy(
                    pricingMode = "INTERNAL_COST"
                )

                else -> order
            }
        }
        val commercialOrders = normalizedOrders.filterNot(OrderModel::isInternalConsumption)
        val internalOrders = normalizedOrders.filter(OrderModel::isInternalConsumption)
        val absorbedInternalOrders = internalOrders.filter(OrderModel::isAbsorbedInternal)
        val recoverableInternalOrders = internalOrders.filterNot(OrderModel::isAbsorbedInternal)
        val methods = commercialOrders.flatMap { it.paymentMethod.orEmpty() }
        val expenseMethods = expenses.flatMap(Expense::paymentMethod)
        val topProducts = commercialOrders.flatMap(OrderModel::items)
            .groupBy { it.productId.ifBlank { it.article } }
            .map { (id, items) ->
                TopProductSales(
                    productId = id,
                    branch = items.first().branch,
                    article = items.first().article,
                    quantity = items.sumOf { it.quantity.toDouble() },
                    total = items.sumOf { it.subtotal }
                )
            }
            .sortedByDescending(TopProductSales::total)
            .take(10)
        return FinanceDashboard(
            orderCount = commercialOrders.size,
            salesTotal = commercialOrders.sumOf(OrderModel::total),
            cashIncome = methods.filter { it.type == PaymentType.CASH }
                .sumOf(PaymentMethod::amount),
            transferIncome = methods.filter { it.type == PaymentType.TRANSFER }
                .sumOf(PaymentMethod::amount),
            pendingToCollect = commercialOrders.sumOf { (it.total - it.payed).coerceAtLeast(0.0) },
            cashExpenses = expenseMethods.filter { it.type == PaymentType.CASH }
                .sumOf(PaymentMethod::amount),
            transferExpenses = expenseMethods.filter { it.type == PaymentType.TRANSFER }
                .sumOf(PaymentMethod::amount),
            expensesTotal = expenses.sumOf(Expense::amount),
            topProducts = topProducts,
            lowStockProducts = products.filter { it.active && it.stockLevel() != StockLevel.OK }
                .sortedBy { if (it.saleWeight) it.weight else it.stock.toFloat() },
            internalConsumptionCount = internalOrders.size,
            internalConsumptionTotal = internalOrders.sumOf(OrderModel::total),
            internalConsumptionAbsorbed = absorbedInternalOrders.sumOf(OrderModel::total),
            internalConsumptionCollected = recoverableInternalOrders.sumOf {
                it.payed.coerceAtMost(
                    it.total
                ).coerceAtLeast(0.0)
            },
            internalConsumptionPending = recoverableInternalOrders.sumOf {
                (it.total - it.payed).coerceAtLeast(
                    0.0
                )
            },
            customerDiscountsTotal = commercialOrders.sumOf {
                it.pricing?.customerDiscount ?: it.customerDiscount ?: 0.0
            }
        )
    }

    private fun validatePurchase(purchase: Purchase, allowPayment: Boolean) {
        require(purchase.supplierId.isNotBlank()) { "Selecciona un proveedor." }
        require(purchase.items.isNotEmpty()) { "La compra no tiene artículos." }
        val itemTotal = money(purchase.items.sumOf(PurchaseItem::subtotal))
        val discountVal = purchase.totalDiscountValue.coerceAtLeast(0.0)
        val discountAmount =
            if (purchase.totalDiscountType == com.feliapp.domain.model.finance.DiscountType.PERCENT) {
                money(itemTotal * (discountVal.coerceAtMost(100.0) / 100.0))
            } else {
                money(discountVal.coerceAtMost(itemTotal))
            }
        val expectedTotal = money((itemTotal - discountAmount).coerceAtLeast(0.0))
        require(
            purchase.total >= 0.0 && abs(expectedTotal - money(purchase.total)) < 0.011 &&
                    purchase.items.all {
                        it.quantity > 0.0 && it.unitCost >= 0.0 &&
                                (it.saleWeight || it.quantity == it.quantity.toLong().toDouble())
                    }
        ) {
            "La compra debe incluir cantidades, costos y total válidos."
        }
        if (!allowPayment) return
        require(purchase.payed >= 0.0) { "El pago debe ser mayor o igual a cero." }
        if (purchase.payed > 0.0) validatePayments(purchase.payed, purchase.paymentMethod.orEmpty())
    }

    private fun validatePayments(amount: Double, methods: List<PaymentMethod>) {
        val validMethods = methods.filter { it.amount > 0.0 }
        val methodTotal = validMethods.sumOf(PaymentMethod::amount)
        require(amount > 0.0 && abs(methodTotal - amount) < 0.011) {
            "El importe y los medios de pago no coinciden."
        }
    }

    private fun Purchase.toFirestoreMap(): Map<String, Any?> = mapOf(
        "docId" to docId,
        "supplierId" to supplierId,
        "status" to status.name,
        "items" to items.map { it.toFirestoreMap() },
        "totalDiscountType" to totalDiscountType.name,
        "totalDiscountValue" to totalDiscountValue,
        "total" to total,
        "payed" to payed,
        "debt" to debt,
        "payStatus" to payStatus.name,
        "paymentMethod" to paymentMethod?.map { it.toFirestoreMap() },
        "createdAt" to createdAt,
        "receivedAt" to receivedAt
    )

    private fun PurchaseItem.toFirestoreMap(): Map<String, Any?> = mapOf(
        "productId" to productId,
        "article" to article,
        "branch" to branch,
        "quantity" to quantity,
        "saleWeight" to saleWeight,
        "bulks" to bulks,
        "unitsPerBulk" to unitsPerBulk,
        "purchaseType" to purchaseType.name,
        "unitCost" to unitCost,
        "bulkCost" to bulkCost,
        "rawUnitCost" to rawUnitCost,
        "rawSubtotal" to rawSubtotal,
        "discountType" to discountType.name,
        "discountValue" to discountValue,
        "subtotal" to subtotal,
        "previousCost" to previousCost
    )

    private fun Expense.toFirestoreMap(): Map<String, Any?> = mapOf(
        "category" to category.name,
        "amount" to amount,
        "paymentMethod" to paymentMethod.map { it.toFirestoreMap() },
        "createdAt" to createdAt,
        "note" to note,
        "purchaseId" to purchaseId
    )

    private fun PaymentMethod.toFirestoreMap(): Map<String, Any> = buildMap {
        put("type", type.name)
        put("amount", amount)
        accountId?.trim()?.takeIf(String::isNotEmpty)?.let { put("accountId", it) }
    }

    private fun DocumentSnapshot.toPurchase(): Purchase? {
        val data = data ?: return null
        val items = (data["items"] as? List<*>)?.mapNotNull { value ->
            val item = value as? Map<*, *> ?: return@mapNotNull null
            val productId = item["productId"] as? String ?: return@mapNotNull null
            val unitCost = item["unitCost"].asDouble() ?: 0.0
            val subtotal = item["subtotal"].asDouble() ?: 0.0
            PurchaseItem(
                productId = productId,
                article = item["article"] as? String ?: "Producto",
                branch = item["branch"] as? String ?: "",
                quantity = item["quantity"].asDouble() ?: 0.0,
                saleWeight = item["saleWeight"] as? Boolean ?: false,
                bulks = item["bulks"].asDouble() ?: 0.0,
                unitsPerBulk = item["unitsPerBulk"].asLong()?.toInt(),
                purchaseType = enumValueOrDefault(item["purchaseType"], PurchaseType.UNIT),
                unitCost = unitCost,
                bulkCost = item["bulkCost"].asDouble(),
                rawUnitCost = item["rawUnitCost"].asDouble() ?: unitCost,
                discountType = enumValueOrDefault(
                    item["discountType"],
                    com.feliapp.domain.model.finance.DiscountType.AMOUNT
                ),
                discountValue = item["discountValue"].asDouble() ?: 0.0,
                subtotal = subtotal,
                rawSubtotal = item["rawSubtotal"].asDouble() ?: subtotal,
                previousCost = item["previousCost"].asDouble()
            )
        }.orEmpty()
        val total = data["total"].asDouble() ?: 0.0
        val payed = data["payed"].asDouble() ?: 0.0
        val debt = data["debt"].asDouble() ?: (total - payed).coerceAtLeast(0.0)
        return Purchase(
            docId = id,
            supplierId = data["supplierId"] as? String ?: return null,
            status = enumValueOrDefault(data["status"], PurchaseStatus.RECEIVED),
            items = items,
            totalDiscountType = enumValueOrDefault(
                data["totalDiscountType"],
                com.feliapp.domain.model.finance.DiscountType.AMOUNT
            ),
            totalDiscountValue = data["totalDiscountValue"].asDouble() ?: 0.0,
            total = total,
            payed = payed,
            debt = debt,
            payStatus = enumValueOrDefault(
                data["payStatus"],
                if (debt <= 0.0) PurchasePayStatus.PAID else PurchasePayStatus.PENDING
            ),
            paymentMethod = data["paymentMethod"].toPaymentMethods(payed),
            createdAt = data["createdAt"].asLong() ?: 0L,
            receivedAt = data["receivedAt"].asLong()
        )
    }

    private fun DocumentSnapshot.toExpense(): Expense? {
        val data = data ?: return null
        return Expense(
            id = id,
            category = enumValueOrDefault(data["category"], ExpenseCategory.OTHER),
            amount = data["amount"].asDouble() ?: 0.0,
            paymentMethod = data["paymentMethod"].toPaymentMethods(data["amount"].asDouble() ?: 0.0)
                .orEmpty(),
            createdAt = data["createdAt"].asLong() ?: 0L,
            note = data["note"] as? String ?: "",
            purchaseId = data["purchaseId"] as? String
        )
    }

    private fun DocumentSnapshot.toNotification(): AppNotification? {
        val data = data ?: return null
        return AppNotification(
            id = id,
            title = data["title"] as? String ?: "Notificaci?n",
            message = data["message"] as? String ?: "",
            type = enumValueOrDefault(data["type"], AppNotificationType.UNKNOWN),
            createdAt = data["createdAt"].asLong() ?: 0L,
            read = data["read"] as? Boolean ?: false,
            actionRoute = data["actionRoute"] as? String
        )
    }

    private fun Any?.toPaymentMethods(fallbackAmount: Double = 0.0): List<PaymentMethod>? =
        when (this) {
            is String -> listOf(PaymentMethod(type = paymentType(this), amount = fallbackAmount))
            is List<*> -> mapNotNull { raw ->
                val map = raw as? Map<*, *> ?: return@mapNotNull null
                PaymentMethod(
                    type = paymentType(map["type"] as? String),
                    amount = map["amount"].asDouble() ?: 0.0,
                    accountId = (map["accountId"] as? String)?.trim()?.takeIf(String::isNotEmpty)
                )
            }

            else -> null
        }

    private fun paymentType(raw: String?): PaymentType = when (raw?.uppercase()) {
        "TRANSFER" -> PaymentType.TRANSFER
        "QR" -> PaymentType.QR
        "CARD" -> PaymentType.CARD
        "MIXED" -> PaymentType.MIXED
        else -> PaymentType.CASH
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: Any?, default: T): T =
        (value as? String)?.uppercase()
            ?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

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

    private fun money(value: Double): Double = round(value * 100.0) / 100.0
}
