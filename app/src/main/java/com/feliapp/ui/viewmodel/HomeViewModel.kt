package com.feliapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.entities.AddProductResult
import com.feliapp.domain.model.Product
import com.feliapp.domain.model.StockLevel
import com.feliapp.domain.model.stockLevel
import com.feliapp.domain.usescases.product.AddProductUseCase
import com.feliapp.domain.usescases.product.DeleteProductUseCase
import com.feliapp.domain.usescases.product.GetLastProductAddedUseCase
import com.feliapp.domain.usescases.product.GetProductsUseCase
import com.feliapp.domain.usescases.product.UpdateItemUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val addProductUseCase: AddProductUseCase,
    private val removeProductUseCase: DeleteProductUseCase,
    private val getProductsUseCase: GetProductsUseCase,
    private val getLastProductAddedUseCase: GetLastProductAddedUseCase,
    private val updateItemUseCase: UpdateItemUseCase,
) : ViewModel() {

    // ----- Overlays posibles -----

    sealed interface HomeOverlay {
        data object None : HomeOverlay
        data class AddToOrder(val product: Product) : HomeOverlay
        data class EditProduct(val product: Product) : HomeOverlay
        data class ConfirmDelete(val product: Product) : HomeOverlay
        data object NewProduct : HomeOverlay
        data class RestockReport(val items: List<Product>) : HomeOverlay
    }

    data class UiState(
        val loading: Boolean = false,
        val message: String? = null,
        val overlay: HomeOverlay = HomeOverlay.None,
        val searchVisible: Boolean = false,
        val query: TextFieldValue = TextFieldValue()
    )

    var state by mutableStateOf(UiState())
        private set

    private var productListCache: List<Product> = emptyList()

    init {
        loadProducts()
    }

    // función que arma el reporte y abre el overlay
    fun openRestockReport() {
        // calculamos productos que no están OK, priorizando CRITICAL
        val report = productListCache
            .filter { it.stockLevel() != StockLevel.OK }
            .sortedWith(
                compareBy(
                    { it.stockLevel() }, // StockLevel tiene un ordinal; CRITICAL < LOW < OK si definido así
                    { if (it.saleWeight) it.weight else it.stock.toFloat() } // ordenar por cantidad remanente
                )
            )
        state = state.copy(overlay = HomeOverlay.RestockReport(report))
    }


    private fun loadProducts() {
        viewModelScope.launch {
            state = state.copy(loading = true)

            productListCache = getProductsUseCase()

            state = state.copy(
                loading = false,
                message = if (productListCache.isEmpty())
                    "No hay productos cargados"
                else null
            )
        }
    }

    // ----- mensajes -----

    fun clearMessage() {
        state = state.copy(message = null)
    }

    // ----- overlays -----

    fun openNewProduct() {
        state = state.copy(overlay = HomeOverlay.NewProduct)
    }

    fun openEdit(product: Product) {
        state = state.copy(overlay = HomeOverlay.EditProduct(product))
    }

    fun openDelete(product: Product) {
        state = state.copy(overlay = HomeOverlay.ConfirmDelete(product))
    }

    fun openAddToOrder(product: Product) {
        state = state.copy(overlay = HomeOverlay.AddToOrder(product))
    }

    fun closeOverlay() {
        state = state.copy(overlay = HomeOverlay.None)
    }

    // ----- acciones -----

    fun addProduct(data: Product) {
        viewModelScope.launch {
            state = state.copy(loading = true)
            when (addProductUseCase(data)) {
                is AddProductResult.Success -> {
                    val last = getLastProductAddedUseCase()
                    productListCache = productListCache + last

                    state = state.copy(
                        loading = false,
                        message = "Producto agregado correctamente",
                        overlay = HomeOverlay.None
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
                        message = "Error al agregar el producto"
                    )
                }
            }
        }
    }

    fun removeProduct(productId: String) {
        viewModelScope.launch {
            state = state.copy(loading = true)
            if (removeProductUseCase(productId)) {
                productListCache = productListCache.filter {
                    it.id != productId
                }

                state = state.copy(
                    loading = false,
                    overlay = HomeOverlay.None
                )

            } else {
                state = state.copy(
                    loading = false,
                    message = "No se pudo eliminar el producto"
                )
            }
        }
    }

    val filteredProducts: List<Product>
        get() {
            val text = state.query.text.trim()

            if (text.isEmpty()) return productListCache

            return productListCache.filter {
                it.id.contains(text, ignoreCase = true) ||
                        it.article.contains(text, ignoreCase = true) ||
                        it.branch.contains(text, ignoreCase = true) ||
                        it.price.toString().contains(text)
            }
        }


    fun updateProduct(data: Product) {
        viewModelScope.launch {
            state = state.copy(loading = true)
            if (updateItemUseCase(data)) {
                productListCache = productListCache.map {
                    if (it.id == data.id) data else it
                }

                state = state.copy(
                    loading = false,
                    message = "Producto actualizado correctamente",
                    overlay = HomeOverlay.None
                )

            } else {
                state = state.copy(
                    loading = false,
                    message = "Error al actualizar el producto"
                )
            }
        }
    }

    // funciones de búsqueda
    fun showSearch(show: Boolean) {
        state = state.copy(searchVisible = show)
    }

    fun onQueryChange(value: TextFieldValue) {
        state = state.copy(query = value)
    }

    fun cleanQuery() {
        state = state.copy(query = TextFieldValue())
    }

    /*  private fun search() {
          val text = state.query.text.trim()

          if (text.isEmpty()) {
              state = state.copy(
                  productList = productListCache,
                  message = null
              )
              return
          }

          val result = productListCache.filter {
              it.id.contains(text, ignoreCase = true) ||
                      it.article.contains(text, ignoreCase = true) ||
                      it.branch.contains(text, ignoreCase = true) ||
                      it.price.toString().contains(text)
          }

          state = if (result.isNotEmpty()) {
              state.copy(
                  productList = result,
                  message = null
              )
          } else {
              state.copy(
                  productList = emptyList(),
                  message = "No se encontraron resultados"
              )
          }
      }*/


}
