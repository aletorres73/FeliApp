package com.feliapp.domain.usescases.product

import com.feliapp.domain.interfaces.ProductRepositoryInterface
import com.feliapp.domain.model.product.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class UpdateItemUseCase @Inject constructor(private val repository: ProductRepositoryInterface) {
    suspend operator fun invoke(dataProduct: Product): Boolean {
        return withContext(Dispatchers.IO) {
            repository.updateItem(dataProduct)
        }
    }
}