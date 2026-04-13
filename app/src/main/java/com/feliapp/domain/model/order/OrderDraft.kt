package com.feliapp.domain.model.order

import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer

data class OrderDraft(
    val items: List<OrderItem> = emptyList(),
    val total: Float = 0f,
    val subtotal: Float = 0f,
    val comments: String? = null,
    val customer: Customer = AnonymousCustomer
)
