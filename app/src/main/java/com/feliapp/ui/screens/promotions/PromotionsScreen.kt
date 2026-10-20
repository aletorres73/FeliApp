package com.feliapp.ui.screens.promotions

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromotionsScreen(
    onBack: () -> Unit,
    vm: PromotionsViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsState()
    var deleting by remember { mutableStateOf<Promotion?>(null) }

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
                },
                actions = {
                    IconButton(onClick = vm::startNew) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nueva promoción",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
            if (state.loading) item {
                Text(
                    "Cargando promociones...",
                    style = MaterialTheme.typography.bodyMedium
                )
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
                Text(
                    text = "Promociones configuradas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(state.promotions, key = { it.id }) { promotion ->
                PromotionCard(
                    promotion = promotion,
                    onEdit = { vm.edit(promotion) },
                    onToggle = { vm.toggleActive(promotion) },
                    onDelete = { deleting = promotion }
                )
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (state.editing) "Editar promoción" else "Nueva promoción",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = draft.name,
                onValueChange = { value -> onDraftChange { it.copy(name = value) } },
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = draft.description,
                onValueChange = { value -> onDraftChange { it.copy(description = value) } },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Text(
                "Tipo de promoción",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ROTATION" to "Rotación",
                    "TIME_LIMITED" to "Horario",
                    "EXPIRATION" to "Vencimiento",
                    "COMBO" to "Combo"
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
                    "Combinación",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "ALL_PRODUCTS" to "Todos",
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
                        Text("Grupos requeridos", style = MaterialTheme.typography.titleSmall)
                        OutlinedButton(onClick = onAddGroup) { Text("Agregar grupo") }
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
                                            it.copy(
                                                name = value
                                            )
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
                                    label = { Text("Cantidad requerida") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = group.acceptAnyProduct,
                                        onCheckedChange = { checked ->
                                            onUpdateGroup(group.id) {
                                                it.copy(
                                                    acceptAnyProduct = checked
                                                )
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

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                "Productos incluidos",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = state.search,
                onValueChange = onSearchChange,
                label = { Text("Buscar producto por código, marca o nombre") },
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
                            onSetQuantity(
                                product.id,
                                value.toIntOrNull() ?: 1
                            )
                        },
                        label = { Text("Cantidad de ${product.article}") },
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

            Text(
                "Condiciones comerciales",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "PERCENT" to "% Descuento",
                    "AMOUNT" to "Importe $",
                    "FIXED_PRICE" to "Precio fijo"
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
                            discountValue = value.toDoubleOrNull() ?: 0.0
                        )
                    }
                },
                label = { Text("Descuento / precio especial") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = draft.minMarginPercent.toString(),
                onValueChange = { value ->
                    onDraftChange {
                        it.copy(
                            minMarginPercent = value.toDoubleOrNull() ?: 0.0
                        )
                    }
                },
                label = { Text("Margen mínimo %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = draft.minQuantity.toString(),
                onValueChange = { value ->
                    onDraftChange {
                        it.copy(
                            minQuantity = value.toIntOrNull() ?: 1
                        )
                    }
                },
                label = { Text("Cantidad mínima") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = draft.maxUses?.toString().orEmpty(),
                onValueChange = { value ->
                    onDraftChange {
                        it.copy(
                            maxUses = value.toIntOrNull()?.coerceAtLeast(1)
                        )
                    }
                },
                label = { Text("Usos máximos (vacío = sin límite)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Text("Usos registrados: ${draft.usedCount}", style = MaterialTheme.typography.bodySmall)

            Text(
                "Canales de venta",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox("POS" in draft.channels, { onToggleChannel("POS") })
                Text("POS / Local", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.padding(horizontal = 8.dp))
                Checkbox("WHATSAPP" in draft.channels, { onToggleChannel("WHATSAPP") })
                Text("WhatsApp", style = MaterialTheme.typography.bodyMedium)
            }

            DateTimeField("Fecha / Hora Inicio", draft.startAt) { value ->
                onDraftChange {
                    it.copy(
                        startAt = value
                    )
                }
            }
            DateTimeField(
                "Fecha / Hora Fin",
                draft.endAt
            ) { value -> onDraftChange { it.copy(endAt = value) } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = draft.active,
                    onCheckedChange = { checked -> onDraftChange { it.copy(active = checked) } })
                Text(
                    "Promoción activa",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancelar") }
                Button(
                    onClick = onSave,
                    enabled = !state.saving,
                    modifier = Modifier.weight(1f)
                ) { Text(if (state.saving) "Guardando..." else "Guardar") }
            }
        }
    }
}

@Composable
private fun ProductSelectionRow(product: Product, selected: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = selected, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f)) {
            Text(
                "${product.branch} - ${product.article}",
                style = MaterialTheme.typography.bodyMedium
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
        Text("$label: ${formatter.format(Date(value))}")
    }
}

@Composable
private fun PromotionCard(
    promotion: Promotion,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                Text(
                    text = if (promotion.active) "Activa" else "Inactiva",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (promotion.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
            Text(
                text = "${promotion.type} · Descuento: ${promotion.discountValue} (${promotion.discountType})",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Productos: ${promotion.productIds.size} · Usos: ${promotion.usedCount}/${promotion.maxUses ?: "sin límite"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Vigencia: ${
                    SimpleDateFormat(
                        "dd/MM/yyyy HH:mm",
                        Locale.forLanguageTag("es-AR")
                    ).format(Date(promotion.startAt))
                } a ${
                    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-AR")).format(
                        Date(promotion.endAt)
                    )
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onToggle) {
                    Text(if (promotion.active) "Desactivar" else "Activar")
                }
                TextButton(onClick = onEdit) { Text("Editar") }
                TextButton(onClick = onDelete) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
