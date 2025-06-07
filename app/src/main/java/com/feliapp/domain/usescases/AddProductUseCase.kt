package com.feliapp.domain.usescases

import com.feliapp.data.model.Product
import com.feliapp.domain.entities.AddProductResult
import com.feliapp.domain.remote.ProductsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AddProductUseCase @Inject constructor(
    private val repository: ProductsRepository
) {
    suspend operator fun invoke(product: Product): AddProductResult {
        return withContext(Dispatchers.IO) {
            val result = repository.addProduct(product)
            if (result is AddProductResult.Success) {
                repository.addLocalProduct(product)
            }
            result
        }
    }
}
