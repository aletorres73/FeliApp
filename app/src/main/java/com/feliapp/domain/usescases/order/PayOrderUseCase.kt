package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.customers.CustomerTransaction
import com.feliapp.domain.model.customers.TransactionType
import com.feliapp.domain.model.customers.isAnonymousCustomerId
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.order.PaymentMethod
import java.util.Locale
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
        if (order.status == OrderStatus.CANCELLED || order.payStatus == OrderPayStatus.PAID) {
            return false
        }

        val remaining = (order.total - order.payed).coerceAtLeast(0.0)
        val appliedDiscount =
            kotlin.math.round(discountAmount.coerceIn(0.0, remaining) * 100.0) / 100.0
        val effectiveTotal =
            kotlin.math.round((order.total - appliedDiscount).coerceAtLeast(order.payed) * 100.0) / 100.0
        val remainingAfterDiscount =
            kotlin.math.round((effectiveTotal - order.payed).coerceAtLeast(0.0) * 100.0) / 100.0

        if ((amountPaid <= 0.0 && appliedDiscount <= 0.0) ||
            amountPaid > remainingAfterDiscount + 0.01
        ) {
            return false
        }

        val appliedAmount =
            kotlin.math.round(amountPaid.coerceIn(0.0, remainingAfterDiscount) * 100.0) / 100.0

        val discountSuffix = if (appliedDiscount > 0.0) {
            val formattedDiscount = if (appliedDiscount % 1.0 == 0.0) {
                appliedDiscount.toLong().toString()
            } else {
                String.format(Locale.US, "%.2f", appliedDiscount)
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

        val cleanClientId = order.client?.trim()?.takeUnless(::isAnonymousCustomerId)
        val transaction = cleanClientId?.let { clientId ->
            CustomerTransaction(
                clientId = clientId,
                orderId = order.docId,
                amount = appliedAmount,
                note = note,
                type = TransactionType.PAY,
                paymentMethod = paymentMethod,
                discount = appliedDiscount.takeIf { it > 0.0 }
            )
        }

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

        return repository.payOrderWithTransaction(
            updatedOrder,
            appliedAmount,
            transaction,
            appliedDiscount
        )
    }
}