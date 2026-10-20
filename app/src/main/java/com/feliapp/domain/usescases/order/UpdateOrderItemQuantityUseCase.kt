package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.sumOf
import com.feliapp.domain.model.order.OrderDraft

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
                        subtotal = newQuantity.toDouble() * item.unitPrice
                    )
                }
            }

        return draft.copy(
            items = updatedItems,
            total = updatedItems.sumOf { it.subtotal }
        )
    }
}
