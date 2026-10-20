package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.roundToNearest100
import com.feliapp.domain.entities.sumOf
import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.product.Product
import javax.inject.Inject

class AddProductToOrderDraftUseCase @Inject constructor(
    private val repository: OrderDraftRepository,
) {
    operator fun invoke(
        product: Product,
        current: OrderDraft,
        quantity: Float = 1f
    ) {

        val existingItem = current.items.find { it.productId == product.id }
        val normalizerPrice = if (product.saleWeight) 10 else 1

        val updatedItems = if (existingItem != null) {
            current.items.map { item ->
                if (item.productId == product.id) {
                    val newQty = item.quantity + quantity
                    val newTotal = newQty.toDouble() * item.unitPrice * normalizerPrice
                    item.copy(
                        quantity = newQty,
                        subtotal = newTotal
                    )
                } else item
            }
        } else {
            current.items + OrderItem(
                productId = product.id,
                branch = product.branch,
                article = product.article,
                unitPrice = product.price.toDouble(),
                quantity = quantity,
                subtotal = product.price.toDouble() * quantity.toDouble() * normalizerPrice
            )
        }

        val subtotal = updatedItems.sumOf { it.subtotal }
        val total = roundToNearest100(subtotal.toInt())

        repository.update(
            current.copy(
                items = updatedItems,
                subtotal = subtotal,
                total = total.toDouble()
            )
        )
    }
}
