package com.feliapp.ui.screens.finance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.feliapp.domain.model.finance.TopProductSales
import com.feliapp.ui.viewmodel.FinanceViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class DashboardRange(val label: String) { TODAY("Hoy"), WEEK("Semana"), MONTH("Mes") }

private val financeZone = ZoneId.of("America/Argentina/Buenos_Aires")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceDashboardScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null,
    onNavigateToExpenses: () -> Unit = {},
    onNavigateToLedger: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()

    // Convertir el string guardado a enum
    val savedRange = try {
        DashboardRange.valueOf(state.initialDashboardRange)
    } catch (e: Exception) {
        DashboardRange.TODAY
    }

    var range by remember(state.initialDashboardRange) { mutableStateOf(savedRange) }
    var offset by remember { mutableIntStateOf(0) }
    val period = periodRange(range, offset)

    LaunchedEffect(range, offset) { viewModel.loadDashboard(period.first, period.second) }

    FinancePage(
        title = "Dashboard Financiero",
        onBack = onBack,
        actions = {
            IconButton(onClick = onNavigateToExpenses) {
                Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Gastos Operativos")
            }
        }
    ) { modifier ->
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
                    DashboardRange.entries.forEach { option ->
                        FilterChip(
                            selected = range == option,
                            onClick = {
                                range = option
                                offset = 0
                                viewModel.saveDashboardRangePreference(option.name)
                            },
                            label = { Text(option.label) }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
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
            }
            state.dashboard?.let { dashboard ->
                item {
                    MetricCard(
                        title = "Ventas Totales",
                        value = money(dashboard.salesTotal),
                        subtitle = buildString {
                            append("${dashboard.orderCount} órdenes confirmadas")
                            if (dashboard.customerDiscountsTotal > 0.0) {
                                append(" · Desc. clientes: ${money(dashboard.customerDiscountsTotal)}")
                            }
                        }
                    )
                }
                item {
                    InternalConsumptionCard(
                        count = dashboard.internalConsumptionCount,
                        totalCost = dashboard.internalConsumptionTotal,
                        absorbed = dashboard.internalConsumptionAbsorbed,
                        recovered = dashboard.internalConsumptionCollected,
                        pending = dashboard.internalConsumptionPending
                    )
                }
                item {
                    MetricCard(
                        title = "Efectivo Cobrado",
                        value = money(dashboard.cashIncome),
                        subtitle = "Transferencias: ${money(dashboard.transferIncome)}"
                    )
                }
                item {
                    MetricCard(
                        title = "Pendiente de Cobro",
                        value = money(dashboard.pendingToCollect),
                        subtitle = "Ventas a crédito de clientes (Cuenta Corriente)",
                        onClick = {
                            onNavigateToLedger()
                        }
                    )
                }
                item {
                    MetricCard(
                        title = "Gastos Operativos",
                        value = money(dashboard.expensesTotal),
                        subtitle = "Efectivo: ${money(dashboard.cashExpenses)} · Transferencia: ${
                            money(
                                dashboard.transferExpenses
                            )
                        }",
                        onClick = onNavigateToExpenses
                    )
                }
                item {
                    MetricCard(
                        title = "Flujo Neto de Caja",
                        value = money(dashboard.netCashFlow),
                        subtitle = "Ingresos cobrados menos gastos abonados"
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Productos más vendidos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (dashboard.topProducts.isEmpty()) {
                    item {
                        Text(
                            text = "Sin ventas en este período.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(
                    dashboard.topProducts,
                    key = { "top-${it.productId}" }
                ) { item -> TopProductCard(item) }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InternalConsumptionCard(
    count: Int,
    totalCost: Double,
    absorbed: Double,
    recovered: Double,
    pending: Double
) {
    val hasActivity = count > 0 || recovered > 0.0
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (hasActivity) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = if (hasActivity) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Consumo Interno (al costo)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (hasActivity) {
                                "$count retiro(s) · Excluido de ventas"
                            } else {
                                "Sin retiros en este período"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = money(totalCost),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (hasActivity) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InternalSubMetricTile(
                    label = "Absorbido",
                    amount = money(absorbed),
                    helper = "Negocio",
                    highlightColor = MaterialTheme.colorScheme.tertiary,
                    active = absorbed > 0.0,
                    modifier = Modifier.weight(1f)
                )
                InternalSubMetricTile(
                    label = "Recuperado",
                    amount = money(recovered),
                    helper = "En caja",
                    highlightColor = MaterialTheme.colorScheme.primary,
                    active = recovered > 0.0,
                    modifier = Modifier.weight(1f)
                )
                InternalSubMetricTile(
                    label = "Pendiente CC",
                    amount = money(pending),
                    helper = "Interna",
                    highlightColor = MaterialTheme.colorScheme.secondary,
                    active = pending > 0.0,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun InternalSubMetricTile(
    label: String,
    amount: String,
    helper: String,
    highlightColor: androidx.compose.ui.graphics.Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (active) highlightColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = helper,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TopProductCard(product: TopProductSales) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                if (product.branch.isNotBlank()) {
                    Text(
                        text = product.branch,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = product.article,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Unidades vendidas: ${formatQuantity(product.quantity)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = money(product.total),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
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
