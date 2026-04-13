package com.feliapp.domain.usescases.order

import com.feliapp.data.repositories.CustomerRepository
import com.feliapp.domain.model.customers.Customer
import javax.inject.Inject

class SaveNewClientUseCase @Inject constructor(private val customerRepository: CustomerRepository) {
    suspend operator fun invoke(customer: Customer): String {
        return customerRepository.saveClient(customer)
    }
}