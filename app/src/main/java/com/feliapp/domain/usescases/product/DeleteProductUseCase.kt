package com.feliapp.domain.usescases.product

import com.feliapp.domain.repositories.ProductsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DeleteProductUseCase @Inject constructor(
    private val repository: ProductsRepository
) {
    suspend operator fun invoke(productId: String): Boolean {
        return withContext(Dispatchers.IO) {
            repository.removeProduct(productId)
        }
    }
}
