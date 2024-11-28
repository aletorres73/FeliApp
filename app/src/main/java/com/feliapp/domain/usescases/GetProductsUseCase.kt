package com.feliapp.domain.usescases

import com.feliapp.data.model.Product
import com.feliapp.domain.remote.ProductsRepository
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