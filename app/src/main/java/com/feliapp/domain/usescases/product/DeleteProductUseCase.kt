package com.feliapp.domain.usescases.product

import com.feliapp.domain.interfaces.ProductRepositoryInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DeleteProductUseCase @Inject constructor(
    private val repository: ProductRepositoryInterface
) {
    suspend operator fun invoke(productId: String): Boolean {
        return withContext(Dispatchers.IO) {
            repository.removeProduct(productId)
        }
    }
}
