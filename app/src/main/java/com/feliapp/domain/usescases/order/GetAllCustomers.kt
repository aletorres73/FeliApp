package com.feliapp.domain.usescases.order

import com.feliapp.data.repositories.CustomerRepository
import com.feliapp.domain.model.customers.Customer
import javax.inject.Inject

class GetAllCustomers @Inject constructor(private val customerRepository: CustomerRepository) {
    suspend operator fun invoke(): List<Customer> {
        return customerRepository.getCustomers()
    }
}