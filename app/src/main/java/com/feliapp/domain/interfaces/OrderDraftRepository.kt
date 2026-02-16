package com.feliapp.domain.interfaces

import com.feliapp.domain.entities.OrderDraft
import kotlinx.coroutines.flow.Flow

interface OrderDraftRepository {
    fun observe(): Flow<OrderDraft>

    fun update(newDraft: OrderDraft)

    fun clearOrder()

}