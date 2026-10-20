package com.feliapp.domain.usescases.product

import com.feliapp.domain.interfaces.ProductRepositoryInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DestroyProductGroupUseCase @Inject constructor(
    private val repository: ProductRepositoryInterface
) {
    suspend operator fun invoke(parentId: String): Boolean =
        withContext(Dispatchers.IO) {
            repository.destroyGroup(parentId)
        }
}