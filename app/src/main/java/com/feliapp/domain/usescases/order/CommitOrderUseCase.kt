package com.feliapp.domain.usescases.order

import android.util.Log
import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import javax.inject.Inject

class CommitOrderUseCase @Inject constructor(private val repository: OrderDraftRepository) {

    suspend operator fun invoke(
        draft: OrderDraft,
        payStatus: OrderPayStatus,
        customerPayment: Float,
        customer: Customer
    ): Boolean {

        val order = OrderModel(
            items = draft.items,
            total = draft.total,
            comments = draft.comments,
            payStatus = payStatus,
            payed = if (customerPayment < draft.total) customerPayment else draft.total,
            customerPayment = customerPayment,
            client = customer.id
        )

        Log.i("FeliAppOnly", "CommitOrderUseCase--- order: $order")
        return repository.commitOrder(order)
//        return true
    }
}


