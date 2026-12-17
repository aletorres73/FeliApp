package com.feliapp.ui.screens.orders.orderDraft

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.customers.isAnonymous
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.model.order.normalizeOrderDeliveryStatus
import com.feliapp.ui.screens.finance.TreasuryAccountChipRow
import com.feliapp.ui.screens.finance.defaultAccountIdForType
import com.feliapp.ui.viewmodel.OrderViewModel
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun AddPayedBottomSheet(
    overlay: OrderViewModel.OrderOverlay.ConfirmOrder,
    clearOverlay: () -> Unit,
    accounts: List<TreasuryAccountOption> = emptyList(),
    deliveryStatus: String = overlay.draft.deliveryStatus,
    onDeliveryStatusChange: (String) -> Unit = {},
    commitOrder: (status: OrderPayStatus, amountPaid: Double, paymentMethod: List<PaymentMethod>?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val scopeModal = rememberCoroutineScope()

    // 1. Estados de Interfaz (Basados en el CheckoutModal de React)
    val total = overlay.draft.total
    val safeTotal = total.coerceAtLeast(0.0)
    val isAnonymous = overlay.draft.customer.isAnonymous()
    var activeMode by remember { mutableStateOf("CASH") } // "CASH", "TRANSFER", "MIXED"

    var cashInput by remember { mutableStateOf(safeTotal.toString()) }
    var transferInput by remember { mutableStateOf("0") }
    var cashAccountId by remember(accounts) {
        mutableStateOf(defaultAccountIdForType(accounts, PaymentType.CASH))
    }
    var transferAccountId by remember(accounts) {
        mutableStateOf(defaultAccountIdForType(accounts, PaymentType.TRANSFER))
    }

    // 2. Lógica de Reseteo (Equivalente al useEffect de React)
    // Usamos LaunchedEffect para reaccionar al cambio de modo
    LaunchedEffect(activeMode) {
        when (activeMode) {
            "CASH" -> {
                cashInput = safeTotal.toString(); transferInput = "0"
            }

            "TRANSFER" -> {
                cashInput = "0"; transferInput = safeTotal.toString()
            }

            "MIXED" -> {
                val half = kotlin.math.round((safeTotal / 2.0) * 100.0) / 100.0
                val rest = kotlin.math.round((safeTotal - half) * 100.0) / 100.0
                cashInput = half.toString()
                transferInput = rest.toString()
            }
        }
    }

    // 3. Cálculos Dinámicos
    val numCash = cashInput.toDoubleOrNull() ?: 0.0
    val numTransfer = transferInput.toDoubleOrNull() ?: 0.0
    val appliedTransfer = numTransfer.coerceIn(0.0, safeTotal)
    val appliedCash = numCash.coerceAtLeast(0.0)
        .coerceAtMost((safeTotal - appliedTransfer).coerceAtLeast(0.0))
    val totalPayed = appliedCash + appliedTransfer
    val rawRemanente = (safeTotal - totalPayed).coerceAtLeast(0.0)
    val remanente = if (rawRemanente > 0.005) rawRemanente else 0.0

    // Vuelto: Solo sobre el excedente de efectivo tras cubrir lo que no pagó la transferencia
    val vuelto = (numCash - appliedCash).coerceAtLeast(0.0)

    val finalStatus = if (remanente == 0.0) OrderPayStatus.PAID else OrderPayStatus.PENDING
    val isBlockedPartialForAnonymous = isAnonymous && remanente > 0.0

    ModalBottomSheet(
        modifier = Modifier.imeNestedScroll(),
        onDismissRequest = { scopeModal.launch { sheetState.hide(); clearOverlay() } },
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "Finalizar Venta", style = MaterialTheme.typography.headlineSmall)

            val currentDelivery = normalizeOrderDeliveryStatus(deliveryStatus)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "DELIVERED" to "Entregar ahora",
                    "PENDING" to "Pendiente de retiro"
                ).forEach { (statusValue, label) ->
                    InputChip(
                        modifier = Modifier.weight(1f),
                        selected = currentDelivery == statusValue,
                        onClick = { onDeliveryStatusChange(statusValue) },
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

            // Selector de Modo de Pago (Tabs)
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

            // Inputs Dinámicos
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
                        label = { Text("Efectivo") },
                        prefix = { Text("$") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                if (activeMode == "TRANSFER" || activeMode == "MIXED") {
                    OutlinedTextField(
                        value = transferInput,
                        onValueChange = {
                            if (it.isEmpty() || it.count { c -> c == '.' } <= 1) transferInput = it
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Transf.") },
                        prefix = { Text("$") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            if (activeMode == "CASH" || activeMode == "MIXED") {
                TreasuryAccountChipRow(
                    label = "Cuenta de efectivo",
                    accounts = accounts,
                    selectedAccountId = cashAccountId,
                    onSelect = { cashAccountId = it }
                )
            }
            if (activeMode == "TRANSFER" || activeMode == "MIXED") {
                TreasuryAccountChipRow(
                    label = "Cuenta de transferencia",
                    accounts = accounts,
                    selectedAccountId = transferAccountId,
                    onSelect = { transferAccountId = it }
                )
            }

            // Resumen de Pago (Caja de Estilo React)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ResumeRow("Total Venta:", "$${"%.2f".format(total)}")
                ResumeRow(
                    "Total Abonado:",
                    "$${"%.2f".format(totalPayed)}",
                    color = Color(0xFF54C4F0)
                )

                if (remanente > 0.0) {
                    ResumeRow(
                        if (isAnonymous) "Falta abonar:" else "Deuda Restante:",
                        "$${"%.2f".format(remanente)}",
                        color = Color(0xFFFF5252)
                    )
                } else {
                    ResumeRow(
                        "Vuelto (Efectivo):",
                        "$${"%.2f".format(vuelto)}",
                        color = Color(0xFF51CF66)
                    )
                }
            }

            if (isBlockedPartialForAnonymous) {
                Text(
                    text = "Consumidor Final no admite pagos parciales ni deuda. Seleccioná un cliente o aboná el total.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            FilledTonalButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (isBlockedPartialForAnonymous) return@FilledTonalButton
                    val methods = mutableListOf<PaymentMethod>()
                    if (numCash > 0) {
                        // El monto en el método de pago no debe incluir el vuelto físico
                        val actualCashAmount = appliedCash
                        methods.add(
                            PaymentMethod(
                                type = PaymentType.CASH,
                                amount = actualCashAmount,
                                accountId = cashAccountId ?: defaultAccountIdForType(
                                    accounts,
                                    PaymentType.CASH
                                )
                            )
                        )
                    }
                    if (numTransfer > 0) {
                        methods.add(
                            PaymentMethod(
                                type = PaymentType.TRANSFER,
                                amount = appliedTransfer,
                                accountId = transferAccountId ?: defaultAccountIdForType(
                                    accounts,
                                    PaymentType.TRANSFER
                                )
                            )
                        )
                    }

                    val amountToCommit = if (remanente == 0.0) safeTotal else totalPayed
                    commitOrder(finalStatus, amountToCommit, methods)
                },
                enabled = !isBlockedPartialForAnonymous &&
                    (totalPayed > 0.0 || finalStatus == OrderPayStatus.PENDING),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (remanente > 0.0 && !isAnonymous) Color(0xFFFFAB40) else MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    when {
                        isAnonymous -> "Finalizar Venta"
                        remanente == safeTotal && safeTotal > 0.0 -> "Pendiente"
                        remanente > 0.0 -> "Pago Parcial"
                        else -> "Finalizar Venta"
                    }
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun ResumeRow(label: String, value: String, color: Color = Color.Unspecified) {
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