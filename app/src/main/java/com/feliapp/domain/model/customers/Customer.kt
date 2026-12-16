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

// Constante para ventas rápidas
val AnonymousCustomer = Customer(id = null, name = "Consumidor Final", lastname = "")

fun Customer.isAnonymous(): Boolean = id.isNullOrBlank() || id.trim() == "0"