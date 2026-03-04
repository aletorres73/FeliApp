package com.feliapp.domain.usescases.product

import com.feliapp.domain.interfaces.ProductRepositoryInterface
import com.feliapp.domain.model.product.Product
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveProductsUseCase @Inject constructor(
    private val repository: ProductRepositoryInterface
) {
    operator fun invoke(): Flow<List<Product>> {
        return repository.observeProducts()
    }
}
