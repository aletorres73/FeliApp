package com.feliapp.domain.remote

import com.feliapp.data.model.Product
import com.feliapp.data.remote.RemoteProduct
import com.feliapp.domain.entities.AddProductResult
import com.feliapp.domain.service.ProductService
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

    suspend fun removeProduct(productId: Int): Boolean{
        return db.deleteProduct(productId.toString())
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
