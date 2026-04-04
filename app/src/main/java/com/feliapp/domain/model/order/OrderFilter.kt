package com.feliapp.domain.model.order

sealed class OrderFilter(var field: String, var value: Any) {
    data object PayStatusPayed : OrderFilter("payStatus", OrderPayStatus.PAID)
    data object PayStatusPending : OrderFilter("payStatus", OrderPayStatus.PENDING)
}