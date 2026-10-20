package com.feliapp.domain.interfaces

import com.feliapp.domain.model.product.AddProductResult
import com.feliapp.domain.model.product.Product
import kotlinx.coroutines.flow.Flow

interface ProductRepositoryInterface {

    suspend fun fetchClients(): List<Product>

    suspend fun addProduct(product: Product): AddProductResult

    suspend fun removeProduct(productId: String): Boolean

    fun addLocalProduct(product: Product)

    fun getLastProductRepository(): Product

    suspend fun findProduct(query: String, field: String): List<Product>

    suspend fun updateItem(item: Product): Boolean

    suspend fun assignProductsToGroup(parentId: String, productIds: List<String>): Boolean

    suspend fun destroyGroup(parentId: String): Boolean

    fun observeProducts(): Flow<List<Product>>

}