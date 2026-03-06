package com.feliapp.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.entities.UpdateState
import com.feliapp.domain.model.product.AddProductResult
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.usescases.InitConfigUseCase
import com.feliapp.domain.usescases.product.AddProductUseCase
import com.feliapp.domain.usescases.product.DeleteProductUseCase
import com.feliapp.domain.usescases.product.ObserveProductsUseCase
import com.feliapp.domain.usescases.product.UpdateItemUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val addProductUseCase: AddProductUseCase,
    private val removeProductUseCase: DeleteProductUseCase,
    private val updateItemUseCase: UpdateItemUseCase,
    private val observeProductsUseCase: ObserveProductsUseCase,
    private val initConfigUseCase: InitConfigUseCase
) : ViewModel() {

    // ----- Overlays -----

    sealed interface HomeOverlay {
        data object None : HomeOverlay
        data class AddToOrder(val product: Product) : HomeOverlay
        data class EditProduct(val product: Product) : HomeOverlay
        data class ConfirmDelete(val product: Product) : HomeOverlay
        data object NewProduct : HomeOverlay
        data class RestockReport(val items: List<Product>) : HomeOverlay
        data class UpdateApp(val state: UpdateState, val releasesNotes: String) : HomeOverlay
    }

    data class UiState(
        val loading: Boolean = false,
        val products: List<Product> = emptyList(),
        val message: String? = null,
        val overlay: HomeOverlay = HomeOverlay.None,
        val searchVisible: Boolean = false,
        val query: TextFieldValue = TextFieldValue(),
        val error: String? = null,
        val updateState: UpdateState = UpdateState.OK
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        initConfig()
        observeProducts()
    }

    private fun initConfig() {
        viewModelScope.launch {
            val (result, releaseNotes) = initConfigUseCase()
            _state.value =
                _state.value.copy(
                    updateState = result,
                    overlay = HomeOverlay.UpdateApp(result, releaseNotes)
                )
            Log.i("FeliAppOnly", "HomeViewModel --- initConfig: $result")
        }
    }

    // ----- Observación reactiva -----

    private fun observeProducts() {
        viewModelScope.launch {
            observeProductsUseCase()
                .onStart {
                    _state.value = _state.value.copy(loading = true)
                }
                .catch { e ->
                    _state.value = _state.value.copy(
                        loading = false,
                        error = e.message
                    )
                    Log.e("HomeViewModel", "Error ${e.message}")
                }
                .collect { products ->
                    Log.d("HomeViewModel", "Lista recibida: ${products.map { it.stock }}")
                    _state.value = _state.value.copy(
                        loading = false,
                        products = products.toList() // fuerza nueva referencia
                    )
                }

        }
    }

    // ----- Reporte -----

    fun openRestockReport() {
        val report = _state.value.products
            .filter { it.stockLevel() != StockLevel.OK }
            .sortedWith(
                compareBy(
                    { it.stockLevel() },
                    { if (it.saleWeight) it.weight else it.stock.toFloat() }
                )
            )

        _state.value = _state.value.copy(
            overlay = HomeOverlay.RestockReport(report)
        )
    }

    // ----- Mensajes -----

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }

    // ----- Overlays -----

    fun openNewProduct() {
        _state.value = _state.value.copy(overlay = HomeOverlay.NewProduct)
    }

    fun openEdit(product: Product) {
        _state.value = _state.value.copy(overlay = HomeOverlay.EditProduct(product))
    }

    fun openDelete(product: Product) {
        _state.value = _state.value.copy(overlay = HomeOverlay.ConfirmDelete(product))
    }

    fun openAddToOrder(product: Product) {
        _state.value = _state.value.copy(overlay = HomeOverlay.AddToOrder(product))
    }

    fun closeOverlay() {
        _state.value = _state.value.copy(overlay = HomeOverlay.None)
    }

    // ----- Acciones (ya no mutan listas locales) -----

    fun addProduct(data: Product) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)

            when (addProductUseCase(data)) {
                is AddProductResult.Success -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        message = "Producto agregado correctamente",
                        overlay = HomeOverlay.None
                    )
                }

                is AddProductResult.AlreadyExists -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        message = "Ya existe un producto con este ID"
                    )
                }

                is AddProductResult.Error -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        message = "Error al agregar el producto"
                    )
                }
            }
        }
    }

    fun removeProduct(productId: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)

            val result = removeProductUseCase(productId)

            _state.value = _state.value.copy(
                loading = false,
                message = if (!result) "No se pudo eliminar el producto" else null,
                overlay = if (result) HomeOverlay.None else _state.value.overlay
            )
        }
    }

    fun updateProduct(data: Product) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            val result = updateItemUseCase(data)

            _state.value = _state.value.copy(
                loading = false,
                message = if (result)
                    "Producto actualizado correctamente"
                else
                    "Error al actualizar el producto",
                overlay = if (result) HomeOverlay.None else _state.value.overlay
            )
            Log.i("FeliAppOnly", "HomeViewModel --- updateProduct: $result")
            Log.i("FeliAppOnly", "HomeViewModel --- updateProduct: $data")
        }
    }

    // ----- Búsqueda reactiva sobre state -----

    val filteredProducts: List<Product>
        get() {
            val text = _state.value.query.text.trim()
            val base = _state.value.products

            if (text.isEmpty()) return base

            return base.filter {
                it.id.contains(text, true) ||
                        it.article.contains(text, true) ||
                        it.branch.contains(text, true) ||
                        it.price.toString().contains(text)
            }
        }

    fun showSearch(show: Boolean) {
        _state.value = _state.value.copy(searchVisible = show)
    }

    fun onQueryChange(value: TextFieldValue) {
        _state.value = _state.value.copy(query = value)
    }

    fun cleanQuery() {
        _state.value = _state.value.copy(query = TextFieldValue())
    }

    fun updateApk(context: Context) {
        viewModelScope.launch { initConfigUseCase.downloadApk(context) }
    }
}
