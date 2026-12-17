package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.customers.InternalSettlement
import com.feliapp.domain.model.customers.TransactionType
import com.feliapp.domain.model.customers.isAnonymous
import com.feliapp.domain.model.customers.isGenericInternalProfile
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.normalizeOrderDeliveryStatus
import javax.inject.Inject

class CommitOrderUseCase @Inject constructor(private val repository: OrderDraftRepository) {

    companion object {
        private const val MONEY_EPSILON = 0.005
    }

    suspend operator fun invoke(
        draft: OrderDraft,
        payStatus: OrderPayStatus,
        customerPayment: Double,
        customer: Customer,
        paymentMethod: List<PaymentMethod>?
    ): Boolean {

        // 1. Calculamos cuánto le queda debiendo el cliente al negocio
        val safeTotal = draft.total.coerceAtLeast(0.0)
        val rawPaid = customerPayment.coerceIn(0.0, safeTotal)
        val rawDebt = (safeTotal - rawPaid).coerceAtLeast(0.0)
        val debtDelta = if (rawDebt > MONEY_EPSILON) rawDebt else 0.0
        val paidAmount = if (debtDelta == 0.0) safeTotal else rawPaid

        val resolvedPricingMode = draft.pricing?.pricingMode ?: draft.pricingMode
        val isInternalOrder = resolvedPricingMode == "INTERNAL_COST"
        val isAbsorbedInternal =
            isInternalOrder && (customer.isAnonymous() || customer.isGenericInternalProfile())
        val resolvedSettlement = when {
            !isInternalOrder -> null
            isAbsorbedInternal -> InternalSettlement.ABSORBED
            debtDelta > 0.0 -> InternalSettlement.ACCOUNT_CHARGE
            else -> InternalSettlement.PAID_AT_COST
        }

        // Consumidor Final no admite deuda ni pagos parciales (salvo consumo interno absorbido)
        if (!isAbsorbedInternal && customer.isAnonymous() && (payStatus != OrderPayStatus.PAID || debtDelta > 0.0)) {
            return false
        }

        val now = System.currentTimeMillis()
        val normalizedDeliveryStatus = normalizeOrderDeliveryStatus(draft.deliveryStatus)
        val isDeliveredNow = normalizedDeliveryStatus == "DELIVERED"
        val finalPayed = if (isAbsorbedInternal) 0.0 else paidAmount
        val finalCustomerPayment = if (isAbsorbedInternal) 0.0 else customerPayment
        val finalPaymentMethod = if (isAbsorbedInternal) emptyList() else paymentMethod
        val finalPayStatus = if (isAbsorbedInternal) OrderPayStatus.PAID else payStatus

        val order = OrderModel(
            items = draft.items.map {
                it.copy(deliveredQuantity = if (isDeliveredNow) it.quantity else 0f)
            },
            total = safeTotal,
            comments = draft.comments,
            payStatus = finalPayStatus,
            payed = finalPayed,
            createdAt = now,
            customerPayment = finalCustomerPayment,
            client = if (customer.isAnonymous()) null else customer.id,
            paymentMethod = finalPaymentMethod,
            discount = draft.discount,
            promotionIds = draft.promotionIds,
            promotionDiscount = draft.promotionDiscount,
            promotionSnapshot = draft.promotionSnapshot,
            appliedPromotions = draft.appliedPromotions,
            pricingMode = resolvedPricingMode,
            internalSettlement = resolvedSettlement,
            customerDiscount = draft.pricing?.customerDiscount ?: draft.customerDiscount,
            customerDiscountPercent = draft.pricing?.customerDiscountPercent
                ?: draft.customerDiscountPercent,
            pricing = draft.pricing?.copy(internalSettlement = resolvedSettlement),
            initialPayed = finalPayed,
            initialPaymentMethod = finalPaymentMethod,
            deliveryStatus = normalizedDeliveryStatus,
            deliveredAt = if (isDeliveredNow) now else null
        )


        // 2. Preparamos el movimiento de CC solo si es un cliente real (no absorbido) y hay deuda
        val transaction =
            if (!isAbsorbedInternal && !customer.isAnonymous() && debtDelta > 0.0) {
                CustomerTransaction(
                    clientId = customer.id,
                    orderId = "", // Se completará en el repositorio tras crear la orden
                    amount = finalPayed,
                    note = if (isInternalOrder) "Consumo interno (costo) a cuenta corriente" else "A cuenta corriente",
                    type = TransactionType.SALE,
                    paymentMethod = finalPaymentMethod,
                    debt = debtDelta
                )
            } else null

        // 3. Enviamos ambos al repositorio para que los guarde en un solo bloque (Batch)
        return repository.commitWhitTransaction(order, transaction)
    }
}

