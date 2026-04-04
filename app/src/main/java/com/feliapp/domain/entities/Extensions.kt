package com.feliapp.domain.entities

import android.util.Log
import com.feliapp.domain.model.order.OrderItem

fun String.toFloatSafe(): Float? =
    this.replace(",", ".").toFloatOrNull()

fun List<OrderItem>.sumOf(selector: (OrderItem) -> Float): Float {
    var sum: Float = 0.toFloat()
    for (element in this) {
        sum += selector(element)
    }
    Log.i("FeliAppOnly", "sumOf --- sum: $sum")
    return sum
}

fun roundToNearest100(value: Int): Int {
    return ((value + 50) / 100) * 100
}