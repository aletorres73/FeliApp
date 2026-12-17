package com.feliapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feliapp.domain.interfaces.PromotionRepositoryInterface
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.model.promotion.PromotionComboGroup
import com.feliapp.domain.model.promotion.PromotionComboItem
import com.feliapp.domain.usescases.product.ObserveProductsUseCase
import com.feliapp.domain.usescases.promotion.ObservePromotionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class PromotionsViewModel @Inject constructor(
    private val observePromotions: ObservePromotionsUseCase,
    private val observeProducts: ObserveProductsUseCase,
    private val repository: PromotionRepositoryInterface
) : ViewModel() {
    data class UiState(
        val promotions: List<Promotion> = emptyList(),
        val products: List<Product> = emptyList(),
        val draft: Promotion = Promotion(),
        val formVisible: Boolean = false,
        val editing: Boolean = false,
        val loading: Boolean = true,
        val saving: Boolean = false,
        val search: String = "",
        val message: String? = null,
        val error: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            observePromotions()
                .catch { error ->
                    _state.update {
                        it.copy(
                            loading = false,
                            error = "No se pudieron cargar las promociones: ${error.message}"
                        )
                    }
                }
                .collect { promotions ->
                    _state.update {
                        it.copy(
                            promotions = promotions,
                            loading = false,
                            error = null
                        )
                    }
                }
        }
        viewModelScope.launch {
            observeProducts()
                .catch { error ->
                    _state.update {
                        it.copy(
                            loading = false,
                            error = "No se pudieron cargar los productos: ${error.message}"
                        )
                    }
                }
                .collect { products -> _state.update { it.copy(products = products.filter(Product::active)) } }
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val now = System.currentTimeMillis()
                val expiredActive =
                    _state.value.promotions.filter { it.active && it.isExpired(now) }
                expiredActive.forEach { promotion ->
                    try {
                        repository.update(promotion.copy(active = false, updatedAt = now))
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        // Se reintentará en el próximo ciclo o al recargar el snapshot.
                    }
                }
            }
        }
    }

    fun startNew() {
        val now = System.currentTimeMillis()
        _state.update {
            it.copy(
                draft = Promotion(
                    startAt = now,
                    endAt = now + 7 * 24 * 60 * 60 * 1000L,
                    createdAt = now,
                    updatedAt = now
                ),
                formVisible = true,
                editing = false,
                search = "",
                message = null,
                error = null
            )
        }
    }

    fun edit(promotion: Promotion) {
        val items = promotion.productIds.map { id ->
            PromotionComboItem(
                id,
                promotion.comboItems.firstOrNull { it.productId == id }?.quantity
                    ?: promotion.minQuantity.coerceAtLeast(1).toDouble()
            )
        }
        _state.update {
            it.copy(
                draft = promotion.copy(
                    comboMode = promotion.comboMode
                        ?: if (promotion.comboGroups.isNotEmpty()) "ONE_PER_GROUP" else "ALL_PRODUCTS",
                    comboItems = items
                ),
                formVisible = true,
                editing = true,
                search = "",
                message = null,
                error = null
            )
        }
    }

    fun duplicate(promotion: Promotion) {
        val now = System.currentTimeMillis()
        val items = promotion.productIds.map { id ->
            PromotionComboItem(
                id,
                promotion.comboItems.firstOrNull { it.productId == id }?.quantity
                    ?: promotion.minQuantity.coerceAtLeast(1).toDouble()
            )
        }
        _state.update {
            it.copy(
                draft = promotion.copy(
                    id = "",
                    name = "${promotion.name} (copia)",
                    comboMode = promotion.comboMode
                        ?: if (promotion.comboGroups.isNotEmpty()) "ONE_PER_GROUP" else "ALL_PRODUCTS",
                    comboItems = items,
                    usedCount = 0,
                    active = true,
                    startAt = now,
                    endAt = now + 7 * 24 * 60 * 60 * 1000L,
                    createdAt = now,
                    updatedAt = now
                ),
                formVisible = true,
                editing = false,
                search = "",
                message = null,
                error = null
            )
        }
    }

    fun quickReactivate(promotion: Promotion) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            try {
                repository.update(
                    promotion.copy(
                        startAt = now,
                        endAt = now + 7 * 24 * 60 * 60 * 1000L,
                        active = true,
                        updatedAt = now
                    )
                )
                _state.update {
                    it.copy(
                        message = "Promoción \"${promotion.name}\" reactivada por 7 días.",
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(error = "No se pudo reactivar la promoción: ${error.message}") }
            }
        }
    }

    fun dismissForm() {
        _state.update { it.copy(formVisible = false, error = null) }
    }

    fun updateDraft(transform: (Promotion) -> Promotion) {
        _state.update { it.copy(draft = transform(it.draft), error = null) }
    }

    fun updateSearch(value: String) {
        _state.update { it.copy(search = value) }
    }

    fun toggleProduct(productId: String) {
        val product = _state.value.products.firstOrNull { it.id == productId }
        val defaultQty = if (product?.saleWeight == true) 0.2 else 1.0
        updateDraft { draft ->
            val selected = productId in draft.productIds
            val ids = if (selected) draft.productIds - productId else draft.productIds + productId
            val comboItems = if (selected) {
                draft.comboItems.filterNot { it.productId == productId }
            } else {
                draft.comboItems + PromotionComboItem(productId, defaultQty)
            }
            val updatedGroups =
                if (draft.type == "COMBO" && draft.comboMode == "ONE_PER_GROUP" && draft.comboGroups.size == 1) {
                    listOf(draft.comboGroups[0].copy(productIds = ids, acceptAnyProduct = false))
                } else {
                    draft.comboGroups.map { group -> group.copy(productIds = group.productIds - productId) }
            }
            draft.copy(
                productIds = ids,
                comboItems = comboItems,
                comboGroups = updatedGroups
            )
        }
    }

    fun addGroup() {
        updateDraft { draft ->
            val number = draft.comboGroups.size + 1
            draft.copy(
                comboGroups = draft.comboGroups + PromotionComboGroup(
                    UUID.randomUUID().toString(), "Grupo $number"
                )
            )
        }
    }

    fun updateGroup(groupId: String, transform: (PromotionComboGroup) -> PromotionComboGroup) {
        updateDraft { draft ->
            draft.copy(comboGroups = draft.comboGroups.map { if (it.id == groupId) transform(it) else it })
        }
    }

    fun removeGroup(groupId: String) {
        updateDraft { draft -> draft.copy(comboGroups = draft.comboGroups.filterNot { it.id == groupId }) }
    }

    fun assignProductToGroup(productId: String, groupId: String?) {
        updateDraft { draft ->
            val groups = draft.comboGroups.map { group ->
                val withoutProduct = group.copy(productIds = group.productIds - productId)
                if (group.id == groupId) withoutProduct.copy(productIds = withoutProduct.productIds + productId) else withoutProduct
            }
            draft.copy(comboGroups = groups)
        }
    }

    fun setProductQuantity(productId: String, quantity: Double) {
        val product = _state.value.products.firstOrNull { it.id == productId }
        val safeQuantity = if (product?.saleWeight == true) {
            quantity.coerceAtLeast(0.001)
        } else {
            quantity.coerceAtLeast(1.0)
        }
        updateDraft { draft ->
            val updated =
                draft.comboItems.map { if (it.productId == productId) it.copy(quantity = safeQuantity) else it }
            draft.copy(
                comboItems = if (updated.any { it.productId == productId }) updated else updated + PromotionComboItem(
                    productId,
                    safeQuantity
                )
            )
        }
    }

    fun toggleChannel(channel: String) {
        updateDraft { draft ->
            val channels =
                if (channel in draft.channels) draft.channels - channel else draft.channels + channel
            draft.copy(channels = channels)
        }
    }

    fun toggleActive(promotion: Promotion) {
        if (!promotion.active && promotion.isExpired()) {
            _state.update {
                it.copy(error = "No se puede activar una promoción vencida. Editá la fecha de vigencia primero.")
            }
            return
        }

        viewModelScope.launch {
            try {
                repository.update(
                    promotion.copy(
                        active = !promotion.active,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                _state.update {
                    it.copy(
                        message = "Estado de promocion actualizado.",
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(error = "No se pudo actualizar la promocion: ${error.message}") }
            }
        }
    }

    fun delete(promotion: Promotion) {
        viewModelScope.launch {
            try {
                repository.delete(promotion.id)
                _state.update { it.copy(message = "Promocion eliminada.", error = null) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(error = "No se pudo eliminar la promocion: ${error.message}") }
            }
        }
    }

    fun save() {
        val current = _state.value
        val draft = current.draft
        val isValidCombo = draft.type != "COMBO" || when (draft.comboMode ?: "ALL_PRODUCTS") {
            "ONE_PER_GROUP" -> {
                if (draft.comboGroups.size >= 2) {
                    draft.comboGroups.all { it.quantity > 0.0 && (it.acceptAnyProduct || it.productIds.isNotEmpty()) }
                } else if (draft.comboGroups.size == 1) {
                    val single = draft.comboGroups[0]
                    single.quantity >= 2.0 && (single.acceptAnyProduct || single.productIds.isNotEmpty())
                } else {
                    false
                }
            }
            else -> draft.productIds.distinct().size >= 2
        }
        val validationError = when {
            draft.name.isBlank() -> "Ingresa el nombre de la promocion."
            !isValidCombo -> "Configura un combo válido (2+ productos en pack, combinables de 2+ unidades, o 2+ grupos)."
            draft.type != "COMBO" && draft.productIds.isEmpty() -> "Selecciona al menos un producto."
            draft.discountValue < 0.0 -> "El descuento no puede ser negativo."
            draft.minQuantity < 1 -> "La cantidad minima debe ser al menos 1."
            draft.minMarginPercent < 0.0 -> "El margen minimo no puede ser negativo."
            draft.endAt < draft.startAt -> "La fecha de fin debe ser posterior a la fecha de inicio."
            draft.channels.isEmpty() -> "Selecciona al menos un canal."
            else -> null
        }
        if (validationError != null) {
            _state.update { it.copy(error = validationError) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            try {
                val now = System.currentTimeMillis()
                val isExpired = draft.isExpired(now)
                val resolvedActive = if (isExpired) false else draft.active
                if (current.editing) {
                    repository.update(draft.copy(active = resolvedActive, updatedAt = now))
                } else {
                    repository.save(
                        draft.copy(
                            id = "",
                            active = resolvedActive,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
                _state.update {
                    it.copy(
                        saving = false,
                        formVisible = false,
                        editing = false,
                        message = if (isExpired) {
                            "Promoción guardada como inactiva porque la fecha de vigencia ya venció."
                        } else {
                            "Promocion guardada."
                        },
                        error = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        saving = false,
                        error = "No se pudo guardar la promocion: ${error.message}"
                    )
                }
            }
        }
    }
}
