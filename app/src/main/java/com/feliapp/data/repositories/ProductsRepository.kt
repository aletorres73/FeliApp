package com.feliapp.data.repositories

import com.feliapp.data.remote.toDomain
import com.feliapp.data.service.ProductService
import com.feliapp.domain.interfaces.ProductRepositoryInterface
import com.feliapp.domain.model.product.AddProductResult
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.toRemote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductsRepository @Inject constructor(
    private val db: ProductService,
) :
    ProductRepositoryInterface {

    private lateinit var lastProductsRepository: Product
    override suspend fun fetchClients(): List<Product> {
        return db.getCollection().map { it.toDomain() }
    }

    override suspend fun addProduct(product: Product): AddProductResult {
        val remote = product.toRemote()
        return db.addProduct(remote)
    }

    override suspend fun removeProduct(productId: String): Boolean {
        return db.deleteProduct(productId)
    }

    override fun addLocalProduct(product: Product) {
        lastProductsRepository = product
    }

    override fun getLastProductRepository(): Product {
        return lastProductsRepository
    }

    override suspend fun findProduct(query: String, field: String): List<Product> {
        return db.findProduct(query, field).map { it.toDomain() }.sortedBy { it.id }
    }

    override suspend fun updateItem(item: Product): Boolean {
        return db.updateItem(item.toRemote())
    }

    override suspend fun assignProductsToGroup(
        parentId: String,
        productIds: List<String>
    ): Boolean {
        return db.assignProductsToGroup(parentId, productIds)
    }

    override suspend fun destroyGroup(parentId: String): Boolean {
        return db.destroyGroup(parentId)
    }

    override fun observeProducts(): Flow<List<Product>> {
        return db.observeProducts()
            .map { remoteList ->
                remoteList.map { it.toDomain() }
            }
    }
}
