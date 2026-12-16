package com.feliapp.domain.model.customers

data class Customer(
    val id: String? = "",
    val name: String = "",
    val lastname: String = "",
    val phone: String = "",
    val address: String = "",
    val currentBalance: Double = 0.0, // Deuda acumulada
    val lastPurchaseDate: Long? = null
)

data class CustomerProfileUpdate(
    val name: String,
    val lastname: String = "",
    val phone: String = "",
    val address: String = ""
)

// Constante para ventas rápidas
val AnonymousCustomer = Customer(id = null, name = "Consumidor Final", lastname = "")

fun isAnonymousCustomerId(id: String?): Boolean = id.isNullOrBlank() || id.trim() == "0"

fun Customer.isAnonymous(): Boolean = isAnonymousCustomerId(id)