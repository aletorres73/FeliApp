package com.feliapp.domain.entities

import com.feliapp.domain.model.order.OrderItem

fun String.toFloatSafe(): Float? =
    this.replace(",", ".").toFloatOrNull()

fun String.toDoubleSafe(): Double? =
    this.replace(",", ".").toDoubleOrNull()

fun List<OrderItem>.sumOf(selector: (OrderItem) -> Double): Double {
    var sum = 0.0
    for (element in this) {
        sum += selector(element)
    }
    return sum
}

fun roundToNearest100(value: Int): Int {
    return ((value + 50) / 100) * 100
}