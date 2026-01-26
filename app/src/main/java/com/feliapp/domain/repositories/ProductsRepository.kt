package com.feliapp.domain.repositories

import com.feliapp.data.service.ProductService
import com.feliapp.domain.entities.AddProductResult
import com.feliapp.domain.model.local.Product
import com.feliapp.domain.model.remote.RemoteProduct
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductsRepository @Inject constructor(private val db: ProductService) {

    private lateinit var lastProductsRepository: Product
    suspend fun fetchClients(): List<Product> {
        return db.getCollection().map { it.toProductModel() }.sortedBy { it.id }
    }

    suspend fun addProduct(product: Product): AddProductResult {
        val remote = RemoteProduct.toDomain(product)
        return db.addProduct(remote)
    }

    suspend fun removeProduct(productId: String): Boolean {
        return db.deleteProduct(productId)
    }

    fun addLocalProduct(product: Product) {
        lastProductsRepository = product
    }

    fun getLastProductRepository(): Product {
        return lastProductsRepository
    }

    suspend fun findProduct(query: String, field: String): List<Product> {
        return db.findProduct(query, field).map { it.toProductModel() }.sortedBy { it.id }
    }

    suspend fun updateItem(item: Product): Boolean {
        return db.updateItem(RemoteProduct.toDomain(item))
    }
}
