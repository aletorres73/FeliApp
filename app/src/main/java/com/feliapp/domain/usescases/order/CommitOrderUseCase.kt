package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.customers.TransactionType
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import javax.inject.Inject

class CommitOrderUseCase @Inject constructor(private val repository: OrderDraftRepository) {

    suspend operator fun invoke(
        draft: OrderDraft,
        payStatus: OrderPayStatus,
        customerPayment: Double,
        customer: Customer,
        paymentMethod: List<PaymentMethod>?
    ): Boolean {

        // 1. Calculamos cuánto le queda debiendo el cliente al negocio
        val paidAmount = customerPayment.coerceIn(0.0, draft.total.coerceAtLeast(0.0))
        val debtDelta = (draft.total - paidAmount).coerceAtLeast(0.0)

        val order = OrderModel(
            items = draft.items,
            total = draft.total,
            comments = draft.comments,
            payStatus = payStatus,
            payed = paidAmount,
            customerPayment = customerPayment,
            client = customer.id,
            paymentMethod = paymentMethod,
            discount = draft.discount,
            promotionIds = draft.promotionIds,
            promotionDiscount = draft.promotionDiscount,
            promotionSnapshot = draft.promotionSnapshot,
            appliedPromotions = draft.appliedPromotions,
            pricing = draft.pricing
        )


        // 2. Preparamos el movimiento de CC solo si es un cliente real y hay deuda
        val transaction =
            if (customer.id != null && debtDelta > 0.0) {
                CustomerTransaction(
                    clientId = customer.id,
                    orderId = "", // Se completará en el repositorio tras crear la orden
                    amount = paidAmount,
                    note = "A cuenta corriente",
                    type = TransactionType.SALE,
                    paymentMethod = paymentMethod,
                    debt = debtDelta
                )
            } else null

        // 3. Enviamos ambos al repositorio para que los guarde en un solo bloque (Batch)
        return repository.commitWhitTransaction(order, transaction)
    }
}

