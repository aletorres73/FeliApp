package com.feliapp.domain.interfaces

import com.feliapp.domain.entities.Page
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.OrderCreditNoteItem
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderQueryConfig
import kotlinx.coroutines.flow.Flow

interface OrderRepositoryInterface {

    fun observeOrders(): Flow<List<OrderModel>>

    suspend fun loadNextPage(config: OrderQueryConfig, isFirstPage: Boolean): Page<OrderModel>

    fun resetPagination()

    suspend fun payOrderWithTransaction(
        updatedOrder: OrderModel,
        amountPaid: Double,
        transaction: CustomerTransaction?,
        discountAmount: Double = 0.0
    ): Boolean

    suspend fun getRecentSalesByProduct(daysHistory: Int = 90): Map<String, Float>

    suspend fun getTreasuryAccounts(): List<TreasuryAccountOption> = emptyList()

    suspend fun cancelOrder(
        orderDocId: String,
        reason: String,
        returnStock: Boolean,
        depositDisposition: String?
    ): Boolean = false

    suspend fun updateOrderDelivery(
        orderDocId: String,
        deliveredQuantitiesByIndex: List<Double>
    ): Boolean = false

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
    ): Boolean = false

    suspend fun reopenOrderPaymentFromCreditNote(
        orderDocId: String,
        creditNoteId: String
    ): Boolean = false
}