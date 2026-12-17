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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.feliapp.domain.model.customers.isAnonymousCustomerId
import com.feliapp.domain.model.finance.PaymentDiscountType
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.finance.calculateOrderPaymentAllocation
import com.feliapp.domain.model.finance.calculatePaymentDiscountAmount
import com.feliapp.domain.model.finance.parseDecimalInput
import com.feliapp.domain.model.finance.sanitizeDecimalInput
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.ui.screens.finance.TreasuryAccountChipRow
import com.feliapp.ui.screens.finance.defaultAccountIdForType
import com.feliapp.ui.screens.finance.money

@Composable
fun UpdatePayedValueBottomSheet(
    order: OrderModel,
    isSubmitting: Boolean = false,
    accounts: List<TreasuryAccountOption> = emptyList(),
    updateOrder: (Double, List<PaymentMethod>, Double) -> Unit
) {
    val total = order.total
    val alreadyPayed = order.payed
    val balanceRemaining = (total - alreadyPayed).coerceAtLeast(0.0)

    var activeMode by remember(order.docId) { mutableStateOf("CASH") }
    var discountMode by remember(order.docId) { mutableStateOf(PaymentDiscountType.AMOUNT) }
    var discountInput by remember(order.docId) { mutableStateOf("") }

    val parsedDiscount = parseDecimalInput(discountInput) ?: 0.0
    val appliedDiscount = calculatePaymentDiscountAmount(
        balanceRemaining = balanceRemaining,
        discountType = discountMode,
        rawValue = parsedDiscount
    )
    val effectiveBalanceRemaining =
        kotlin.math.round((balanceRemaining - appliedDiscount).coerceAtLeast(0.0) * 100.0) / 100.0

    var cashInput by remember(order.docId) {
        mutableStateOf(if (effectiveBalanceRemaining > 0.0) effectiveBalanceRemaining.toString() else "0")
    }
    var transferInput by remember(order.docId) { mutableStateOf("0") }
    var cashAccountId by remember(order.docId, accounts) {
        mutableStateOf(defaultAccountIdForType(accounts, PaymentType.CASH))
    }
    var transferAccountId by remember(order.docId, accounts) {
        mutableStateOf(defaultAccountIdForType(accounts, PaymentType.TRANSFER))
    }

    LaunchedEffect(order.docId, activeMode, effectiveBalanceRemaining) {
        when (activeMode) {
            "CASH" -> {
                cashInput =
                    if (effectiveBalanceRemaining > 0.0) effectiveBalanceRemaining.toString() else "0"
                transferInput = "0"
            }

            "TRANSFER" -> {
                cashInput = "0"
                transferInput =
                    if (effectiveBalanceRemaining > 0.0) effectiveBalanceRemaining.toString() else "0"
            }

            "MIXED" -> {
                val half = kotlin.math.round((effectiveBalanceRemaining / 2.0) * 100.0) / 100.0
                val rest = kotlin.math.round((effectiveBalanceRemaining - half) * 100.0) / 100.0
                cashInput = half.toString()
                transferInput = rest.toString()
            }
        }
    }

    val newCash = parseDecimalInput(cashInput) ?: 0.0
    val newTransfer = parseDecimalInput(transferInput) ?: 0.0
    val allocation = calculateOrderPaymentAllocation(
        orderTotal = total,
        alreadyPayed = alreadyPayed,
        existingMethods = order.paymentMethod,
        newCashInput = newCash,
        newTransferInput = newTransfer,
        discountAmount = appliedDiscount
    )
    val canSubmit =
        !isSubmitting && (allocation.amountToApply > 0.0 || allocation.appliedDiscount > 0.0)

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

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Descuento adicional (opcional)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        PaymentDiscountType.AMOUNT to "$ Pesos",
                        PaymentDiscountType.PERCENT to "% Porcentaje"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            modifier = Modifier.weight(1f),
                            enabled = !isSubmitting,
                            selected = discountMode == mode,
                            onClick = {
                                discountMode = mode
                                discountInput = ""
                            },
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
                OutlinedTextField(
                    value = discountInput,
                    onValueChange = { value ->
                        sanitizeDecimalInput(value)?.let { discountInput = it }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            if (discountMode == PaymentDiscountType.PERCENT) "Porcentaje de descuento" else "Monto de descuento"
                        )
                    },
                    prefix = if (discountMode == PaymentDiscountType.AMOUNT) ({ Text("$") }) else null,
                    suffix = if (discountMode == PaymentDiscountType.PERCENT) ({ Text("%") }) else null,
                    supportingText = if (allocation.appliedDiscount > 0.0) {
                        { Text("Descuento aplicado: -${money(allocation.appliedDiscount)}") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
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
                    enabled = !isSubmitting,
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
                    onValueChange = { value ->
                        sanitizeDecimalInput(value)?.let { cashInput = it }
                    },
                    enabled = !isSubmitting,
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
                    onValueChange = { value ->
                        sanitizeDecimalInput(value)?.let { transferInput = it }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.weight(1f),
                    label = { Text("Transferencia") },
                    prefix = { Text("$") },
                    isError = allocation.transferExceedsRemaining,
                    supportingText = if (allocation.transferExceedsRemaining) {
                        {
                            Text(
                                "Se imputará hasta ${money(allocation.transferToApply)} (saldo pendiente)."
                            )
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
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
                if (allocation.appliedDiscount > 0.0) {
                    ResumenRow(
                        "Descuento aplicado:",
                        "-${money(allocation.appliedDiscount)}",
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                    ResumenRow(
                        "Nuevo total de la orden:",
                        money(allocation.effectiveTotal),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                }

                ResumenRow(
                    "Monto cobrado a esta orden:",
                    money(allocation.amountToApply),
                    valueColor = MaterialTheme.colorScheme.primary
                )

                ResumenRow(
                    "Total acumulado pagado:",
                    money(allocation.finalTotalPayed),
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (allocation.remanenteFinal > 0.0) {
                    ResumenRow(
                        "Deuda pendiente restante:",
                        money(allocation.remanenteFinal),
                        valueColor = MaterialTheme.colorScheme.error
                    )
                }

                if (allocation.vuelto > 0.0) {
                    ResumenRow(
                        "Vuelto en efectivo a entregar:",
                        money(allocation.vuelto),
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                }

                if (!isAnonymousCustomerId(order.client) && allocation.totalDebtReduction > 0.0) {
                    ResumenRow(
                        "Reducción en cuenta de cliente:",
                        "-${money(allocation.totalDebtReduction)}",
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val methodsWithAccounts = allocation.newPaymentMethods.map { method ->
                    val chosen = when (method.type) {
                        PaymentType.CASH -> cashAccountId
                        PaymentType.TRANSFER -> transferAccountId
                        else -> method.accountId
                    } ?: defaultAccountIdForType(accounts, method.type)
                    method.copy(accountId = chosen)
                }
                updateOrder(
                    allocation.amountToApply,
                    methodsWithAccounts,
                    allocation.appliedDiscount
                )
            },
            enabled = canSubmit,
            shape = MaterialTheme.shapes.medium
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(if (allocation.remanenteFinal > 0.0) "Registrar Pago Parcial" else "Saldar Orden")
            }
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
