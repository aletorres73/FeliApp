package com.feliapp.data.repositories

import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.interfaces.OrderDraftRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InMemoryOrderDraftRepository @Inject constructor() : OrderDraftRepository {

    private val draft = MutableStateFlow(OrderDraft())

    override fun observe(): Flow<OrderDraft> = draft

    override fun update(newDraft: OrderDraft) {
        draft.value = newDraft
    }

    override fun clearOrder() {
        draft.value = OrderDraft()
    }
}
