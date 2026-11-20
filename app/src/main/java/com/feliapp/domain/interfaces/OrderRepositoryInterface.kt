package com.feliapp.domain.interfaces

import com.feliapp.domain.entities.Page
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderQueryConfig
import kotlinx.coroutines.flow.Flow

interface OrderRepositoryInterface {

    fun observeOrders(): Flow<List<OrderModel>>

    suspend fun loadNextPage(config: OrderQueryConfig, isFirstPage: Boolean): Page<OrderModel>

    suspend fun updateOrder(id: String, orderModel: OrderModel): Boolean

    fun resetPagination()

    suspend fun payOrderWithTransaction(
        updatedOrder: OrderModel,
        amountPaid: Double,
        transaction: CustomerTransaction?,
        discountAmount: Double = 0.0
    ): Boolean

    suspend fun getRecentSalesByProduct(daysHistory: Int = 90): Map<String, Float>
}