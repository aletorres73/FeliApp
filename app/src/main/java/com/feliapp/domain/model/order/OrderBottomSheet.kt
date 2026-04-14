package com.feliapp.domain.model.order

import com.feliapp.domain.model.customers.Customer

sealed class OrderBottomSheet {
    data class PayStatus(val order: OrderModel) : OrderBottomSheet()
    data class Details(val order: OrderModel) : OrderBottomSheet()
    data class UpdatePayedValue(val order: OrderModel, val status: OrderPayStatus) :
        OrderBottomSheet()
    data class CustomerSelector(val customerList: List<Customer>) : OrderBottomSheet()
    data object DatePicker : OrderBottomSheet()
}