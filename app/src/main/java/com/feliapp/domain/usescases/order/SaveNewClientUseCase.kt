package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.CustomerRepositoryInterface
import com.feliapp.domain.model.customers.Customer
import javax.inject.Inject

class SaveNewClientUseCase @Inject constructor(
    private val customerRepository: CustomerRepositoryInterface
) {
    suspend operator fun invoke(customer: Customer): String {
        return customerRepository.saveClient(customer)
    }
}