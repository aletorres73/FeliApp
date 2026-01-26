package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.entities.sumOf

class RemoveProductFromOrderDraftUseCase {

    operator fun invoke(
        draft: OrderDraft,
        productId: String
    ): OrderDraft {

        val updatedItems = draft.items.filterNot {
            it.productId == productId
        }

        return draft.copy(
            items = updatedItems,
            total = updatedItems.sumOf { it.subtotal }
        )
    }
}
