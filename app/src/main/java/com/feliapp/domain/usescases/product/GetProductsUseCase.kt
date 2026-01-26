package com.feliapp.domain.usescases.product

import com.feliapp.domain.model.local.Product
import com.feliapp.domain.repositories.ProductsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class GetProductsUseCase @Inject constructor(
    private val repository: ProductsRepository
){
    suspend operator fun invoke(): List<Product>{
        return withContext(Dispatchers.IO){
            repository.fetchClients()
        }
    }
}