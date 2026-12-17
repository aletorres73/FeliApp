package com.feliapp.domain.model.customers

import java.math.BigDecimal
import java.math.RoundingMode

object CustomerPricingMode {
    const val STANDARD = "STANDARD"
    const val INTERNAL_COST = "INTERNAL_COST"

    fun normalize(value: String?): String =
        if (value == INTERNAL_COST) INTERNAL_COST else STANDARD
}

data class CustomerPricingPolicy(
    val pricingMode: String = CustomerPricingMode.STANDARD,
    val discountPercent: Double = 0.0,
    val stackWithPromotions: Boolean = false,
    val stackWithVolumePrices: Boolean = false
)

object InternalSettlement {
    const val PAID_AT_COST = "PAID_AT_COST"
    const val ACCOUNT_CHARGE = "ACCOUNT_CHARGE"
    const val ABSORBED = "ABSORBED"
}

data class Customer(
    val id: String? = "",
    val name: String = "",
    val lastname: String = "",
    val phone: String = "",
    val address: String = "",
    val currentBalance: Double = 0.0, // Deuda acumulada
    val lastPurchaseDate: Long? = null,
    val pricingMode: String = CustomerPricingMode.STANDARD,
    val isGenericInternal: Boolean = false,
    val discountPercent: Double = 0.0,
    val stackWithPromotions: Boolean = false,
    val stackWithVolumePrices: Boolean = false
)

data class CustomerProfileUpdate(
    val name: String,
    val lastname: String = "",
    val phone: String = "",
    val address: String = "",
    val pricingMode: String = CustomerPricingMode.STANDARD,
    val isGenericInternal: Boolean = false,
    val discountPercent: Double = 0.0,
    val stackWithPromotions: Boolean = false,
    val stackWithVolumePrices: Boolean = false
)

// Constante para ventas rápidas
val AnonymousCustomer = Customer(id = null, name = "Consumidor Final", lastname = "")

fun isAnonymousCustomerId(id: String?): Boolean = id.isNullOrBlank() || id.trim() == "0"

fun Customer.isAnonymous(): Boolean = isAnonymousCustomerId(id)

fun Customer.isInternal(): Boolean =
    CustomerPricingMode.normalize(pricingMode) == CustomerPricingMode.INTERNAL_COST

fun Customer.isGenericInternalProfile(): Boolean {
    if (isGenericInternal) return true
    val full = "$name $lastname".trim().lowercase()
    return full == "consumo interno"
}

fun normalizeDiscountPercent(value: Double?): Double {
    val raw = value ?: 0.0
    if (!raw.isFinite() || raw <= 0.0) return 0.0
    return BigDecimal.valueOf(raw.coerceIn(0.0, 100.0))
        .setScale(2, RoundingMode.HALF_UP)
        .toDouble()
}

fun resolveCustomerPricingPolicy(
    customer: Customer?,
    pricingModeOverride: String? = null,
    stackWithPromotionsOverride: Boolean? = null,
    stackWithVolumePricesOverride: Boolean? = null
): CustomerPricingPolicy {
    if (pricingModeOverride == CustomerPricingMode.INTERNAL_COST) {
        return CustomerPricingPolicy(
            pricingMode = CustomerPricingMode.INTERNAL_COST,
            discountPercent = 0.0,
            stackWithPromotions = false,
            stackWithVolumePrices = false
        )
    }
    if (customer == null || customer.isAnonymous()) {
        return CustomerPricingPolicy()
    }
    val mode = if (pricingModeOverride != null) {
        CustomerPricingMode.normalize(pricingModeOverride)
    } else {
        CustomerPricingMode.normalize(customer.pricingMode)
    }
    if (mode == CustomerPricingMode.INTERNAL_COST) {
        return CustomerPricingPolicy(
            pricingMode = CustomerPricingMode.INTERNAL_COST,
            discountPercent = 0.0,
            stackWithPromotions = false,
            stackWithVolumePrices = false
        )
    }
    return CustomerPricingPolicy(
        pricingMode = CustomerPricingMode.STANDARD,
        discountPercent = normalizeDiscountPercent(customer.discountPercent),
        stackWithPromotions = stackWithPromotionsOverride ?: customer.stackWithPromotions,
        stackWithVolumePrices = stackWithVolumePricesOverride ?: customer.stackWithVolumePrices
    )
}