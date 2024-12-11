package com.feliapp.domain.remote

import com.feliapp.data.model.Product
import com.feliapp.data.remote.RemoteProduct
import com.feliapp.domain.service.ProductService
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductsRepository @Inject constructor(private val db: ProductService) {

    private lateinit var lastProductsRepository: Product
    suspend fun fetchClients(): List<Product> {
        return db.getCollection().map { it.toProductModel() }.sortedBy { it.id }
    }

    suspend fun addProduct(product: Product): Boolean {
        return db.addProduct(RemoteProduct.toDomain(product))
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
}
