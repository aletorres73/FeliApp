package com.feliapp.domain.interfaces

import com.feliapp.domain.entities.Page
import com.feliapp.domain.model.order.OrderFilter
import com.feliapp.domain.model.order.OrderModel
import kotlinx.coroutines.flow.Flow

interface OrderRepositoryInterface {

    fun observeOrders(): Flow<List<OrderModel>>

    suspend fun loadNextPage(filter: OrderFilter): Page<OrderModel>

    suspend fun updateOrder(id: String, orderModel: OrderModel): Boolean

    fun resetPagination()

}