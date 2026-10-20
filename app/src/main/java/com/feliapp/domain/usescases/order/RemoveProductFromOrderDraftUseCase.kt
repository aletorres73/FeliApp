package com.feliapp.domain.usescases.order

import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import javax.inject.Inject

class RemoveProductFromOrderDraftUseCase @Inject constructor(
    private val updatePricing: UpdateOrderDraftPricingUseCase
) {
    operator fun invoke(
        draft: OrderDraft,
        productId: String,
        products: List<Product>,
        promotions: List<Promotion>
    ) {
        updatePricing(
            draft,
            draft.items.filterNot { it.productId == productId },
            products,
            promotions
        )
    }
}
