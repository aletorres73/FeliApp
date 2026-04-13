package com.feliapp.domain.model.customers

data class Customer(
    val id: String = "",
    val name: String = "",
    val lastname: String = "",
    val phone: String = "",
    val address: String = "",
    val currentBalance: Float = 0f, // Deuda acumulada
    val lastPurchaseDate: Long? = null
)

// Constante para ventas rápidas
val AnonymousCustomer = Customer(id = "0", name = "Consumidor Final", lastname = "")