package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.ui.screens.finance.money

@Composable
fun UpdatePayedValueBottomSheet(
    order: OrderModel,
    updateOrder: (Double, List<PaymentMethod>) -> Unit
) {
    val total = order.total
    val alreadyPayed = order.payed
    val balanceRemaining = (total - alreadyPayed).coerceAtLeast(0.0)

    var activeMode by remember { mutableStateOf("CASH") }

    var cashInput by remember { mutableStateOf(if (balanceRemaining > 0.0) balanceRemaining.toString() else "0") }
    var transferInput by remember { mutableStateOf("0") }

    LaunchedEffect(activeMode) {
        when (activeMode) {
            "CASH" -> {
                cashInput = balanceRemaining.toString(); transferInput = "0"
            }

            "TRANSFER" -> {
                cashInput = "0"; transferInput = balanceRemaining.toString()
            }

            "MIXED" -> {
                cashInput = (balanceRemaining / 2).toString()
                transferInput = (balanceRemaining / 2).toString()
            }
        }
    }

    val newCash = cashInput.toDoubleOrNull() ?: 0.0
    val newTransfer = transferInput.toDoubleOrNull() ?: 0.0
    val transferToApply = newTransfer.coerceIn(0.0, balanceRemaining)
    val cashToApply = newCash.coerceAtLeast(0.0)
        .coerceAtMost((balanceRemaining - transferToApply).coerceAtLeast(0.0))
    val amountToApply = cashToApply + transferToApply
    val finalTotalPayed = alreadyPayed + amountToApply
    val remanenteFinal = (total - finalTotalPayed).coerceAtLeast(0.0)
    val vuelto = (newCash - cashToApply).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Registrar Pago de Orden ${order.id}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ResumenRow("Total Orden:", money(total))
                ResumenRow(
                    "Ya cobrado previamente:",
                    money(alreadyPayed),
                    valueColor = MaterialTheme.colorScheme.primary
                )
                ResumenRow(
                    "Saldo pendiente a cobrar:",
                    money(balanceRemaining),
                    valueColor = if (balanceRemaining > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "CASH" to "Efectivo",
                "TRANSFER" to "Transferencia",
                "MIXED" to "Mixto"
            ).forEach { (mode, label) ->
                FilterChip(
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
                    label = { Text("Efectivo abonado") },
                    prefix = { Text("$") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    label = { Text("Transferencia") },
                    prefix = { Text("$") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ResumenRow(
                    "Monto cobrado a esta orden:",
                    money(amountToApply),
                    valueColor = MaterialTheme.colorScheme.primary
                )

                ResumenRow(
                    "Total acumulado pagado:",
                    money(finalTotalPayed),
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (remanenteFinal > 0) {
                    ResumenRow(
                        "Deuda pendiente restante:",
                        money(remanenteFinal),
                        valueColor = MaterialTheme.colorScheme.error
                    )
                }

                if (vuelto > 0) {
                    ResumenRow(
                        "Vuelto en efectivo a entregar:",
                        money(vuelto),
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                }

                if (order.client != null && order.client != "0" && amountToApply > 0) {
                    ResumenRow(
                        "Reducción en cuenta de cliente:",
                        "-${money(amountToApply)}",
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val currentMethods = order.paymentMethod?.toMutableList() ?: mutableListOf()

                if (cashToApply > 0.0) {
                    val existingCash = currentMethods.find { it.type == PaymentType.CASH }
                    if (existingCash != null) {
                        currentMethods[currentMethods.indexOf(existingCash)] =
                            existingCash.copy(amount = existingCash.amount + cashToApply)
                    } else {
                        currentMethods.add(
                            PaymentMethod(
                                type = PaymentType.CASH,
                                amount = cashToApply
                            )
                        )
                    }
                }

                if (transferToApply > 0.0) {
                    val existingTrans = currentMethods.find { it.type == PaymentType.TRANSFER }
                    if (existingTrans != null) {
                        currentMethods[currentMethods.indexOf(existingTrans)] =
                            existingTrans.copy(amount = existingTrans.amount + transferToApply)
                    } else {
                        currentMethods.add(
                            PaymentMethod(
                                type = PaymentType.TRANSFER,
                                amount = transferToApply
                            )
                        )
                    }
                }

                updateOrder(amountToApply, currentMethods)
            },
            enabled = amountToApply > 0.0,
            shape = MaterialTheme.shapes.medium
        ) {
            Text(if (remanenteFinal > 0) "Registrar Pago Parcial" else "Saldar Orden")
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ResumenRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}
