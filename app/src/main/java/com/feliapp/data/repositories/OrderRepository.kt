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
        transaction: CustomerTransaction?
    ): Boolean {
        return orderService.payOrderWithTransaction(
            updatedOrder.toRemote(),
            amountPaid,
            transaction
        )
    }
}