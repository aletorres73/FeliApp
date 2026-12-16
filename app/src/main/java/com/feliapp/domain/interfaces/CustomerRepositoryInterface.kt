package com.feliapp.domain.interfaces

import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerProfileUpdate
import com.feliapp.domain.model.finance.CustomerLedger

interface CustomerRepositoryInterface {

    suspend fun saveClient(customer: Customer): String

    suspend fun getCustomers(forceRefresh: Boolean = false): List<Customer>

    suspend fun updateCustomerProfile(id: String, profile: CustomerProfileUpdate)

    suspend fun updateCustomer(customer: Customer)

    suspend fun getCustomerLedger(
        customer: Customer,
        ordersLimit: Int = 20,
        transactionsLimit: Int = 20,
        onlyPending: Boolean = false
    ): CustomerLedger

    fun invalidateCache()
}