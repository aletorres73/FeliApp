package com.feliapp.domain.model.finance

import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.product.Product

data class Supplier(
    val id: String = "",
    val name: String = "",
    val contact: String = "",
    val currentBalance: Double = 0.0
)

enum class PurchaseStatus { DRAFT, RECEIVED, CANCELLED }
enum class PurchasePayStatus { PENDING, PAID }
enum class PurchaseType { UNIT, BULK }
enum class DiscountType { PERCENT, AMOUNT }

data class PurchaseItem(
    val productId: String,
    val article: String,
    val branch: String,
    val quantity: Double,
    val saleWeight: Boolean,
    val bulks: Double = 0.0,
    val unitsPerBulk: Int? = null,
    val purchaseType: PurchaseType = PurchaseType.UNIT,
    val unitCost: Double,
    val bulkCost: Double? = null,
    val rawUnitCost: Double = unitCost,
    val discountType: DiscountType = DiscountType.AMOUNT,
    val discountValue: Double = 0.0,
    val subtotal: Double,
    val rawSubtotal: Double = subtotal,
    val previousCost: Double? = null
)

data class Purchase(
    val docId: String = "",
    val supplierId: String,
    val status: PurchaseStatus = PurchaseStatus.DRAFT,
    val items: List<PurchaseItem>,
    val totalDiscountType: DiscountType = DiscountType.AMOUNT,
    val totalDiscountValue: Double = 0.0,
    val total: Double,
    val payed: Double = 0.0,
    val debt: Double = total,
    val payStatus: PurchasePayStatus = PurchasePayStatus.PENDING,
    val paymentMethod: List<PaymentMethod>? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val receivedAt: Long? = null
)

enum class ExpenseCategory(val label: String) {
    SUPPLIER("Proveedor"), SUPPLIES("Insumos"), SALARY("Sueldos"), SERVICES("Servicios"), OTHER("Otros")
}

data class Expense(
    val id: String = "",
    val category: ExpenseCategory,
    val amount: Double,
    val paymentMethod: List<PaymentMethod>,
    val createdAt: Long = System.currentTimeMillis(),
    val note: String = "",
    val purchaseId: String? = null
)

data class TreasuryAccountOption(
    val id: String,
    val name: String,
    val type: String,
    val defaultMethods: List<String> = emptyList(),
    val sortOrder: Int = 0
)

enum class AppNotificationType(val label: String) {
    PRICE_UPDATE("Precios"), DEBT_ALERT("Deuda"), PURCHASE_DRAFT("Compras"),
    VOLUME_DISCOUNT("Descuento por volumen"), ESSENTIAL_STOCK_ALERT("Indispensables"),
    INFO("Información"), WARNING("Advertencia"), UNKNOWN("Otro")
}

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val type: AppNotificationType,
    val createdAt: Long,
    val read: Boolean,
    val actionRoute: String? = null
)

data class CustomerLedgerTransaction(
    val id: String,
    val orderId: String,
    val type: String,
    val amount: Double,
    val debt: Double?,
    val balanceAfter: Double?,
    val createdAt: Long,
    val note: String
)

data class CustomerLedger(
    val customer: Customer,
    val orders: List<OrderModel>,
    val transactions: List<CustomerLedgerTransaction>,
    val hasMoreOrders: Boolean = false,
    val hasMoreTransactions: Boolean = false
)

data class TopProductSales(
    val productId: String,
    val branch: String,
    val article: String,
    val quantity: Double,
    val total: Double
)

data class FinanceDashboard(
    val orderCount: Int,
    val salesTotal: Double,
    val cashIncome: Double,
    val transferIncome: Double,
    val pendingToCollect: Double,
    val cashExpenses: Double,
    val transferExpenses: Double,
    val expensesTotal: Double,
    val topProducts: List<TopProductSales>,
    val lowStockProducts: List<Product>,
    val internalConsumptionCount: Int = 0,
    val internalConsumptionTotal: Double = 0.0,
    val internalConsumptionAbsorbed: Double = 0.0,
    val internalConsumptionCollected: Double = 0.0,
    val internalConsumptionPending: Double = 0.0,
    val customerDiscountsTotal: Double = 0.0
) {
    val netCashFlow: Double get() = cashIncome + transferIncome - cashExpenses - transferExpenses
}
