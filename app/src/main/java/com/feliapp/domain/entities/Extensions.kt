package com.feliapp.domain.entities

import com.feliapp.domain.model.local.OrderItem

fun String.toFloatSafe(): Float =
    this.replace(",", ".").toFloatOrNull() ?: 0f

fun List<OrderItem>.sumOf(selector: (OrderItem) -> Float): Float {
    var sum: Float = 0.toFloat()
    for (element in this) {
        sum += selector(element)
    }
    return sum
}