package com.feliapp.domain.usescases.product

import com.feliapp.domain.interfaces.ProductRepositoryInterface
import com.feliapp.domain.model.product.Product
import javax.inject.Inject

class GetLastProductAddedUseCase @Inject constructor(
    private val repository: ProductRepositoryInterface
) {
    operator fun invoke(): Product {
        return repository.getLastProductRepository()
    }
}