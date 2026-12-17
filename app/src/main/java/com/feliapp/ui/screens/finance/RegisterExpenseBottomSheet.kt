package com.feliapp.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.finance.Expense
import com.feliapp.domain.model.finance.ExpenseCategory
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterExpenseBottomSheet(
    initialExpense: Expense? = null,
    accounts: List<TreasuryAccountOption> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit
) {
    val isEditing = initialExpense != null
    val initialMethod = initialExpense?.paymentMethod?.firstOrNull()

    var selectedCategory by remember(initialExpense?.id) {
        mutableStateOf(initialExpense?.category)
    }
    var amountInput by remember(initialExpense?.id) {
        mutableStateOf(
            initialExpense?.amount?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }
    var selectedPaymentType by remember(initialExpense?.id) {
        mutableStateOf(
            initialMethod?.type?.takeIf { it != PaymentType.MIXED } ?: PaymentType.CASH
        )
    }
    var selectedAccountId by remember(initialExpense?.id, accounts) {
        mutableStateOf(
            initialMethod?.accountId ?: defaultAccountIdForType(accounts, selectedPaymentType)
        )
    }
    var noteInput by remember(initialExpense?.id) {
        mutableStateOf(initialExpense?.note.orEmpty())
    }

    val amount = amountInput.replace(',', '.').toDoubleOrNull() ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = if (isEditing) "Editar Gasto Operativo" else "Registrar Gasto Operativo",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Categoría del gasto",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ExpenseCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category.label) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = amountInput,
            onValueChange = {
                val normalized = it.replace(',', '.')
                if (normalized.isEmpty() || normalized.count { c -> c == '.' } <= 1) {
                    amountInput = normalized
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Importe abonado ($)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(8.dp),
            singleLine = true
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Medio de pago",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    PaymentType.CASH to "Efectivo",
                    PaymentType.TRANSFER to "Transferencia",
                    PaymentType.CARD to "Tarjeta",
                    PaymentType.QR to "QR"
                ).forEach { (type, label) ->
                    FilterChip(
                        selected = selectedPaymentType == type,
                        onClick = {
                            selectedPaymentType = type
                            selectedAccountId = defaultAccountIdForType(accounts, type)
                        },
                        label = { Text(label) }
                    )
                }
            }

            TreasuryAccountChipRow(
                label = "Cuenta",
                accounts = accounts,
                selectedAccountId = selectedAccountId,
                onSelect = { selectedAccountId = it }
            )
        }

        OutlinedTextField(
            value = noteInput,
            onValueChange = { noteInput = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nota / concepto explicativo") },
            shape = RoundedCornerShape(8.dp),
            minLines = 2
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancelar", color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
            Button(
                onClick = {
                    val category = selectedCategory ?: return@Button
                    if (amount > 0.0) {
                        val expense = Expense(
                            id = initialExpense?.id ?: UUID.randomUUID().toString(),
                            category = category,
                            amount = amount,
                            paymentMethod = listOf(
                                PaymentMethod(
                                    type = selectedPaymentType,
                                    amount = amount,
                                    accountId = selectedAccountId
                                        ?: defaultAccountIdForType(accounts, selectedPaymentType)
                                )
                            ),
                            createdAt = initialExpense?.createdAt ?: System.currentTimeMillis(),
                            note = noteInput.trim(),
                            purchaseId = initialExpense?.purchaseId
                        )
                        onSave(expense)
                    }
                },
                enabled = selectedCategory != null && amount > 0.0,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isEditing) "Actualizar Gasto" else "Guardar Gasto")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
