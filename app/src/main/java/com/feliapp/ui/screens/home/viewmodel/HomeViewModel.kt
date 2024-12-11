package com.feliapp.ui.screens.home.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.data.model.Product
import com.feliapp.domain.usescases.AddProductUseCase
import com.feliapp.domain.usescases.DeleteProductUseCase
import com.feliapp.domain.usescases.GetLastProductAddedUseCase
import com.feliapp.domain.usescases.GetProductsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val addProductUseCase: AddProductUseCase,
    private val removeProductUseCase: DeleteProductUseCase,
    private val getProductsUseCase: GetProductsUseCase,
    private val getLastProductAddedUseCase: GetLastProductAddedUseCase
) : ViewModel() {
    var state by mutableStateOf(UiState())
        private set

    var searchBarVisible by mutableStateOf(IsSearchBarVisible())
        private set

    private var data by mutableStateOf(Data())

    var query by mutableStateOf(Query())
        private set

    data class UiState(
        val loading: Boolean = false,
        val productList: List<Product> = emptyList(),
//        val product: Product = Product()
    )

    data class Data(
        val dataList: List<Product> = emptyList(),
//        val dataProduct : Product = Product()
    )

    data class IsSearchBarVisible(
        val value: Boolean = false
    )

    data class Query(
        val value: TextFieldValue = TextFieldValue()
    )

    init {
        viewModelScope.launch {
            state = UiState(loading = true)
            fetchFromRepository()
        }
    }

    private suspend fun HomeViewModel.fetchFromRepository() {
        data = Data(dataList = getProductsUseCase())
        state = if (data.dataList.isNotEmpty()) {
            state.copy(
                loading = false,
                productList = data.dataList
            )
        } else {
            state.copy(loading = true)
        }
    }

    fun setLoadingState(value: Boolean) {
        state = state.copy(loading = value)
    }

    fun addProduct(dataMap: Map<String, String>) {
        viewModelScope.launch {
            state = state.copy(loading = true)
            if (addProductUseCase(dataMap)) {
                val lastProductAdded = getLastProductAddedUseCase()
                data = data
                    .copy(
                        dataList = data.dataList
                            .toMutableList()
                            .apply { add(lastProductAdded) }
                            .toList())
                state = state.copy(
                    loading = false,
                    productList = data.dataList
                )
            }
        }
    }

    fun removeProduct(productId: Int) {
        viewModelScope.launch {
            state = state.copy(loading = true)
            if (removeProductUseCase(productId)) {
                data = data.copy(
                    dataList = data.dataList.filter {
                        it.id != productId
                    }
                )
                state = state.copy(
                    loading = false,
                    productList = data.dataList
                )
            }
            else
                Log.e("HomeViewModel", "No se pudo eliminar el producto")
        }
    }

    fun saveQuery(valueQuery: TextFieldValue) {
        query = Query(value = valueQuery)
    }

    fun onCleanQuery() {
        query = Query()
        filterList(query.value)
    }

    fun isQueryEmpty(): Boolean {
        return query.value == TextFieldValue()
    }

    fun onSaveSearchBarVisibility(value: Boolean) {
//        searchBarVisible = IsSearchBarVisible(value = value)
    }

    /*    fun saveClientId(key: String) {
            viewModelScope.launch { repository.saveClientId(key) } // probar sin scope
        }*/

    fun filterList(query: TextFieldValue) { //probar sin scope
        /*        viewModelScope.launch {
                    if (query.text.isNotEmpty()) {
                        state = UiState(loading = true)
                        val listAux = data.dataList
                            .filter { it.name.lowercase().contains(query.text.lowercase()) }
                        state = UiState(
                            loading = false,
                            clients = listAux
                        )
                    } else {
                        state = UiState(
                            loading = false,
                            clients = data.dataList
                        )
                    }
                }*/
    }

    fun getCompleteList() { //probar sin scope
        /*        viewModelScope.launch {
                    state = UiState(loading = true)
                    state = UiState(
                        loading = false,
                        clients = data.dataList
                    )*/
    }
}
