package com.feliapp.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.TopProductSales
import com.feliapp.domain.model.product.Product
import com.feliapp.ui.viewmodel.FinanceViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

private enum class DashboardRange(val label: String) { TODAY("Hoy"), WEEK("Semana"), MONTH("Mes") }

private val financeZone = ZoneId.of("America/Argentina/Buenos_Aires")

@Composable
fun FinanceDashboardScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var range by remember { mutableStateOf(DashboardRange.TODAY) }
    var offset by remember { mutableIntStateOf(0) }
    val period = periodRange(range, offset)

    LaunchedEffect(range, offset) { viewModel.loadDashboard(period.first, period.second) }

    FinancePage("Dashboard", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FinanceFeedback(state)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DashboardRange.entries.forEach { option ->
                        FilterChip(
                            selected = range == option,
                            onClick = { range = option; offset = 0 },
                            label = { Text(option.label) })
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(onClick = { offset -= 1 }) { Text("Anterior") }
                    Text(
                        "${dateOnly(period.first)} - ${dateOnly(period.second)}",
                        modifier = Modifier.padding(top = 14.dp)
                    )
                    OutlinedButton(onClick = { offset += 1 }) { Text("Siguiente") }
                }
            }
            state.dashboard?.let { dashboard ->
                item {
                    MetricCard(
                        "Ventas",
                        money(dashboard.salesTotal),
                        "${dashboard.orderCount} ?rdenes confirmadas"
                    )
                }
                item {
                    MetricCard(
                        "Efectivo cobrado",
                        money(dashboard.cashIncome),
                        "Transferencias: ${money(dashboard.transferIncome)}"
                    )
                }
                item {
                    MetricCard(
                        "Pendiente de cobro",
                        money(dashboard.pendingToCollect),
                        "Ventas del per?odo"
                    )
                }
                item {
                    MetricCard(
                        "Gastos",
                        money(dashboard.expensesTotal),
                        "Efectivo ${money(dashboard.cashExpenses)} ? Transferencia ${money(dashboard.transferExpenses)}"
                    )
                }
                item {
                    MetricCard(
                        "Flujo neto",
                        money(dashboard.netCashFlow),
                        "Ingresos cobrados menos gastos"
                    )
                }
                item {
                    Text(
                        "Productos m?s vendidos",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (dashboard.topProducts.isEmpty()) item { Text("Sin ventas en este per?odo.") }
                items(
                    dashboard.topProducts,
                    key = { "top-${it.productId}" }) { item -> TopProductCard(item) }
                item {
                    Text(
                        "Stock bajo",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (dashboard.lowStockProducts.isEmpty()) item { Text("No hay productos con stock bajo.") }
                items(
                    dashboard.lowStockProducts,
                    key = { "low-${it.id}" }) { product -> LowStockCard(product) }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, subtitle: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TopProductCard(product: TopProductSales) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(product.article, style = MaterialTheme.typography.titleSmall)
                Text("Cantidad: ${product.quantity}")
            }
            Text(money(product.total))
        }
    }
}

@Composable
private fun LowStockCard(product: Product) {
    val quantity = if (product.saleWeight) "${product.weight} kg" else product.stock.toString()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(product.article, style = MaterialTheme.typography.titleSmall)
            Text("Stock actual: $quantity")
        }
    }
}

private fun periodRange(range: DashboardRange, offset: Int): Pair<Long, Long> {
    val today = LocalDate.now(financeZone)
    val selected = when (range) {
        DashboardRange.TODAY -> today.plusDays(offset.toLong())
        DashboardRange.WEEK -> today.plusWeeks(offset.toLong())
        DashboardRange.MONTH -> today.plusMonths(offset.toLong())
    }
    val first = when (range) {
        DashboardRange.TODAY -> selected
        DashboardRange.WEEK -> selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        DashboardRange.MONTH -> selected.withDayOfMonth(1)
    }
    val endExclusive = when (range) {
        DashboardRange.TODAY -> first.plusDays(1)
        DashboardRange.WEEK -> first.plusWeeks(1)
        DashboardRange.MONTH -> first.plusMonths(1)
    }
    return first.atStartOfDay(financeZone).toInstant().toEpochMilli() to
            endExclusive.atStartOfDay(financeZone).toInstant().toEpochMilli() - 1
}
