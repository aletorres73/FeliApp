package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.customers.resolveCustomerPricingPolicy
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.PromotionSnapshot
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.services.OrderPricingCalculator
import javax.inject.Inject

class UpdateOrderDraftPricingUseCase @Inject constructor(
    private val repository: OrderDraftRepository,
    private val calculator: OrderPricingCalculator
) {
    operator fun invoke(
        draft: OrderDraft,
        items: List<OrderItem>,
        products: List<Product>,
        promotions: List<Promotion>,
        manualDiscount: Double = draft.discount
    ) {
        val policy = resolveCustomerPricingPolicy(
            customer = draft.customer,
            pricingModeOverride = draft.pricingModeOverride,
            stackWithPromotionsOverride = draft.stackWithPromotionsOverride,
            stackWithVolumePricesOverride = draft.stackWithVolumePricesOverride
        )
        val result = calculator.calculate(
            sourceItems = items,
            products = products,
            promotions = promotions,
            manualDiscount = manualDiscount,
            customerPolicy = policy
        )
        repository.update(
            draft.copy(
                items = result.items,
                subtotal = result.summary.grossSubtotal,
                discount = result.summary.manualDiscount,
                total = result.summary.total,
                promotionIds = result.appliedPromotions.map { it.id },
                promotionDiscount = result.summary.promotionDiscount,
                promotionSnapshot = result.appliedPromotions.map {
                    PromotionSnapshot(it.id, it.name, it.type)
                },
                appliedPromotions = result.appliedPromotions,
                pricingMode = result.summary.pricingMode,
                customerDiscount = result.summary.customerDiscount,
                customerDiscountPercent = result.summary.customerDiscountPercent,
                pricing = result.summary
            )
        )
    }
}
