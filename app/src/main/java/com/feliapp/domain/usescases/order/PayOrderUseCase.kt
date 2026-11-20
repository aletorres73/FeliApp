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
        paymentMethod: List<PaymentMethod>?,
        discountAmount: Double = 0.0
    ): Boolean {
        // 1. Si la orden ya estaba paga, no hacemos nada
        val remaining = (order.total - order.payed).coerceAtLeast(0.0)
        val appliedDiscount =
            kotlin.math.round(discountAmount.coerceIn(0.0, remaining) * 100.0) / 100.0
        val effectiveTotal =
            kotlin.math.round((order.total - appliedDiscount).coerceAtLeast(order.payed) * 100.0) / 100.0
        val remainingAfterDiscount =
            kotlin.math.round((effectiveTotal - order.payed).coerceAtLeast(0.0) * 100.0) / 100.0

        if (order.payStatus == OrderPayStatus.PAID ||
            (amountPaid <= 0.0 && appliedDiscount <= 0.0) ||
            amountPaid > remainingAfterDiscount + 0.01
        ) {
            return false
        }

        val appliedAmount =
            kotlin.math.round(amountPaid.coerceIn(0.0, remainingAfterDiscount) * 100.0) / 100.0

        // 2. Preparamos la transacción de cobro (resta saldo)
        // Solo si no es consumidor final (id "0")
        val discountSuffix = if (appliedDiscount > 0.0) {
            val formattedDiscount = if (appliedDiscount % 1.0 == 0.0) {
                appliedDiscount.toLong().toString()
            } else {
                String.format("%.2f", appliedDiscount)
            }
            " (Dto. $$formattedDiscount)"
        } else {
            ""
        }
        val note = if (appliedAmount > 0.0) {
            "Pago de orden ${order.id}$discountSuffix"
        } else {
            "Descuento en orden ${order.id}$discountSuffix"
        }

        val transaction = if (order.client != null) {
            CustomerTransaction(
                clientId = order.client,
                orderId = order.docId,
                amount = appliedAmount,
                note = note,
                type = TransactionType.PAY,
                paymentMethod = paymentMethod,
                discount = appliedDiscount.takeIf { it > 0.0 }
            )
        } else null

        // 3. Actualizamos el modelo de la orden
        val newPayed = kotlin.math.round((order.payed + appliedAmount) * 100.0) / 100.0
        val updatedOrder = order.copy(
            total = effectiveTotal,
            discount = kotlin.math.round((order.discount + appliedDiscount) * 100.0) / 100.0,
            payed = newPayed,
            payStatus = if (newPayed >= effectiveTotal - 0.001) {
                OrderPayStatus.PAID
            } else {
                OrderPayStatus.PENDING
            },
            paymentMethod = paymentMethod
        )

        // 4. Llamamos a una nueva función en el repositorio/service
        return repository.payOrderWithTransaction(
            updatedOrder,
            appliedAmount,
            transaction,
            appliedDiscount
        )
    }
}