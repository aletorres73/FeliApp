package com.feliapp.data.repositories

import com.feliapp.data.remote.toDomain
import com.feliapp.data.service.OrderService
import com.feliapp.domain.entities.Page
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.toRemote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OrderRepository @Inject constructor(
    private val orderService: OrderService
) : OrderRepositoryInterface {
    override fun observeOrders(): Flow<List<OrderModel>> {
        return orderService.observeOrders().map { remoteOrders ->
            remoteOrders.map { it.toDomain() }
        }
    }

    override suspend fun loadNextPage(): Page<OrderModel> {
        val result = orderService.loadNextPage()
        return Page(
            items = result.items.map { it.toDomain() },
            hasMore = result.hasMore
        )
    }

    override suspend fun updateOrder(id: Int, orderModel: OrderModel): Boolean {
        return orderService.updateOrder(id, orderModel.toRemote())
    }

    override fun resetPagination() {
        orderService.resetPagination()
    }
}