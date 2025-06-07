package com.feliapp.ui.screens.home.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.data.model.Product
import com.feliapp.domain.entities.AddProductResult
import com.feliapp.domain.usescases.AddProductUseCase
import com.feliapp.domain.usescases.DeleteProductUseCase
import com.feliapp.domain.usescases.GetLastProductAddedUseCase
import com.feliapp.domain.usescases.GetProductsUseCase
import com.feliapp.domain.usescases.UpdateItemUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val addProductUseCase: AddProductUseCase,
    private val removeProductUseCase: DeleteProductUseCase,
    private val getProductsUseCase: GetProductsUseCase,
    private val getLastProductAddedUseCase: GetLastProductAddedUseCase,
    private val updateItemUseCase: UpdateItemUseCase
) : ViewModel() {

    var state by mutableStateOf(UiState())
        private set

    var searchBarVisible by mutableStateOf(IsSearchBarVisible())
        private set

    private var productListCache by mutableStateOf<List<Product>>(emptyList())

    var query by mutableStateOf(Query())
        private set

    data class UiState(
        val loading: Boolean = false,
        val productList: List<Product> = emptyList(),
        val message: String = "",
        val updated: Boolean = false
    )

    data class IsSearchBarVisible(
        val value: Boolean = false
    )

    data class Query(
        val value: TextFieldValue = TextFieldValue()
    )

    init {
        viewModelScope.launch {
            state = state.copy(loading = true)
            fetchFromRepository()
        }
    }

    private suspend fun fetchFromRepository() {
        productListCache = getProductsUseCase()
        state = state.copy(
            loading = false,
            productList = productListCache,
            message = if (productListCache.isEmpty()) "No hay productos cargados" else ""
        )
    }

    fun setLoadingState(value: Boolean) {
        state = state.copy(loading = value)
    }

    fun clearMessage() {
        state = state.copy(message = "")
    }


    fun addProduct(dataMap: Map<String, String>) {
        viewModelScope.launch {
            state = state.copy(loading = true)
            val product = Product.mapToDomain(dataMap) // tu función de mapeo

            when (val result = addProductUseCase(product)) {
                is AddProductResult.Success -> {
                    val lastProductAdded = getLastProductAddedUseCase()
                    productListCache = productListCache
                        .toMutableList()
                        .apply { add(lastProductAdded) }
                        .toList()
                    state = state.copy(
                        loading = false,
                        productList = productListCache,
                        message = "Producto agregado correctamente"
                    )
                }

                is AddProductResult.AlreadyExists -> {
                    state = state.copy(
                        loading = false,
                        message = "Ya existe un producto con este ID"
                    )
                }

                is AddProductResult.Error -> {
                    state = state.copy(
                        loading = false,
                        message = "Error al agregar el producto: ${result.exception.message}"
                    )
                }
            }
        }
    }

    fun removeProduct(productId: Int) {
        viewModelScope.launch {
            state = state.copy(loading = true)
            if (removeProductUseCase(productId)) {
                productListCache = productListCache.filter { it.id != productId }
                state = state.copy(
                    loading = false,
                    productList = productListCache
                )
            } else {
                Log.e("HomeViewModel", "No se pudo eliminar el producto")
                state = state.copy(loading = false)
            }
        }
    }

    fun saveQuery(valueQuery: TextFieldValue) {
        query = Query(value = valueQuery)
    }

    fun onCleanQuery() {
        query = Query()
        search()
    }

    fun isQueryEmpty(): Boolean {
        return query.value == TextFieldValue()
    }

    fun onSaveSearchBarVisibility(value: Boolean) {
        searchBarVisible = IsSearchBarVisible(value = value)
    }

    fun search() {
        val result: List<Product>
        if (query.value.text.isNotEmpty()) {
            Log.i("HomeViewModel", "query: ${query.value.text}")
            state = state.copy(loading = true)
            result = productListCache.filter {
                it.id.toString().contains(query.value.text) ||
                        it.article.lowercase().contains(query.value.text) ||
                        it.branch.lowercase().contains(query.value.text) ||
                        it.price.toString().contains(query.value.text)
            }
            Log.d("HomeViewModel", "result: $result")
            state = if (result.isNotEmpty()) {
                state.copy(
                    loading = false,
                    productList = result,
                    message = ""
                )
            } else {
                state.copy(
                    loading = false,
                    productList = emptyList(),
                    message = "No se encontraron resultados"
                )
            }
        } else {
            state = state.copy(
                loading = false,
                productList = productListCache,
                message = ""
            )
        }
    }

    fun updateProduct(dataMap: Map<String, String>) {
        viewModelScope.launch {
            state = state.copy(loading = true)
            val updatedProduct = Product.mapToDomain(dataMap)
            val result = updateItemUseCase(updatedProduct)
            if (result) {
                productListCache = productListCache.map { product ->
                    if (product.id == updatedProduct.id) updatedProduct else product
                }
                state = state.copy(
                    loading = false,
                    productList = productListCache,
                    message = "Producto actualizado correctamente",
                    updated = true
                )
            } else {
                state = state.copy(
                    loading = false,
                    message = "Error al actualizar el producto",
                    updated = false
                )
            }
        }
    }
}
