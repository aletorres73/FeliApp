package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.entities.sumOf

class UpdateOrderItemQuantityUseCase {

    operator fun invoke(
        draft: OrderDraft,
        productId: String,
        newQuantity: Float
    ): OrderDraft {

        val updatedItems = draft.items
            .mapNotNull { item ->
                when {
                    item.productId != productId -> item
                    newQuantity <= 0 -> null
                    else -> item.copy(
                        quantity = newQuantity,
                        subtotal = newQuantity * item.unitPrice
                    )
                }
            }

        return draft.copy(
            items = updatedItems,
            total = updatedItems.sumOf { it.subtotal }
        )
    }
}
