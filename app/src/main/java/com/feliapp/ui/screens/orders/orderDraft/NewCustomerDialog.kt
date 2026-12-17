package com.feliapp.ui.screens.orders.orderDraft

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.customers.CustomerPricingMode
import com.feliapp.domain.model.customers.CustomerProfileUpdate
import com.feliapp.domain.model.customers.normalizeDiscountPercent

@Composable
fun NewCustomerDialog(
    onDismiss: () -> Unit,
    onConfirm: (CustomerProfileUpdate) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var lastname by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var pricingMode by remember { mutableStateOf(CustomerPricingMode.STANDARD) }
    var discountInput by remember { mutableStateOf("") }
    var stackWithPromotions by remember { mutableStateOf(false) }
    var stackWithVolumePrices by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }
    val isReady = name.isNotBlank()
    val isInternal = pricingMode == CustomerPricingMode.INTERNAL_COST
    val parsedDiscount = normalizeDiscountPercent(discountInput.replace(',', '.').toDoubleOrNull())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.GroupAdd, contentDescription = null)
                Text("Nuevo Cliente")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("* Campos obligatorios", style = MaterialTheme.typography.labelSmall)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre *") },
                    isError = attemptedSubmit && name.isBlank(),
                    supportingText = if (attemptedSubmit && name.isBlank()) {
                        { Text("El nombre es obligatorio.") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lastname,
                    onValueChange = { lastname = it },
                    label = { Text("Apellido (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono (opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Dirección (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Perfil de precio", style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = !isInternal,
                        onClick = { pricingMode = CustomerPricingMode.STANDARD },
                        label = { Text("Estándar") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isInternal,
                        onClick = { pricingMode = CustomerPricingMode.INTERNAL_COST },
                        label = { Text("Interno (costo)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isInternal) {
                    Text(
                        "Cobra al costo exacto sin redondeo y se excluye de ventas/ganancias.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    OutlinedTextField(
                        value = discountInput,
                        onValueChange = { discountInput = it },
                        label = { Text("Descuento fijo % (piso: costo)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (parsedDiscount > 0.0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = stackWithPromotions,
                                onCheckedChange = { stackWithPromotions = it }
                            )
                            Text(
                                "Acumular con promos y combos",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = stackWithVolumePrices,
                                onCheckedChange = { stackWithVolumePrices = it }
                            )
                            Text(
                                "Acumular con precios por volumen",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attemptedSubmit = true
                    if (isReady) {
                        onConfirm(
                            CustomerProfileUpdate(
                                name = name.trim(),
                                lastname = lastname.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                pricingMode = pricingMode,
                                discountPercent = if (isInternal) 0.0 else parsedDiscount,
                                stackWithPromotions = if (isInternal) false else stackWithPromotions,
                                stackWithVolumePrices = if (isInternal) false else stackWithVolumePrices
                            )
                        )
                    }
                },
                enabled = isReady
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}