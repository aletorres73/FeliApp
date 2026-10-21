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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.finance.Expense
import com.feliapp.domain.model.finance.ExpenseCategory
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterExpenseBottomSheet(
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var amountInput by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf("CASH") }
    var noteInput by remember { mutableStateOf("") }

    val amount = amountInput.toDoubleOrNull() ?: 0.0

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
            text = "Registrar Gasto Operativo",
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
                if (it.isEmpty() || it.count { c -> c == '.' } <= 1) amountInput = it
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "CASH" to "Efectivo",
                    "TRANSFER" to "Transferencia"
                ).forEach { (mode, label) ->
                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = paymentMode == mode,
                        onClick = { paymentMode = mode },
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
                    if (selectedCategory != null && amount > 0) {
                        val paymentType =
                            if (paymentMode == "CASH") PaymentType.CASH else PaymentType.TRANSFER
                        val expense = Expense(
                            id = UUID.randomUUID().toString(),
                            category = selectedCategory!!,
                            amount = amount,
                            paymentMethod = listOf(
                                PaymentMethod(
                                    type = paymentType,
                                    amount = amount
                                )
                            ),
                            note = noteInput.trim()
                        )
                        onSave(expense)
                    }
                },
                enabled = selectedCategory != null && amount > 0,
                modifier = Modifier.weight(1f)
            ) {
                Text("Guardar Gasto")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
