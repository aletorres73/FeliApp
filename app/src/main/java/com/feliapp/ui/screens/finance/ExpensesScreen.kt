package com.feliapp.ui.screens.finance

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.Expense
import com.feliapp.domain.model.finance.ExpenseCategory
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.ui.viewmodel.FinanceViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

private enum class ExpenseRange(val label: String) { TODAY("Hoy"), WEEK("Semana"), MONTH("Mes") }

private val expenseZone = ZoneId.of("America/Argentina/Buenos_Aires")

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var deletingExpense by remember { mutableStateOf<Expense?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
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
    val cashExpenses = filteredExpenses.sumOf { exp ->
        exp.paymentMethod.filter { it.type == PaymentType.CASH }.sumOf { it.amount }
    }
    val otherExpenses = filteredExpenses.sumOf { exp ->
        exp.paymentMethod.filter { it.type != PaymentType.CASH }.sumOf { it.amount }
    }
    val accountNamesById = remember(state.treasuryAccounts) {
        state.treasuryAccounts.associate { it.id to it.name }
    }

    FinancePage("Gastos Operativos", onBack) { modifier ->
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 100.dp
            ),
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
                            text = "Efectivo: ${money(cashExpenses)} · Otros/Banco: ${
                                money(
                                    otherExpenses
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
                        onClick = {
                            editingExpense = null
                            showForm = true
                        },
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = money(expense.amount),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                IconButton(
                                    onClick = {
                                        editingExpense = expense
                                        showForm = true
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Editar gasto",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { deletingExpense = expense }
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Eliminar gasto",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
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
                                text = "Medio: " + expense.paymentMethod.joinToString { method ->
                                    val baseLabel = when (method.type) {
                                        PaymentType.CASH -> "Efectivo"
                                        PaymentType.TRANSFER -> "Transferencia"
                                        PaymentType.CARD -> "Tarjeta"
                                        PaymentType.QR -> "QR"
                                        PaymentType.MIXED -> "Mixto"
                                    }
                                    val accLabel = method.accountId?.let { accountNamesById[it] }
                                    if (accLabel != null) "$baseLabel ($accLabel)" else baseLabel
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
        ModalBottomSheet(
            onDismissRequest = {
                showForm = false
                editingExpense = null
            },
            sheetState = sheetState
        ) {
            RegisterExpenseBottomSheet(
                initialExpense = editingExpense,
                accounts = state.treasuryAccounts,
                onDismiss = {
                    showForm = false
                    editingExpense = null
                },
                onSave = { expense ->
                    if (editingExpense != null) {
                        viewModel.updateExpense(expense)
                    } else {
                        viewModel.saveExpense(expense)
                    }
                    showForm = false
                    editingExpense = null
                }
            )
        }
    }

    deletingExpense?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingExpense = null },
            title = { Text("Eliminar gasto") },
            text = {
                Text(
                    "¿Seguro que querés eliminar este gasto (${target.category.label} · ${
                        money(
                            target.amount
                        )
                    })?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteExpense(target.id)
                        deletingExpense = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingExpense = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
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
