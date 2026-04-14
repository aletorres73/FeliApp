package com.feliapp.domain.interfaces

import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderModel
import kotlinx.coroutines.flow.Flow

interface OrderDraftRepository {
    fun observe(): Flow<OrderDraft>

    fun update(newDraft: OrderDraft)

    fun clearOrder()

    suspend fun commitOrder(order: OrderModel): Boolean

    suspend fun commitWhitTransaction(order: OrderModel, transaction: CustomerTransaction?): Boolean

}