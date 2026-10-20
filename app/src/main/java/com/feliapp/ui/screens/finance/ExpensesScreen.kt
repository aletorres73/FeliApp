package com.feliapp.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.Expense
import com.feliapp.domain.model.finance.ExpenseCategory
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.ui.viewmodel.FinanceViewModel

@Composable
fun ExpensesScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadExpenses() }

    FinancePage("Gastos", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FinanceFeedback(state)
                Button(
                    onClick = { showForm = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Registrar gasto") }
            }
            if (state.expenses.isEmpty() && !state.isLoading) item { Text("No hay gastos registrados.") }
            items(state.expenses, key = Expense::id) { expense ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "${expense.category.label} ? ${money(expense.amount)}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("${dateTime(expense.createdAt)} ? ${expense.paymentMethod.joinToString { it.type.name }}")
                        if (expense.note.isNotBlank()) Text(expense.note)
                    }
                }
            }
        }
    }

    if (showForm) {
        ExpenseDialog(
            busy = state.isActionInProgress,
            onDismiss = { showForm = false },
            onSave = { category, amount, type, note ->
                viewModel.saveExpense(
                    Expense(
                        category = category,
                        amount = amount,
                        paymentMethod = listOf(PaymentMethod(type, amount)),
                        note = note
                    )
                )
                showForm = false
            }
        )
    }
}

@Composable
private fun ExpenseDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExpenseCategory, Double, PaymentType, String) -> Unit
) {
    var category by remember { mutableStateOf(ExpenseCategory.OTHER) }
    var amountText by remember { mutableStateOf("") }
    var paymentType by remember { mutableStateOf(PaymentType.CASH) }
    var note by remember { mutableStateOf("") }
    val amount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar gasto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseCategory.entries.forEach { option ->
                    FilterChip(
                        selected = category == option,
                        onClick = { category = option },
                        label = { Text(option.label) })
                }
                OutlinedTextField(
                    amountText,
                    { amountText = it },
                    label = { Text("Importe") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = paymentType == PaymentType.CASH,
                        onClick = { paymentType = PaymentType.CASH },
                        label = { Text("Efectivo") })
                    FilterChip(
                        selected = paymentType == PaymentType.TRANSFER,
                        onClick = { paymentType = PaymentType.TRANSFER },
                        label = { Text("Transferencia") })
                }
                OutlinedTextField(note, { note = it }, label = { Text("Nota / concepto") })
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && amount > 0.0,
                onClick = {
                    onSave(
                        category,
                        amount,
                        paymentType,
                        note.trim()
                    )
                }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
