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
        customerPayment: Float,
        customer: Customer,
        paymentMethod: List<PaymentMethod>?
    ): Boolean {

        // 1. Calculamos cuánto le queda debiendo el cliente al negocio
        val debtDelta = if (customerPayment < draft.total) {
            draft.total - customerPayment
        } else 0f

        val order = OrderModel(
            items = draft.items,
            total = draft.total,
            comments = draft.comments,
            payStatus = payStatus,
            payed = if (customerPayment < draft.total) customerPayment else draft.total,
            customerPayment = customerPayment,
            client = customer.id,
            paymentMethod = paymentMethod
        )


        // 2. Preparamos el movimiento de CC solo si es un cliente real y hay deuda
        val transaction =
            if (customer.id != null && debtDelta > 0f) {
                CustomerTransaction(
                    clientId = customer.id,
                    orderId = "", // Se completará en el repositorio tras crear la orden
                    amount = debtDelta,
                    note = "A cuenta corriente",
                    type = TransactionType.SALE
                )
            } else null

        // 3. Enviamos ambos al repositorio para que los guarde en un solo bloque (Batch)
        return repository.commitWhitTransaction(order, transaction)
    }
}

