package com.feliapp.domain.entities

import com.feliapp.domain.model.order.OrderItem
import java.math.BigDecimal
import java.math.RoundingMode

fun String.toFloatSafe(): Float? =
    this.replace(",", ".").toFloatOrNull()

fun String.toDoubleSafe(): Double? =
    this.replace(",", ".").toDoubleOrNull()

fun Float.roundMoney(): Float =
    BigDecimal(this.toDouble()).setScale(2, RoundingMode.HALF_UP).toFloat()

fun Double.roundMoney(): Double =
    BigDecimal(this).setScale(2, RoundingMode.HALF_UP).toDouble()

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