package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderStatus
import javax.inject.Inject

class CommitOrderUseCase @Inject constructor(private val repository: OrderDraftRepository) {

    suspend operator fun invoke(
        draft: OrderDraft,
        status: OrderStatus,
        payStatus: OrderPayStatus,
        payed: Float,
        comment: String
    ): Boolean {
        val order = OrderModel(
            items = draft.items,
            total = draft.total,
            payed = payed,
            payStatus = payStatus,
            createdAt = System.currentTimeMillis(),
//            confirmedAt = System.currentTimeMillis(),
            status = status,
            comments = comment,
        )
        return repository.commitOrder(order)
    }
}


