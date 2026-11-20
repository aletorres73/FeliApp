package com.feliapp.data.repositories

import com.feliapp.data.service.OrderService
import com.feliapp.domain.entities.Page
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderQueryConfig
import com.feliapp.domain.model.order.toRemote
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OrderRepository @Inject constructor(
    private val orderService: OrderService
) : OrderRepositoryInterface {

    private var cachedSalesMap: Map<String, Float>? = null
    private var lastFetchTimestamp: Long = 0L
    private val cacheDurationMs = 5 * 60 * 1000L // 5 minutos

    override fun observeOrders(): Flow<List<OrderModel>> {
        return orderService.observeOrders()
    }

    override suspend fun loadNextPage(
        config: OrderQueryConfig,
        isFirstPage: Boolean
    ): Page<OrderModel> {
        val result = orderService.loadNextPage(config, isFirstPage)
        return Page(
            items = result.items,
            hasMore = result.hasMore
        )
    }

    override suspend fun updateOrder(id: String, orderModel: OrderModel): Boolean {
        return orderService.updateOrder(id, orderModel.toRemote())
    }

    override fun resetPagination() {
        orderService.resetPagination()
    }

    override suspend fun payOrderWithTransaction(
        updatedOrder: OrderModel,
        amountPaid: Double,
        transaction: CustomerTransaction?,
        discountAmount: Double
    ): Boolean {
        return orderService.payOrderWithTransaction(
            updatedOrder.toRemote(),
            amountPaid,
            transaction,
            discountAmount
        )
    }

    override suspend fun getRecentSalesByProduct(daysHistory: Int): Map<String, Float> {
        val now = System.currentTimeMillis()
        val cached = cachedSalesMap
        if (cached != null && (now - lastFetchTimestamp) < cacheDurationMs) {
            return cached
        }
        val result = orderService.getRecentSalesByProduct(daysHistory)
        cachedSalesMap = result
        lastFetchTimestamp = now
        return result
    }
}