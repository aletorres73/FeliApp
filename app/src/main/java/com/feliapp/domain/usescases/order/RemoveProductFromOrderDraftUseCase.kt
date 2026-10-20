package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.roundToNearest100
import com.feliapp.domain.entities.sumOf
import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.order.OrderDraft
import javax.inject.Inject

class RemoveProductFromOrderDraftUseCase @Inject constructor(
    private val repository: OrderDraftRepository
) {

    operator fun invoke(
        draft: OrderDraft,
        productId: String
    ) {

        val updatedItems = draft.items.filterNot {
            it.productId == productId
        }

        val subtotal = updatedItems.sumOf { it.subtotal }
        val total = roundToNearest100(subtotal.toInt())

        repository.update(
            draft.copy(
                items = updatedItems,
                subtotal = subtotal,
                total = total.toDouble()
            )
        )
    }
}
