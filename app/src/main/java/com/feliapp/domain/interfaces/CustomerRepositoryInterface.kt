package com.feliapp.domain.interfaces

import com.feliapp.domain.model.customers.Customer

interface CustomerRepositoryInterface {

    suspend fun saveClient(customer: Customer): String

    suspend fun getCustomers(): List<Customer>

    suspend fun updateCustomer(customer: Customer)
}