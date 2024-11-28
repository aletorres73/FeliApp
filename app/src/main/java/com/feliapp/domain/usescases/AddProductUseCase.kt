package com.feliapp.domain.usescases

import com.feliapp.data.model.Product
import com.feliapp.domain.remote.ProductsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AddProductUseCase @Inject constructor(
    private val repository: ProductsRepository
) {
    suspend operator fun invoke(dataProduct: Map<String, String>): Boolean {
        return withContext(Dispatchers.IO) {
            val product = Product.mapToDomain(dataProduct)
            if (repository.addProduct(product)){
                repository.addLocalProduct(product)
                true
            }
            else false
        }
    }
}