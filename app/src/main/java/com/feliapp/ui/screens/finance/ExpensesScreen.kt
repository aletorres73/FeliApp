package com.feliapp.ui.screens.finance

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.Expense
import com.feliapp.domain.model.finance.ExpenseCategory
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.ui.viewmodel.FinanceViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

private enum class ExpenseRange(val label: String) { TODAY("Hoy"), WEEK("Semana"), MONTH("Mes") }

private val expenseZone = ZoneId.of("America/Argentina/Buenos_Aires")

@Composable
fun ExpensesScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<ExpenseCategory?>(null) }
    var range by remember { mutableStateOf(ExpenseRange.TODAY) }
    var offset by remember { mutableIntStateOf(0) }

    val period = periodRange(range, offset)

    LaunchedEffect(Unit) { viewModel.loadExpenses() }

    val filteredExpenses = remember(
        state.expenses,
        selectedCategoryFilter,
        period
    ) {
        state.expenses.filter { exp ->
            val matchesCategory =
                selectedCategoryFilter == null || exp.category == selectedCategoryFilter
            val matchesPeriod = exp.createdAt in period.first..period.second
            matchesCategory && matchesPeriod
        }
    }

    val totalExpenses = filteredExpenses.sumOf { it.amount }
    val cashExpenses = filteredExpenses.filter { exp ->
        exp.paymentMethod.any { it.type == PaymentType.CASH }
    }.sumOf { it.amount }
    val transferExpenses = filteredExpenses.filter { exp ->
        exp.paymentMethod.any { it.type == PaymentType.TRANSFER }
    }.sumOf { it.amount }

    FinancePage("Gastos Operativos", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinanceFeedback(state)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    ExpenseRange.entries.forEach { option ->
                        FilterChip(
                            selected = range == option,
                            onClick = { range = option; offset = 0 },
                            label = { Text(option.label) }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    OutlinedButton(onClick = { offset -= 1 }) { Text("Anterior") }
                    Text(
                        text = "${dateOnly(period.first)} - ${dateOnly(period.second)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(onClick = { offset += 1 }) { Text("Siguiente") }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Total Gastos del Período",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = money(totalExpenses),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Efectivo: ${money(cashExpenses)} · Transferencia: ${
                                money(
                                    transferExpenses
                                )
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filtro por Categoría",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = { showForm = true },
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Nuevo",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Registrar Gasto")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryFilter == null,
                        onClick = { selectedCategoryFilter = null },
                        label = { Text("Todas") }
                    )
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = { selectedCategoryFilter = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            if (filteredExpenses.isEmpty() && !state.isLoading) {
                item {
                    Text(
                        text = "No hay gastos registrados para este período / categoría.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            items(filteredExpenses, key = Expense::id) { expense ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssistChip(
                                onClick = {},
                                label = { Text(expense.category.label) },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.TrendingDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            )
                            Text(
                                text = money(expense.amount),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dateTime(expense.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Medio: " + expense.paymentMethod.joinToString {
                                    if (it.type == PaymentType.CASH) "Efectivo" else "Transferencia"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (expense.note.isNotBlank()) {
                            Text(
                                text = "Concepto: ${expense.note}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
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
        title = { Text("Registrar Gasto Operativo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Categoría del gasto",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Importe abonado ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Medio de pago",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = paymentType == PaymentType.CASH,
                        onClick = { paymentType = PaymentType.CASH },
                        label = { Text("Efectivo") }
                    )
                    FilterChip(
                        selected = paymentType == PaymentType.TRANSFER,
                        onClick = { paymentType = PaymentType.TRANSFER },
                        label = { Text("Transferencia") }
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota / concepto explicativo") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && amount > 0.0,
                onClick = {
                    onSave(
                        category,
                        amount,
                        paymentType,
                        note.trim()
                    )
                }
            ) { Text("Guardar Gasto") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun periodRange(range: ExpenseRange, offset: Int): Pair<Long, Long> {
    val today = LocalDate.now(expenseZone)
    val selected = when (range) {
        ExpenseRange.TODAY -> today.plusDays(offset.toLong())
        ExpenseRange.WEEK -> today.plusWeeks(offset.toLong())
        ExpenseRange.MONTH -> today.plusMonths(offset.toLong())
    }
    val first = when (range) {
        ExpenseRange.TODAY -> selected
        ExpenseRange.WEEK -> selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        ExpenseRange.MONTH -> selected.withDayOfMonth(1)
    }
    val endExclusive = when (range) {
        ExpenseRange.TODAY -> first.plusDays(1)
        ExpenseRange.WEEK -> first.plusWeeks(1)
        ExpenseRange.MONTH -> first.plusMonths(1)
    }
    return first.atStartOfDay(expenseZone).toInstant().toEpochMilli() to
            endExclusive.atStartOfDay(expenseZone).toInstant().toEpochMilli() - 1
}
