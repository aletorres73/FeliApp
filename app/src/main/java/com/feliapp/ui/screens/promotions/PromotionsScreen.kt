package com.feliapp.ui.screens.promotions

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.model.promotion.PromotionComboGroup
import com.feliapp.domain.services.PromotionFinancialsCalculator
import com.feliapp.ui.viewmodel.PromotionsViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class PromoFilter(val label: String) { ALL("Todas"), ACTIVE("Activas"), INACTIVE("Inactivas") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromotionsScreen(
    onBack: () -> Unit,
    vm: PromotionsViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsState()
    var deleting by remember { mutableStateOf<Promotion?>(null) }
    var designFlyerFor by remember { mutableStateOf<Promotion?>(null) }
    var selectedDetailPromotion by remember { mutableStateOf<Promotion?>(null) }
    var selectedFilter by remember { mutableStateOf(PromoFilter.ALL) }

    val activeCount = state.promotions.count { it.active }
    val filteredPromotions = remember(state.promotions, selectedFilter) {
        when (selectedFilter) {
            PromoFilter.ALL -> state.promotions
            PromoFilter.ACTIVE -> state.promotions.filter { it.active }
            PromoFilter.INACTIVE -> state.promotions.filter { !it.active }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Promociones y Ofertas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Panel Comercial de Ofertas",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$activeCount activas de ${state.promotions.size} promociones configuradas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = vm::startNew,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Crear")
                        }
                    }
                }
            }

            state.error?.let { error ->
                item {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            state.message?.let { message ->
                item {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (state.loading) {
                item {
                    Text(
                        "Cargando promociones...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Listado de Promociones",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PromoFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) }
                            )
                        }
                    }
                }
            }

            if (filteredPromotions.isEmpty() && !state.loading && !state.formVisible) {
                item {
                    Text(
                        text = "No se encontraron promociones en este estado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            items(filteredPromotions, key = { it.id }) { promotion ->
                PromotionCard(
                    promotion = promotion,
                    onViewDetail = { selectedDetailPromotion = promotion },
                    onEdit = { vm.edit(promotion) },
                    onDuplicate = { vm.duplicate(promotion) },
                    onQuickReactivate = { vm.quickReactivate(promotion) },
                    onToggle = { vm.toggleActive(promotion) },
                    onDelete = { deleting = promotion },
                    onDesignFlyer = { designFlyerFor = promotion }
                )
            }
        }
    }

    // Modal Bottom Sheet para Formulario (Creación o Edición)
    if (state.formVisible) {
        PromotionFormBottomSheet(
            state = state,
            onDraftChange = vm::updateDraft,
            onSearchChange = vm::updateSearch,
            onToggleProduct = vm::toggleProduct,
            onAddGroup = vm::addGroup,
            onUpdateGroup = vm::updateGroup,
            onRemoveGroup = vm::removeGroup,
            onAssignProduct = vm::assignProductToGroup,
            onSetQuantity = vm::setProductQuantity,
            onToggleChannel = vm::toggleChannel,
            onSave = vm::save,
            onDismiss = vm::dismissForm
        )
    }

    // Modal Bottom Sheet para Detalle de Promoción
    selectedDetailPromotion?.let { promo ->
        // Mantener sincronizada la promoción del detalle si cambia en el estado
        val currentPromo = state.promotions.firstOrNull { it.id == promo.id } ?: promo
        PromotionDetailBottomSheet(
            promotion = currentPromo,
            allProducts = state.products,
            onDismiss = { selectedDetailPromotion = null },
            onEdit = {
                selectedDetailPromotion = null
                vm.edit(currentPromo)
            },
            onDuplicate = {
                selectedDetailPromotion = null
                vm.duplicate(currentPromo)
            },
            onQuickReactivate = {
                selectedDetailPromotion = null
                vm.quickReactivate(currentPromo)
            },
            onToggle = { vm.toggleActive(currentPromo) },
            onDelete = {
                selectedDetailPromotion = null
                deleting = currentPromo
            },
            onDesignFlyer = {
                selectedDetailPromotion = null
                designFlyerFor = currentPromo
            }
        )
    }

    designFlyerFor?.let { promo ->
        PromoFlyerPreviewDialog(
            promotion = promo,
            allProducts = state.products,
            onDismiss = { designFlyerFor = null }
        )
    }

    deleting?.let { promotion ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar promoción") },
            text = { Text("Se eliminará la promoción '${promotion.name}'. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(promotion); deleting = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PromotionCard(
    promotion: Promotion,
    onViewDetail: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onQuickReactivate: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onDesignFlyer: () -> Unit
) {
    val typeLabel = when (promotion.type) {
        "ROTATION" -> "Rotación / Oferta"
        "TIME_LIMITED" -> "Oferta por Horario"
        "EXPIRATION" -> "Descuento por Vencimiento"
        "COMBO" -> "Combo / Pack"
        else -> promotion.type
    }

    val benefitLabel = when (promotion.discountType) {
        "PERCENT" -> "${promotion.discountValue.toInt()}% OFF"
        "AMOUNT" -> "$ ${promotion.discountValue} OFF"
        "FIXED_PRICE" -> "Precio Fijo $ ${promotion.discountValue}"
        else -> "${promotion.discountValue} (${promotion.discountType})"
    }

    val maxUsesText = promotion.maxUses?.let { "$it usos máx" } ?: "Sin límite"

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (promotion.active) MaterialTheme.colorScheme.surfaceContainerHigh
            else MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewDetail)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = promotion.name.ifBlank { "Promoción Sin Título" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                val isExpired = promotion.isExpired()
                AssistChip(
                    onClick = onViewDetail,
                    label = {
                        Text(
                            when {
                                isExpired -> "Vencida"
                                promotion.active -> "Activa"
                                else -> "Inactiva"
                            }
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = when {
                            isExpired -> MaterialTheme.colorScheme.errorContainer
                            promotion.active -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        labelColor = when {
                            isExpired -> MaterialTheme.colorScheme.onErrorContainer
                            promotion.active -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.outline
                        }
                    )
                )
            }

            if (promotion.description.isNotBlank()) {
                Text(
                    text = promotion.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onViewDetail,
                    label = { Text(typeLabel) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.LocalOffer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
                AssistChip(
                    onClick = onViewDetail,
                    label = { Text(benefitLabel) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if ("POS" in promotion.channels) {
                        AssistChip(
                            onClick = onViewDetail,
                            label = { Text("POS") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Store,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                    if ("WHATSAPP" in promotion.channels) {
                        AssistChip(
                            onClick = onViewDetail,
                            label = { Text("WhatsApp") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.LocalShipping,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }
                Text(
                    text = "Usos: ${promotion.usedCount} / $maxUsesText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Vigencia: ${formatDate(promotion.startAt)} a ${formatDate(promotion.endAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onViewDetail,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Ver detalle",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    val isExpired = promotion.isExpired()
                    if (isExpired) {
                        IconButton(onClick = onQuickReactivate) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Reactivar 7 días",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Duplicar",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = onDesignFlyer) {
                        Icon(
                            Icons.Default.Campaign,
                            contentDescription = "Diseñar Flyer",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    IconButton(
                        onClick = onToggle,
                        enabled = !(isExpired && !promotion.active)
                    ) {
                        Icon(
                            imageVector = if (promotion.active) Icons.Default.PauseCircle else Icons.Default.CheckCircle,
                            contentDescription = when {
                                isExpired && !promotion.active -> "Promoción vencida"
                                promotion.active -> "Pausar"
                                else -> "Activar"
                            },
                            tint = when {
                                isExpired && !promotion.active -> MaterialTheme.colorScheme.outline.copy(
                                    alpha = 0.4f
                                )

                                promotion.active -> MaterialTheme.colorScheme.outline
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PromotionDetailBottomSheet(
    promotion: Promotion,
    allProducts: List<Product>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onQuickReactivate: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onDesignFlyer: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val typeLabel = when (promotion.type) {
        "ROTATION" -> "Rotación / Oferta General"
        "TIME_LIMITED" -> "Oferta por Horario"
        "EXPIRATION" -> "Descuento por Vencimiento"
        "COMBO" -> "Combo / Pack Promocional"
        else -> promotion.type
    }

    val benefitLabel = when (promotion.discountType) {
        "PERCENT" -> "${promotion.discountValue.toInt()}% OFF"
        "AMOUNT" -> "$ ${promotion.discountValue} OFF"
        "FIXED_PRICE" -> "Precio Fijo $ ${promotion.discountValue}"
        else -> "${promotion.discountValue} (${promotion.discountType})"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cabecera del Detalle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = promotion.name.ifBlank { "Promoción Sin Título" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
            }

            val isExpired = promotion.isExpired()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            when {
                                isExpired -> "Vencida"
                                promotion.active -> "Activa"
                                else -> "Inactiva"
                            }
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = when {
                            isExpired -> MaterialTheme.colorScheme.errorContainer
                            promotion.active -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        labelColor = when {
                            isExpired -> MaterialTheme.colorScheme.onErrorContainer
                            promotion.active -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.outline
                        }
                    )
                )
                AssistChip(
                    onClick = {},
                    label = { Text(benefitLabel) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }

            if (promotion.description.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = promotion.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            HorizontalDivider()

            // Productos Incluidos
            Text(
                text = "Productos Incluidos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            val includedProducts = remember(promotion.productIds, allProducts) {
                allProducts.filter { it.id in promotion.productIds }
            }

            if (includedProducts.isEmpty()) {
                Text(
                    text = "No hay productos específicos asociados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    includedProducts.forEach { product ->
                        val qty =
                            promotion.comboItems.firstOrNull { it.productId == product.id }?.quantity
                                ?: promotion.minQuantity.coerceAtLeast(1).toDouble()
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.Inventory,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "${product.branch} - ${product.article}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Cód: ${product.id} · $${"%.2f".format(product.price)}${if (product.saleWeight) "/100g" else " c/u"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = PromotionFinancialsCalculator.formatPromotionQuantity(
                                        qty,
                                        product.saleWeight
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (promotion.type == "COMBO" && promotion.comboGroups.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Estructura de Grupos Combo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                promotion.comboGroups.forEach { group ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = group.name.ifBlank { "Grupo sin nombre" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cantidad requerida: ${group.quantity} | Acepta cualquier producto: ${if (group.acceptAnyProduct) "Sí" else "No"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Condiciones Comerciales
            Text(
                text = "Condiciones Comerciales y Vigencia",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailRow("Valor Descuento / Precio", benefitLabel)
                DetailRow("Margen Mínimo Permitido", "${promotion.minMarginPercent}%")
                DetailRow("Cantidad Mínima de Compra", "${promotion.minQuantity} unidad(es)")
                DetailRow(
                    "Límite Máximo de Usos",
                    promotion.maxUses?.let { "$it usos" } ?: "Sin límite")
                DetailRow("Usos Registrados", "${promotion.usedCount} usos")
                DetailRow(
                    "Canales Habilitados",
                    promotion.channels.joinToString(", ").ifBlank { "Ninguno" })
                DetailRow("Inicio de Vigencia", formatDate(promotion.startAt))
                DetailRow("Fin de Vigencia", formatDate(promotion.endAt))
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Botones de Acción
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Editar")
                }
                Button(
                    onClick = onDesignFlyer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Campaign,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Flyer")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDuplicate,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Duplicar")
                }
                if (isExpired) {
                    Button(
                        onClick = onQuickReactivate,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Reactivar +7d")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggle,
                    enabled = !(isExpired && !promotion.active),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        when {
                            isExpired && !promotion.active -> "Promoción vencida"
                            promotion.active -> "Pausar Promoción"
                            else -> "Activar Promoción"
                        }
                    )
                }
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Eliminar")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PromotionFormBottomSheet(
    state: PromotionsViewModel.UiState,
    onDraftChange: ((Promotion) -> Promotion) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleProduct: (String) -> Unit,
    onAddGroup: () -> Unit,
    onUpdateGroup: (String, (PromotionComboGroup) -> PromotionComboGroup) -> Unit,
    onRemoveGroup: (String) -> Unit,
    onAssignProduct: (String, String?) -> Unit,
    onSetQuantity: (String, Double) -> Unit,
    onToggleChannel: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PromotionEditor(
                state = state,
                onDraftChange = onDraftChange,
                onSearchChange = onSearchChange,
                onToggleProduct = onToggleProduct,
                onAddGroup = onAddGroup,
                onUpdateGroup = onUpdateGroup,
                onRemoveGroup = onRemoveGroup,
                onAssignProduct = onAssignProduct,
                onSetQuantity = onSetQuantity,
                onToggleChannel = onToggleChannel,
                onSave = onSave,
                onCancel = onDismiss
            )
        }
    }
}

@Composable
private fun PromotionEditor(
    state: PromotionsViewModel.UiState,
    onDraftChange: ((Promotion) -> Promotion) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleProduct: (String) -> Unit,
    onAddGroup: () -> Unit,
    onUpdateGroup: (String, (PromotionComboGroup) -> PromotionComboGroup) -> Unit,
    onRemoveGroup: (String) -> Unit,
    onAssignProduct: (String, String?) -> Unit,
    onSetQuantity: (String, Double) -> Unit,
    onToggleChannel: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val draft = state.draft
    var showAdvanced by remember(state.editing, draft.id) { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (state.editing) "Editar Promoción" else "Nueva Promoción Comercial",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // 1. Nombre y Tipo
            Text(
                "1. Nombre y Tipo",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = draft.name,
                onValueChange = { value -> onDraftChange { it.copy(name = value) } },
                label = { Text("Nombre comercial de la promoción") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ROTATION" to "Rotación / Oferta",
                    "TIME_LIMITED" to "Por Horario",
                    "EXPIRATION" to "Vencimiento",
                    "COMBO" to "Combo / Pack"
                ).forEach { (type, label) ->
                    FilterChip(
                        selected = draft.type == type,
                        onClick = {
                            onDraftChange {
                                it.copy(
                                    type = type,
                                    comboMode = if (type == "COMBO") (it.comboMode
                                        ?: "ALL_PRODUCTS") else it.comboMode
                                )
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }

            if (draft.type == "COMBO") {
                val comboUiMode = when {
                    draft.comboMode != "ONE_PER_GROUP" -> "ALL_PRODUCTS"
                    draft.comboGroups.size <= 1 -> "MIX_AND_MATCH"
                    else -> "MULTI_GROUP"
                }
                Text(
                    "Modalidad del Combo",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL_PRODUCTS" to "Pack fijo",
                        "MIX_AND_MATCH" to "Combinables (elegí N)",
                        "MULTI_GROUP" to "Por grupos"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = comboUiMode == mode,
                            onClick = {
                                onDraftChange { current ->
                                    when (mode) {
                                        "ALL_PRODUCTS" -> current.copy(comboMode = "ALL_PRODUCTS")
                                        "MIX_AND_MATCH" -> {
                                            val existing = current.comboGroups.firstOrNull()
                                            current.copy(
                                                comboMode = "ONE_PER_GROUP",
                                                comboGroups = listOf(
                                                    PromotionComboGroup(
                                                        id = existing?.id
                                                            ?: java.util.UUID.randomUUID()
                                                                .toString(),
                                                        name = existing?.name?.ifBlank { "Productos combinables" }
                                                            ?: "Productos combinables",
                                                        productIds = current.productIds,
                                                        quantity = (existing?.quantity
                                                            ?: 2.0).coerceAtLeast(2.0),
                                                        acceptAnyProduct = false
                                                    )
                                                )
                                            )
                                        }

                                        else -> {
                                            val groups = if (current.comboGroups.size >= 2) {
                                                current.comboGroups
                                            } else {
                                                val first = current.comboGroups.firstOrNull()
                                                listOf(
                                                    PromotionComboGroup(
                                                        id = first?.id
                                                            ?: java.util.UUID.randomUUID()
                                                                .toString(),
                                                        name = first?.name?.ifBlank { "Grupo 1" }
                                                            ?: "Grupo 1",
                                                        productIds = first?.productIds?.ifEmpty { current.productIds }
                                                            ?: current.productIds,
                                                        quantity = (first?.quantity
                                                            ?: 1.0).coerceAtLeast(1.0),
                                                        acceptAnyProduct = first?.acceptAnyProduct
                                                            ?: false
                                                    ),
                                                    PromotionComboGroup(
                                                        id = java.util.UUID.randomUUID().toString(),
                                                        name = "Grupo 2",
                                                        productIds = emptyList(),
                                                        quantity = 1.0,
                                                        acceptAnyProduct = false
                                                    )
                                                )
                                            }
                                            current.copy(
                                                comboMode = "ONE_PER_GROUP",
                                                comboGroups = groups
                                            )
                                        }
                                    }
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                if (comboUiMode == "MIX_AND_MATCH") {
                    val mixGroup = draft.comboGroups.firstOrNull() ?: PromotionComboGroup(
                        id = "mix-1",
                        name = "Productos combinables",
                        productIds = draft.productIds,
                        quantity = 2.0,
                        acceptAnyProduct = false
                    )
                    OutlinedTextField(
                        value = mixGroup.quantity.toInt().coerceAtLeast(2).toString(),
                        onValueChange = { value ->
                            val nextQty = (value.toIntOrNull() ?: 2).coerceAtLeast(2).toDouble()
                            onDraftChange { current ->
                                current.copy(
                                    comboMode = "ONE_PER_GROUP",
                                    comboGroups = listOf(
                                        mixGroup.copy(
                                            productIds = current.productIds,
                                            quantity = nextQty,
                                            acceptAnyProduct = false
                                        )
                                    )
                                )
                            }
                        },
                        label = { Text("Cantidad a llevar (combinables entre la lista)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                } else if (comboUiMode == "MULTI_GROUP") {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Grupos Requeridos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(onClick = onAddGroup) { Text("Agregar Grupo") }
                    }
                    draft.comboGroups.forEach { group ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = group.name,
                                    onValueChange = { value ->
                                        onUpdateGroup(group.id) {
                                            it.copy(name = value)
                                        }
                                    },
                                    label = { Text("Nombre del grupo") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = group.quantity.toString(),
                                    onValueChange = { value ->
                                        onUpdateGroup(group.id) {
                                            it.copy(
                                                quantity = value.replace(',', '.').toDoubleOrNull()
                                                    ?.coerceAtLeast(0.001) ?: 1.0
                                            )
                                        }
                                    },
                                    label = { Text("Cantidad requerida de productos") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = group.acceptAnyProduct,
                                        onCheckedChange = { checked ->
                                            onUpdateGroup(group.id) {
                                                it.copy(acceptAnyProduct = checked)
                                            }
                                        }
                                    )
                                    Text(
                                        "Todo el catálogo",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    TextButton(onClick = { onRemoveGroup(group.id) }) {
                                        Text("Quitar", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            // 2. Productos Incluidos
            Text(
                "2. Productos Incluidos (${draft.productIds.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = state.search,
                onValueChange = onSearchChange,
                label = { Text("Buscar producto por código, marca o nombre...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            val selectedProducts = state.products.filter { it.id in draft.productIds }
            selectedProducts.forEach { product ->
                ProductSelectionRow(
                    product = product,
                    selected = true,
                    onToggle = { onToggleProduct(product.id) }
                )
                if (draft.type == "COMBO" && draft.comboMode == "ONE_PER_GROUP") {
                    if (draft.comboGroups.size >= 2) {
                        GroupAssignmentRow(product, draft, onAssignProduct)
                    }
                } else {
                    val quantity =
                        draft.comboItems.firstOrNull { it.productId == product.id }?.quantity
                            ?: if (product.saleWeight) 0.2 else 1.0
                    if (product.saleWeight) {
                        val grams = quantity.toGramsInt()
                        OutlinedTextField(
                            value = grams.toString(),
                            onValueChange = { value ->
                                val parsedGrams = value.toIntOrNull()?.coerceAtLeast(1) ?: 100
                                onSetQuantity(product.id, parsedGrams / 1000.0)
                            },
                            label = { Text("Gramos de ${product.article} (ej: 200)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WEIGHT_GRAM_PRESETS.forEach { presetGrams ->
                                FilterChip(
                                    selected = grams == presetGrams,
                                    onClick = { onSetQuantity(product.id, presetGrams / 1000.0) },
                                    label = { Text(gramPresetLabel(presetGrams)) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = quantity.toInt().coerceAtLeast(1).toString(),
                            onValueChange = { value ->
                                onSetQuantity(
                                    product.id,
                                    (value.toIntOrNull() ?: 1).coerceAtLeast(1).toDouble()
                                )
                            },
                            label = { Text("Cantidad requerida de ${product.article}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }
            val term = state.search.trim().lowercase()
            state.products.asSequence()
                .filter { it.id !in draft.productIds }
                .filter {
                    term.isBlank() || it.id.contains(
                        term,
                        ignoreCase = true
                    ) || it.article.contains(
                        term,
                        ignoreCase = true
                    ) || it.branch.contains(term, ignoreCase = true)
                }
                .take(6)
                .forEach { product ->
                    ProductSelectionRow(
                        product = product,
                        selected = false,
                        onToggle = { onToggleProduct(product.id) }
                    )
                }

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            // 3. Beneficio y Margen en Vivo
            Text(
                "3. Beneficio y Margen en Vivo",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "PERCENT" to "% Descuento",
                    "AMOUNT" to "Importe $",
                    "FIXED_PRICE" to "Precio Fijo"
                ).forEach { (type, label) ->
                    FilterChip(
                        selected = draft.discountType == type,
                        onClick = { onDraftChange { it.copy(discountType = type) } },
                        label = { Text(label) }
                    )
                }
            }
            OutlinedTextField(
                value = draft.discountValue.toString(),
                onValueChange = { value ->
                    onDraftChange {
                        it.copy(
                            discountValue = value.replace(',', '.').toDoubleOrNull() ?: 0.0
                        )
                    }
                },
                label = { Text("Valor del descuento / precio especial") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            PromotionFinancialSummaryCard(
                promotion = draft,
                products = state.products,
                onAdjustMinMargin = { nextMin ->
                    onDraftChange { it.copy(minMarginPercent = nextMin) }
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            // 4. Vigencia rápida
            Text(
                "4. Vigencia",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "TODAY" to "Hoy",
                    "7D" to "7 días",
                    "30D" to "30 días"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val now = System.currentTimeMillis()
                            val end = if (key == "TODAY") {
                                Calendar.getInstance().apply {
                                    timeInMillis = now
                                    set(Calendar.HOUR_OF_DAY, 23)
                                    set(Calendar.MINUTE, 59)
                                    set(Calendar.SECOND, 59)
                                    set(Calendar.MILLISECOND, 999)
                                }.timeInMillis
                            } else {
                                val days = if (key == "7D") 7L else 30L
                                now + days * 24 * 60 * 60 * 1000L
                            }
                            onDraftChange { it.copy(startAt = now, endAt = end) }
                        },
                        label = { Text(label) }
                    )
                }
            }
            DateTimeField("Fecha / Hora Inicio", draft.startAt) { value ->
                onDraftChange { it.copy(startAt = value) }
            }
            DateTimeField("Fecha / Hora Fin", draft.endAt) { value ->
                onDraftChange { it.copy(endAt = value) }
            }

            // 5. Opciones Avanzadas Colapsables
            OutlinedButton(
                onClick = { showAdvanced = !showAdvanced },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Opciones avanzadas (Margen ${draft.minMarginPercent}%, ${
                            draft.channels.joinToString(
                                "/"
                            )
                        })",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Icon(
                        imageVector = if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            if (showAdvanced) {
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { value -> onDraftChange { it.copy(description = value) } },
                    label = { Text("Descripción explicativa para clientes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.minMarginPercent.toString(),
                        onValueChange = { value ->
                            onDraftChange {
                                it.copy(
                                    minMarginPercent = value.replace(',', '.').toDoubleOrNull()
                                        ?: 0.0
                                )
                            }
                        },
                        label = { Text("Margen mín %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = draft.minQuantity.toString(),
                        onValueChange = { value ->
                            onDraftChange { it.copy(minQuantity = value.toIntOrNull() ?: 1) }
                        },
                        label = { Text("Cant. mínima") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = draft.maxUses?.toString().orEmpty(),
                    onValueChange = { value ->
                        onDraftChange { it.copy(maxUses = value.toIntOrNull()?.coerceAtLeast(1)) }
                    },
                    label = { Text("Límite máximo de usos (vacío = sin límite)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox("POS" in draft.channels, { onToggleChannel("POS") })
                    Text("POS / Local", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.padding(horizontal = 8.dp))
                    Checkbox("WHATSAPP" in draft.channels, { onToggleChannel("WHATSAPP") })
                    Text("WhatsApp", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = draft.active,
                        onCheckedChange = { checked -> onDraftChange { it.copy(active = checked) } }
                    )
                    Text(
                        "Promoción activa e inmediatamente aplicable",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancelar") }
                Button(
                    onClick = onSave,
                    enabled = !state.saving,
                    modifier = Modifier.weight(1f)
                ) { Text(if (state.saving) "Guardando..." else "Guardar Promoción") }
            }
        }
    }
}

@Composable
private fun ProductSelectionRow(product: Product, selected: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = selected, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f)) {
            Text(
                "${product.branch} - ${product.article}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Cód: ${product.id} · $${"%.2f".format(product.price)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!selected) TextButton(onClick = onToggle) { Text("Agregar") }
    }
}

@Composable
private fun GroupAssignmentRow(
    product: Product,
    draft: Promotion,
    onAssignProduct: (String, String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val assigned = draft.comboGroups.firstOrNull { product.id in it.productIds }
    Column {
        OutlinedButton(onClick = { expanded = true }) {
            Text("Grupo: ${assigned?.name ?: "Sin grupo"}")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Sin grupo") },
                onClick = { onAssignProduct(product.id, null); expanded = false }
            )
            draft.comboGroups.forEach { group ->
                DropdownMenuItem(
                    text = { Text(group.name) },
                    onClick = { onAssignProduct(product.id, group.id); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun DateTimeField(label: String, value: Long, onValueChange: (Long) -> Unit) {
    val context = LocalContext.current
    val calendar = remember(value) { Calendar.getInstance().apply { timeInMillis = value } }
    val formatter =
        remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-AR")) }
    OutlinedButton(
        onClick = {
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    val selected = Calendar.getInstance().apply {
                        timeInMillis = value
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, day)
                    }
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            selected.set(Calendar.HOUR_OF_DAY, hour)
                            selected.set(Calendar.MINUTE, minute)
                            selected.set(Calendar.SECOND, 0)
                            selected.set(Calendar.MILLISECOND, 0)
                            onValueChange(selected.timeInMillis)
                        },
                        selected.get(Calendar.HOUR_OF_DAY),
                        selected.get(Calendar.MINUTE),
                        true
                    ).show()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$label:")
            Text(
                formatter.format(Date(value)),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-AR")).format(
        Date(
            timestamp
        )
    )
}
