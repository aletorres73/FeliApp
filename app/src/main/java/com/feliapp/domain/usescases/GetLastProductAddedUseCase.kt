package com.feliapp.domain.usescases

import com.feliapp.data.model.Product
import com.feliapp.domain.remote.ProductsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class GetLastProductAddedUseCase @Inject constructor(
    private val repository: ProductsRepository
) {
    operator fun invoke(): Product {
        return repository.getLastProductRepository()
    }
}