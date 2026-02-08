package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.entities.sumOf
import com.feliapp.domain.model.local.OrderItem
import com.feliapp.domain.model.local.Product

class AddProductToOrderDraftUseCase {

    operator fun invoke(
        draft: OrderDraft,
        product: Product
    ): OrderDraft {

        val existingItem = draft.items.find { it.productId == product.id }

        val updatedItems = if (existingItem != null) {
            draft.items.map { item ->
                if (item.productId == product.id) {
                    val newQty = item.quantity + 1
                    item.copy(
                        quantity = newQty,
                        subtotal = newQty * item.unitPrice
                    )
                } else item
            }
        } else {
            draft.items + OrderItem(
                productId = product.id,
                barcode = product.barcode,
                branch = product.branch,
                article = product.article,
                unitPrice = product.price,
                quantity = 1,
                subtotal = product.price
            )
        }

        return draft.copy(
            items = updatedItems,
            total = updatedItems.sumOf { it.subtotal }
        )
    }
}
