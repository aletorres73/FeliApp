package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.entities.OrderStatus
import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.OrderModel
import javax.inject.Inject

class CommitOrderUseCase @Inject constructor(private val repository: OrderDraftRepository) {

    suspend operator fun invoke(
        draft: OrderDraft,
        status: OrderStatus,
        payed: Float
    ): Boolean {
        val order = OrderModel(
            id = "",
            items = draft.items,
            total = draft.total,
            payed = payed,
            createdAt = System.currentTimeMillis(),
            confirmedAt = System.currentTimeMillis(),
            status = status,
        )
        return repository.commitOrder(order)
    }
}


