package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.CustomerRepositoryInterface
import com.feliapp.domain.model.customers.Customer
import javax.inject.Inject

class GetAllCustomers @Inject constructor(
    private val customerRepository: CustomerRepositoryInterface
) {
    suspend operator fun invoke(forceRefresh: Boolean = false): List<Customer> {
        return customerRepository.getCustomers(forceRefresh = forceRefresh)
    }
}