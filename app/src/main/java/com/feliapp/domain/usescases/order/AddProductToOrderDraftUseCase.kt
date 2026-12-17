package com.feliapp.domain.usescases.order

import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import javax.inject.Inject

class AddProductToOrderDraftUseCase @Inject constructor(
    private val updatePricing: UpdateOrderDraftPricingUseCase
) {
    operator fun invoke(
        product: Product,
        current: OrderDraft,
        quantity: Float = 1f,
        products: List<Product>,
        promotions: List<Promotion>
    ) {
        if (quantity <= 0f) return
        val item = OrderItem(
            productId = product.id,
            barcode = product.id,
            branch = product.branch,
            article = product.article,
            unitPrice = product.price.toDouble(),
            quantity = quantity,
            subtotal = product.price.toDouble() * quantity * if (product.saleWeight) 10 else 1,
            unitCost = product.cost.toDouble(),
            saleWeight = product.saleWeight
        )
        updatePricing(current, current.items + item, products, promotions)
    }
}
