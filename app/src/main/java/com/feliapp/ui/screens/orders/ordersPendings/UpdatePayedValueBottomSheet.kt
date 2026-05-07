package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType

@Composable
fun UpdatePayedValueBottomSheet(
    order: OrderModel,
    updateOrder: (Float, List<PaymentMethod>) -> Unit
) {
    val total = order.total
    val alreadyPayed = order.payed // Lo que ya se cobró previamente
    val balanceRemaining = total - alreadyPayed // El saldo real que falta cobrar

    var activeMode by remember { mutableStateOf("CASH") }

    // Inicializamos con el saldo restante (balanceRemaining) para facilitar el cobro del faltante
    var cashInput by remember { mutableStateOf(if (balanceRemaining > 0) balanceRemaining.toString() else "0") }
    var transferInput by remember { mutableStateOf("0") }

    LaunchedEffect(activeMode) {
        when (activeMode) {
            "CASH" -> {
                cashInput = balanceRemaining.coerceAtLeast(0f).toString(); transferInput = "0"
            }

            "TRANSFER" -> {
                cashInput = "0"; transferInput = balanceRemaining.coerceAtLeast(0f).toString()
            }

            "MIXED" -> {
                cashInput = (balanceRemaining.coerceAtLeast(0f) / 2).toString()
                transferInput = (balanceRemaining.coerceAtLeast(0f) / 2).toString()
            }
        }
    }

    val newCash = cashInput.toFloatOrNull() ?: 0f
    val newTransfer = transferInput.toFloatOrNull() ?: 0f

    // Cálculos para la UI
    val totalNewlyAdded = newCash + newTransfer
    val finalTotalPayed = alreadyPayed + totalNewlyAdded
    val remanenteFinal = total - finalTotalPayed

    // El vuelto se calcula sobre el excedente del nuevo efectivo respecto al saldo restante
    val vuelto =
        if (newCash > (balanceRemaining - newTransfer)) newCash - (balanceRemaining - newTransfer) else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "Registrar Pago Adicional", style = MaterialTheme.typography.titleMedium)

        // Resumen de estado actual de la orden
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            ResumenRow("Total Orden:", total.toString())
            ResumenRow(
                "Ya cobrado:",
                alreadyPayed.toString(),
                color = Color(0xFF51CF66)
            )
            ResumenRow(
                "Saldo pendiente:",
                balanceRemaining.toString(),
                color = Color(0xFFFF5252)
            )
        }

        // Selector de Modo (Día, Semana, Mes style) [cite: 2026, 2028]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "CASH" to "Efectivo",
                "TRANSFER" to "Transf.",
                "MIXED" to "Mixto"
            ).forEach { (mode, label) ->
                InputChip(
                    modifier = Modifier.weight(1f),
                    selected = activeMode == mode,
                    onClick = { activeMode = mode },
                    label = {
                        Text(
                            label,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                )
            }
        }

        // Inputs para el NUEVO monto [cite: 149, 150]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeMode == "CASH" || activeMode == "MIXED") {
                OutlinedTextField(
                    value = cashInput,
                    onValueChange = {
                        if (it.isEmpty() || it.count { c -> c == '.' } <= 1) cashInput = it
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Nuevo Efectivo") },
                    prefix = { Text("$") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
            if (activeMode == "TRANSFER" || activeMode == "MIXED") {
                OutlinedTextField(
                    value = transferInput,
                    onValueChange = {
                        if (it.isEmpty() || it.count { c -> c == '.' } <= 1) transferInput = it
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Nueva Transf.") },
                    prefix = { Text("$") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        }

        // Resumen Final tras la actualización [cite: 152, 153, 208]
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // CAMBIO 1: Mostrar claramente cuánto se está cobrando AHORA
            ResumenRow(
                "Monto a cobrar ahora:",
                totalNewlyAdded.toString(),
                color = Color(0xFF54C4F0) // Celeste Feli App
            )

            // CAMBIO 2: Mostrar cómo quedará el total de la orden después de este pago
            ResumenRow(
                "Total acumulado final:",
                finalTotalPayed.toString(),
                color = Color.Gray
            )

            if (remanenteFinal > 0) {
                ResumenRow("Deuda Restante:", remanenteFinal.toString(), color = Color(0xFFFF5252))
            } else {
                // El vuelto ya está calculado correctamente sobre el excedente del nuevo efectivo [cite: 178]
                ResumenRow("Vuelto a entregar:", vuelto.toString(), color = Color(0xFF51CF66))
            }
        }
        FilledTonalButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                // LÓGICA ADITIVA: Clonamos la lista actual y sumamos los nuevos montos [cite: 204, 219]
                val currentMethods = order.paymentMethod?.toMutableList() ?: mutableListOf()

                // 1. Procesar nuevo Efectivo (restando el vuelto)
                if (newCash > 0) {
                    val actualNewCash =
                        if (newCash > (balanceRemaining - newTransfer)) (balanceRemaining - newTransfer) else newCash
                    val existingCash = currentMethods.find { it.type == PaymentType.CASH }
                    if (existingCash != null) {
                        currentMethods[currentMethods.indexOf(existingCash)] =
                            existingCash.copy(amount = existingCash.amount + actualNewCash)
                    } else {
                        currentMethods.add(
                            PaymentMethod(
                                type = PaymentType.CASH,
                                amount = actualNewCash
                            )
                        )
                    }
                }

                // 2. Procesar nueva Transferencia
                if (newTransfer > 0) {
                    val existingTrans = currentMethods.find { it.type == PaymentType.TRANSFER }
                    if (existingTrans != null) {
                        currentMethods[currentMethods.indexOf(existingTrans)] =
                            existingTrans.copy(amount = existingTrans.amount + newTransfer)
                    } else {
                        currentMethods.add(
                            PaymentMethod(
                                type = PaymentType.TRANSFER,
                                amount = newTransfer
                            )
                        )
                    }
                }

                updateOrder(totalNewlyAdded.coerceAtMost(total), currentMethods)
            },
            enabled = totalNewlyAdded > 0f,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (remanenteFinal > 0) Color(0xFFFFAB40) else Color(0xFF54C4F0)
            )
        ) {
            Text(if (remanenteFinal > 0) "Registrar Pago Parcial" else "Saldar Orden")
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun ResumenRow(label: String, value: String, color: Color = Color.Unspecified) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}