package com.feliapp.domain.usescases.product

import com.feliapp.domain.interfaces.ProductRepositoryInterface
import com.feliapp.domain.model.product.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class GetProductsUseCase @Inject constructor(
    private val repository: ProductRepositoryInterface
){
    suspend operator fun invoke(): List<Product>{
        return withContext(Dispatchers.IO){
            repository.fetchClients()
        }
    }
}