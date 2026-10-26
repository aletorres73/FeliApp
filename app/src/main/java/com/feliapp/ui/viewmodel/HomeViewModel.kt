package com.feliapp.ui.viewmodel

import android.util.Log
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.data.repositories.FinanceRepository
import com.feliapp.data.repositories.RotationSettingsRepository
import com.feliapp.domain.entities.UpdateState
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.product.AddProductResult
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.RotationSettings
import com.feliapp.domain.usescases.product.AddProductUseCase
import com.feliapp.domain.usescases.product.AssignProductsToGroupUseCase
import com.feliapp.domain.usescases.product.DeleteProductUseCase
import com.feliapp.domain.usescases.product.DestroyProductGroupUseCase
import com.feliapp.domain.usescases.product.ObserveProductsUseCase
import com.feliapp.domain.usescases.product.UpdateItemUseCase
import com.feliapp.ui.screens.stock.products.ProductFilter
import com.feliapp.ui.screens.stock.products.RotationSubFilter
import com.feliapp.ui.screens.stock.products.StockAlertSubFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val addProductUseCase: AddProductUseCase,
    private val removeProductUseCase: DeleteProductUseCase,
    private val assignProductsToGroupUseCase: AssignProductsToGroupUseCase,
    private val destroyProductGroupUseCase: DestroyProductGroupUseCase,
    private val updateItemUseCase: UpdateItemUseCase,
    private val observeProductsUseCase: ObserveProductsUseCase,
    private val financeRepository: FinanceRepository,
    private val rotationSettingsRepository: RotationSettingsRepository,
    private val orderRepository: OrderRepositoryInterface,
    private val productImageRepository: com.feliapp.data.repositories.ProductImageRepository
) : ViewModel() {

    // ----- Overlays -----

    sealed interface HomeOverlay {
        data object None : HomeOverlay
        data class AddToOrder(val product: Product) : HomeOverlay
        data class ConfirmDelete(val product: Product) : HomeOverlay
    }

    data class UiState(
        val loading: Boolean = false,
        val products: List<Product> = emptyList(),
        val suppliers: List<Supplier> = emptyList(),
        val message: String? = null,
        val overlay: HomeOverlay = HomeOverlay.None,
        val searchVisible: Boolean = false,
        val query: TextFieldValue = TextFieldValue(),
        val error: String? = null,
        val updateState: UpdateState = UpdateState.OK,
        val unreadNotificationCount: Int = 0,
        val productFilter: ProductFilter = ProductFilter.ALL,
        val rotationSubFilter: RotationSubFilter = RotationSubFilter.ALL,
        val stockAlertSubFilter: StockAlertSubFilter = StockAlertSubFilter.ALL,
        val rotationSettings: RotationSettings = RotationSettings(),
        val recentSalesMap: Map<String, Float> = emptyMap()
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        observeProducts()
        observeNotifications()
        loadSuppliers()
        observeRotationSettings()
        loadRecentSales()
    }

    fun loadRecentSales() {
        viewModelScope.launch {
            try {
                val historyDays = _state.value.rotationSettings.salesHistoryDays
                val map = orderRepository.getRecentSalesByProduct(historyDays)
                _state.update { it.copy(recentSalesMap = map) }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error loading recent sales: ${e.message}")
            }
        }
    }

    private fun observeRotationSettings() {
        viewModelScope.launch {
            rotationSettingsRepository.settings.collect { settings ->
                _state.update { it.copy(rotationSettings = settings) }
                loadRecentSales()
            }
        }
    }

    private fun loadSuppliers() {
        viewModelScope.launch {
            try {
                val list = financeRepository.getSuppliers()
                _state.update { it.copy(suppliers = list) }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error loading suppliers: ${e.message}")
            }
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
                    _state.value = _state.value.copy(
                        loading = false,
                        products = products.toList() // fuerza nueva referencia
                    )
                }

        }
    }

    private fun observeNotifications() {
        viewModelScope.launch {
            financeRepository.observeNotifications()
                .catch { e ->
                    Log.e(
                        "HomeViewModel",
                        "Error observing notifications: ${e.message}"
                    )
                }
                .collect { notifications ->
                    val unread = notifications.count { !it.read }
                    _state.update { it.copy(unreadNotificationCount = unread) }
                }
        }
    }

    // ----- Reporte -----

    // ----- Mensajes -----

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }

    // ----- Overlays -----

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
                message = if (!result) "No se pudo eliminar; disuelve el grupo antes de borrar un producto padre" else null,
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
        }
    }

    fun processAndUploadProductImage(
        productId: String,
        bitmap: android.graphics.Bitmap,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            val res = productImageRepository.processAndUploadProductImage(productId, bitmap)
            _state.value = _state.value.copy(loading = false)
            if (res.isSuccess) {
                onResult(res.getOrNull())
            } else {
                _state.value =
                    _state.value.copy(message = "Error al procesar/subir imagen de producto")
                onResult(null)
            }
        }
    }

    fun assignProductsToGroup(parentId: String, productIds: List<String>) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            val result = assignProductsToGroupUseCase(parentId, productIds)
            _state.value = _state.value.copy(
                loading = false,
                message = if (result) "Productos agrupados correctamente" else "No se pudieron agrupar los productos"
            )
        }
    }

    fun destroyGroup(parentId: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            val result = destroyProductGroupUseCase(parentId)
            _state.value = _state.value.copy(
                loading = false,
                message = if (result) "Grupo disuelto correctamente" else "No se pudo disolver el grupo"
            )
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

    fun setProductFilter(filter: ProductFilter) {
        _state.update { it.copy(productFilter = filter) }
    }

    fun setRotationSubFilter(sub: RotationSubFilter) {
        _state.update { it.copy(rotationSubFilter = sub) }
    }

    fun setStockAlertSubFilter(sub: StockAlertSubFilter) {
        _state.update { it.copy(stockAlertSubFilter = sub) }
    }
}
