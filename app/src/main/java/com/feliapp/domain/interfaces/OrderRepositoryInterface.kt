package com.feliapp.domain.interfaces

import com.feliapp.domain.model.OrderModel
import kotlinx.coroutines.flow.Flow

interface OrderRepositoryInterface {

    fun observeOrders(): Flow<List<OrderModel>>
}