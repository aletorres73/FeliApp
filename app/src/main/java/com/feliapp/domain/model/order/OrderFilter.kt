package com.feliapp.domain.model.order

sealed class OrderFilter(var field: String, var value: Any) {
    data object PayStatusPayed : OrderFilter("payStatus", OrderPayStatus.PAID)
    data object PayStatusPending : OrderFilter("payStatus", OrderPayStatus.PENDING)
}

data class OrderQueryConfig(
    val payStatus: OrderPayStatus? = OrderPayStatus.PAID,
    val clientId: String? = null,
    val dateRange: Pair<Long, Long>? = null // (inicio, fin) que calculamos antes
)