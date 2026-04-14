package com.feliapp.data.repositories

import android.util.Log
import com.feliapp.data.service.OrderService
import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.toRemote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InMemoryOrderDraftRepository @Inject constructor(
    private val service: OrderService

) : OrderDraftRepository {

    private val draft = MutableStateFlow(OrderDraft())

    override fun observe(): Flow<OrderDraft> = draft

    override fun update(newDraft: OrderDraft) {
        draft.value = newDraft
    }

    override fun clearOrder() {
        draft.value = OrderDraft()
    }

    override suspend fun commitOrder(order: OrderModel): Boolean {
        Log.i("InMemoryOrderDraftRepository", "commitOrder: $order")
        return service.commitOrder(order.toRemote())
    }

    override suspend fun commitWhitTransaction(
        order: OrderModel,
        transaction: CustomerTransaction?
    ): Boolean {
        return service.commitOrderWithTransaction(order.toRemote(), transaction)
    }
}
