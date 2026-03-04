package com.feliapp.domain.model.order

sealed class OrderBottomSheet {
    data class PayStatus(val order: OrderModel) : OrderBottomSheet()
    data class Details(val order: OrderModel) : OrderBottomSheet()
    data class UpdatePayedValue(val order: OrderModel, val status: OrderPayStatus) :
        OrderBottomSheet()
}