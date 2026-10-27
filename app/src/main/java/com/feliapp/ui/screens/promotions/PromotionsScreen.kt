package com.feliapp.ui.screens.promotions

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Store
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
                        Column {
                            Text(
                                text = "Panel de Ofertas Comercial",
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

            if (state.formVisible) {
                item {
                    PromotionEditor(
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
                        onCancel = vm::dismissForm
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
                    onEdit = { vm.edit(promotion) },
                    onToggle = { vm.toggleActive(promotion) },
                    onDelete = { deleting = promotion },
                    onDesignFlyer = { designFlyerFor = promotion }
                )
            }
        }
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
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onDesignFlyer: () -> Unit
) {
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

    val maxUsesText = promotion.maxUses?.let { "$it usos máx" } ?: "Sin límite"

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (promotion.active) MaterialTheme.colorScheme.surfaceContainerHigh
            else MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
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
                    text = promotion.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                AssistChip(
                    onClick = {},
                    label = { Text(if (promotion.active) "Activa" else "Inactiva") },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (promotion.active) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                        labelColor = if (promotion.active) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.outline
                    )
                )
            }

            if (promotion.description.isNotBlank()) {
                Text(
                    text = promotion.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = {},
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
                    onClick = {},
                    label = { Text(benefitLabel) }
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
                            onClick = {},
                            label = { Text("POS / Local") },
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
                            onClick = {},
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
                    onClick = onDesignFlyer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Diseñar Flyer", fontWeight = FontWeight.Bold)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onToggle) {
                        Text(if (promotion.active) "Pausar" else "Activar")
                    }
                    TextButton(onClick = onEdit) {
                        Text("Editar")
                    }
                    TextButton(onClick = onDelete) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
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
    onUpdateGroup: (String, (com.feliapp.domain.model.promotion.PromotionComboGroup) -> com.feliapp.domain.model.promotion.PromotionComboGroup) -> Unit,
    onRemoveGroup: (String) -> Unit,
    onAssignProduct: (String, String?) -> Unit,
    onSetQuantity: (String, Int) -> Unit,
    onToggleChannel: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val draft = state.draft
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

            // 1. Datos Generales
            Text(
                "1. Información General",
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
            OutlinedTextField(
                value = draft.description,
                onValueChange = { value -> onDraftChange { it.copy(description = value) } },
                label = { Text("Descripción explicativa para clientes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            // 2. Tipo
            Text(
                "2. Tipo de Promoción",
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
                                    comboMode = if (type == "COMBO") it.comboMode
                                        ?: "ONE_PER_GROUP" else it.comboMode
                                )
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }

            if (draft.type == "COMBO") {
                Text(
                    "Estructura del Combo",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "ALL_PRODUCTS" to "Todos los productos",
                        "ONE_PER_GROUP" to "Uno por grupo"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = draft.comboMode == mode,
                            onClick = { onDraftChange { it.copy(comboMode = mode) } },
                            label = { Text(label) }
                        )
                    }
                }
                if (draft.comboMode == "ONE_PER_GROUP") {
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
                                                quantity = value.toIntOrNull()?.coerceAtLeast(1)
                                                    ?: 1
                                            )
                                        }
                                    },
                                    label = { Text("Cantidad requerida de productos") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                                        "Aceptar cualquier producto seleccionado",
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

            // 3. Productos Incluidos
            Text(
                "3. Productos Incluidos",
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
                    GroupAssignmentRow(product, draft, onAssignProduct)
                } else {
                    val quantity =
                        draft.comboItems.firstOrNull { it.productId == product.id }?.quantity ?: 1
                    OutlinedTextField(
                        value = quantity.toString(),
                        onValueChange = { value ->
                            onSetQuantity(product.id, value.toIntOrNull() ?: 1)
                        },
                        label = { Text("Cantidad requerida de ${product.article}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
            val term = state.search.trim().lowercase()
            state.products.asSequence()
                .filter { it.id !in draft.productIds }
                .filter {
                    term.isBlank() || it.id.contains(term, true) || it.article.contains(
                        term,
                        true
                    ) || it.branch.contains(term, true)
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

            // 4. Condiciones Comerciales
            Text(
                "4. Condiciones Comerciales",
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
                    onDraftChange { it.copy(discountValue = value.toDoubleOrNull() ?: 0.0) }
                },
                label = { Text("Valor del descuento / precio especial") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.minMarginPercent.toString(),
                    onValueChange = { value ->
                        onDraftChange { it.copy(minMarginPercent = value.toDoubleOrNull() ?: 0.0) }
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

            // 5. Canales & Vigencia
            Text(
                "5. Canales de Venta y Vigencia",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox("POS" in draft.channels, { onToggleChannel("POS") })
                Text("POS / Local", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.padding(horizontal = 8.dp))
                Checkbox("WHATSAPP" in draft.channels, { onToggleChannel("WHATSAPP") })
                Text("WhatsApp", style = MaterialTheme.typography.bodyMedium)
            }

            DateTimeField("Fecha / Hora Inicio", draft.startAt) { value ->
                onDraftChange { it.copy(startAt = value) }
            }
            DateTimeField("Fecha / Hora Fin", draft.endAt) { value ->
                onDraftChange { it.copy(endAt = value) }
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
