package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.customers.TransactionType
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import javax.inject.Inject

class PayOrderUseCase @Inject constructor(
    private val repository: OrderRepositoryInterface // El que tiene acceso al OrderService
) {
    suspend operator fun invoke(
        order: OrderModel,
        amountPaid: Double,
        paymentMethod: List<PaymentMethod>?
    ): Boolean {
        // 1. Si la orden ya estaba paga, no hacemos nada
        val remaining = (order.total - order.payed).coerceAtLeast(0.0)
        if (order.payStatus == OrderPayStatus.PAID || amountPaid <= 0.0 || amountPaid > remaining) {
            return false
        }

        // 2. Preparamos la transacción de cobro (resta saldo)
        // Solo si no es consumidor final (id "0")
        val transaction = if (order.client != null) {
            CustomerTransaction(
                clientId = order.client,
                orderId = order.docId,
                amount = amountPaid,
                note = "Pago de orden #${order.id}",
                type = TransactionType.PAY,
                paymentMethod = paymentMethod
            )
        } else null

        // 3. Actualizamos el modelo de la orden
        val updatedOrder = order.copy(
            payed = order.payed + amountPaid,
            payStatus = if (order.payed + amountPaid >= order.total) {
                OrderPayStatus.PAID
            } else {
                OrderPayStatus.PENDING
            },
            paymentMethod = paymentMethod
        )

        // 4. Llamamos a una nueva función en el repositorio/service
        return repository.payOrderWithTransaction(updatedOrder, amountPaid, transaction)
    }
}