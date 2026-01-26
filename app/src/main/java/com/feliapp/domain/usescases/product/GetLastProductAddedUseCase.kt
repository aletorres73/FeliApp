package com.feliapp.domain.usescases.product

import com.feliapp.domain.model.local.Product
import com.feliapp.domain.repositories.ProductsRepository
import javax.inject.Inject

class GetLastProductAddedUseCase @Inject constructor(
    private val repository: ProductsRepository
) {
    operator fun invoke(): Product {
        return repository.getLastProductRepository()
    }
}