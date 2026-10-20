package com.feliapp.ui.screens.common


import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feliapp.domain.entities.toDoubleSafe
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.ProductFormEvent
import com.feliapp.domain.model.product.reduce
import com.feliapp.domain.model.product.toFormState
import com.feliapp.domain.model.product.toProductOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ProductForm(
    product: Product,
    modifier: Modifier = Modifier,
    showScanner: Boolean = false,
    availableProducts: List<Product> = emptyList(),
    onScan: ((String) -> Unit)? = null,
    onValidityChange: (Boolean) -> Unit = {},
    onChange: (Product) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    // 1. Centralizamos los FocusRequesters en un remember para evitar recrearlos
    val fr = remember {
        object {
            val branch = FocusRequester()
            val article = FocusRequester()
            val cost = FocusRequester()
            val gains = FocusRequester()
            val price = FocusRequester()
            val stock = FocusRequester()
            val weight = FocusRequester()
        }
    }

    // 2. Estado local: Se reinicia solo si cambia el ID del producto
    var state by remember(product.id) {
        mutableStateOf(product.toFormState())
    }
    var parentMenuExpanded by remember(product.id) { mutableStateOf(false) }
    var comboMenuExpanded by remember(product.id) { mutableStateOf(false) }

    LaunchedEffect(state) {
        onValidityChange(state.toProductOrNull() != null)
    }

    // 3. Función Dispatch: Garantiza actualización local y notificación al padre
    fun dispatch(event: ProductFormEvent) {
        val newState = state.reduce(event)
        state = newState
        onValidityChange(newState.toProductOrNull() != null)
        newState.toProductOrNull()?.let(onChange)
    }

    // Usamos un Modifier base para los campos para evitar problemas de herencia
    val fieldModifier = Modifier.fillMaxWidth()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        if (showScanner) {
            OutlinedTextField(
                modifier = fieldModifier,
                value = state.id,
                onValueChange = { dispatch(ProductFormEvent.IdChanged(it)) },
                label = { Text("Código") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { onScan?.invoke(state.id) }) {
                        Icon(Icons.Filled.Scanner, contentDescription = "Escanear")
                    }
                }
            )
        }

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.branch),
            value = state.branch,
            onValueChange = { dispatch(ProductFormEvent.BranchChanged(it)) },
            label = { Text("Marca") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { fr.article.requestFocus() })
        )

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.article),
            value = state.article,
            onValueChange = { dispatch(ProductFormEvent.ArticleChanged(it)) },
            label = { Text("Artículo") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { fr.cost.requestFocus() })
        )

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.cost),
            value = state.cost,
            onValueChange = { dispatch(ProductFormEvent.CostChanged(it)) },
            label = { Text("Costo") },
            prefix = { Text("$") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { fr.gains.requestFocus() })
        )

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.gains),
            value = state.gains,
            onValueChange = { dispatch(ProductFormEvent.GainsChanged(it)) },
            label = { Text("Ganancia") },
            prefix = { Text("%") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { fr.price.requestFocus() })
        )

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.price),
            value = state.price,
            onValueChange = { dispatch(ProductFormEvent.PriceChanged(it)) },
            label = { Text("Precio") },
            prefix = { Text("$") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = {
                    if (state.saleWeight) fr.weight.requestFocus() else fr.stock.requestFocus()
                }
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Venta por peso")
            Switch(
                checked = state.saleWeight,
                onCheckedChange = { dispatch(ProductFormEvent.SaleWeightChanged(it)) }
            )
        }

        if (state.saleWeight) {
            OutlinedTextField(
                modifier = fieldModifier.focusRequester(fr.weight),
                value = state.weight,
                onValueChange = { dispatch(ProductFormEvent.WeightChanged(it)) },
                label = { Text("Peso disponible") },
                suffix = { Text("kg") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                singleLine = true,
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    dispatch(ProductFormEvent.WeightChanged(state.weight))
                })
            )
        } else {
            OutlinedTextField(
                modifier = fieldModifier.focusRequester(fr.stock),
                value = state.stock,
                onValueChange = { dispatch(ProductFormEvent.StockChanged(it)) },
                label = { Text("Stock") },
                suffix = { Text("unidades") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                singleLine = true,
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
        }
        Spacer(Modifier.height(12.dp))
        Text("Vencimiento", style = MaterialTheme.typography.titleSmall)
        val expirationText = state.expirationDate?.let {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))
        }.orEmpty()
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                modifier = Modifier.weight(1f),
                value = expirationText,
                onValueChange = {},
                readOnly = true,
                label = { Text("Fecha") },
                singleLine = true
            )
            TextButton(onClick = {
                val calendar = Calendar.getInstance().apply {
                    state.expirationDate?.let { timeInMillis = it }
                }
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        val selected = Calendar.getInstance().apply {
                            clear()
                            set(year, month, day, 0, 0, 0)
                        }
                        dispatch(ProductFormEvent.ExpirationDateChanged(selected.timeInMillis))
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
                ).show()
            }) { Text("Elegir") }
            if (state.expirationDate != null) {
                TextButton(onClick = { dispatch(ProductFormEvent.ExpirationDateChanged(null)) }) {
                    Text("Quitar")
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Jerarquia de productos", style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Es producto padre", modifier = Modifier.weight(1f))
            Switch(
                checked = state.isParent,
                onCheckedChange = { dispatch(ProductFormEvent.IsParentChanged(it)) }
            )
        }
        if (!state.isParent) {
            OutlinedTextField(
                modifier = fieldModifier,
                value = state.parentId,
                onValueChange = { dispatch(ProductFormEvent.ParentIdChanged(it)) },
                label = { Text("ID del producto padre (opcional)") },
                singleLine = true
            )
            val parentOptions = availableProducts.filter {
                it.id != state.id && it.parentId.isNullOrBlank()
            }
            if (parentOptions.isNotEmpty()) {
                Column {
                    TextButton(onClick = { parentMenuExpanded = true }) {
                        Text("Elegir producto padre")
                    }
                    DropdownMenu(
                        expanded = parentMenuExpanded,
                        onDismissRequest = { parentMenuExpanded = false }
                    ) {
                        parentOptions.forEach { parent ->
                            DropdownMenuItem(
                                text = { Text("${parent.article} ? ${parent.id}") },
                                onClick = {
                                    dispatch(ProductFormEvent.ParentIdChanged(parent.id))
                                    parentMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
            if (state.parentId.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Stock vinculado", modifier = Modifier.weight(1f))
                    Switch(
                        checked = state.stockLinked,
                        onCheckedChange = { dispatch(ProductFormEvent.StockLinkedChanged(it)) }
                    )
                }
                if (state.stockLinked) {
                    OutlinedTextField(
                        modifier = fieldModifier,
                        value = state.conversionFactor,
                        onValueChange = { dispatch(ProductFormEvent.ConversionFactorChanged(it)) },
                        label = { Text("Factor de conversion") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            }
            Text(
                "El backend descuenta del stock unicamente el producto vendido; la relacion no cambia ese comportamiento.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("Combo", style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Es un combo", modifier = Modifier.weight(1f))
            Switch(
                checked = state.isCombo,
                onCheckedChange = { dispatch(ProductFormEvent.IsComboChanged(it)) }
            )
        }
        if (state.isCombo) {
            OutlinedTextField(
                modifier = fieldModifier,
                value = state.comboProductIdInput,
                onValueChange = { dispatch(ProductFormEvent.ComboProductIdChanged(it)) },
                label = { Text("ID del producto componente") },
                singleLine = true
            )
            val componentOptions = availableProducts.filter { it.id != state.id }
            if (componentOptions.isNotEmpty()) {
                Column {
                    TextButton(onClick = { comboMenuExpanded = true }) {
                        Text("Elegir componente")
                    }
                    DropdownMenu(
                        expanded = comboMenuExpanded,
                        onDismissRequest = { comboMenuExpanded = false }
                    ) {
                        componentOptions.forEach { component ->
                            DropdownMenuItem(
                                text = { Text("${component.article} ? ${component.id}") },
                                onClick = {
                                    dispatch(ProductFormEvent.ComboProductIdChanged(component.id))
                                    dispatch(ProductFormEvent.ComboPriceChanged(component.price.toString()))
                                    comboMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    modifier = Modifier.weight(1f),
                    value = state.comboQuantityInput,
                    onValueChange = { dispatch(ProductFormEvent.ComboQuantityChanged(it)) },
                    label = { Text("Cantidad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    modifier = Modifier.weight(1f),
                    value = state.comboPriceInput,
                    onValueChange = { dispatch(ProductFormEvent.ComboPriceChanged(it)) },
                    label = { Text("Precio componente") },
                    prefix = { Text("$") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
            val selectedComponent =
                availableProducts.firstOrNull { it.id == state.comboProductIdInput }
            val componentQuantity = state.comboQuantityInput.toIntOrNull()
            val componentPrice = state.comboPriceInput.toDoubleSafe()
            Button(
                onClick = { dispatch(ProductFormEvent.AddComboComponent) },
                enabled = selectedComponent != null && selectedComponent.id != state.id &&
                        componentQuantity != null && componentQuantity > 0 && componentPrice != null && componentPrice >= 0.0
            ) { Text("Agregar componente") }
            state.comboComponents.forEachIndexed { index, component ->
                val componentName =
                    availableProducts.firstOrNull { it.id == component.productId }?.article
                        ?: component.productId
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "$componentName x ${component.quantity} ? \$${component.priceCombo}",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { dispatch(ProductFormEvent.RemoveComboComponent(index)) }) {
                        Text("Quitar")
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Datos de compra", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            modifier = fieldModifier,
            value = state.unitsPerBulk,
            onValueChange = { dispatch(ProductFormEvent.UnitsPerBulkChanged(it)) },
            label = { Text("Unidades por bulto") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        OutlinedTextField(
            modifier = fieldModifier,
            value = state.bulkCost,
            onValueChange = { dispatch(ProductFormEvent.BulkCostChanged(it)) },
            label = { Text("Costo del bulto") },
            prefix = { Text("$") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true
        )
        OutlinedTextField(
            modifier = fieldModifier,
            value = state.lastSupplierId,
            onValueChange = { dispatch(ProductFormEvent.LastSupplierIdChanged(it)) },
            label = { Text("ID del ultimo proveedor") },
            singleLine = true
        )
        product.previousCost?.let { Text("Costo anterior: \$$it") }
        product.costUpdatedAt?.let {
            Text(
                "Costo actualizado: ${
                    SimpleDateFormat(
                        "dd/MM/yyyy HH:mm",
                        Locale.getDefault()
                    ).format(Date(it))
                }"
            )
        }
        product.lastSoldAt?.let {
            Text(
                "Ultima venta: ${
                    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(
                        Date(it)
                    )
                }"
            )
        }

        if (state.toProductOrNull() == null) {
            Text(
                "Revisa los campos: precios y cantidades deben ser validos; combos y relaciones deben estar completos.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

    }
}