package com.feliapp.domain.usescases

import com.feliapp.data.model.Product
import com.feliapp.domain.remote.ProductsRepository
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