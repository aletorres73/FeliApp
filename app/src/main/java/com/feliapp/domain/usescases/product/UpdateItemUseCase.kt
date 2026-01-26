package com.feliapp.domain.usescases.product

import com.feliapp.domain.model.local.Product
import com.feliapp.domain.repositories.ProductsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class UpdateItemUseCase @Inject constructor(private val repository: ProductsRepository) {
    suspend operator fun invoke(dataProduct: Product): Boolean {
        return withContext(Dispatchers.IO) {
            repository.updateItem(dataProduct)
        }
    }
}