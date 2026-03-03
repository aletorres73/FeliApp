package com.feliapp.data.repositories

import com.feliapp.data.remote.toDomain
import com.feliapp.data.service.OrderService
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.OrderModel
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
}