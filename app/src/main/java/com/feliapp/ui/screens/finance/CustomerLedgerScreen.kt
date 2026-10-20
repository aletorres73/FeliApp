package com.feliapp.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.finance.CustomerLedgerTransaction
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.ui.viewmodel.FinanceViewModel

@Composable
fun CustomerLedgerScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var customerMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadCustomers() }

    FinancePage("Cuenta Corriente", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinanceFeedback(state)
                OutlinedButton(
                    onClick = { customerMenu = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = "Cliente",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = state.selectedCustomer?.let(::customerName)
                                    ?: "Seleccionar cliente",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Desplegar")
                    }
                }
                DropdownMenu(
                    expanded = customerMenu,
                    onDismissRequest = { customerMenu = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    state.customers.forEach { customer ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    customerName(customer),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            onClick = {
                                customerMenu = false
                                viewModel.selectCustomer(customer)
                            }
                        )
                    }
                }
            }

            state.ledger?.let { ledger ->
                val balance = ledger.customer.currentBalance
                val isDebtor = balance > 0

                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDebtor) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = customerName(ledger.customer),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (isDebtor) "Saldo a cobrar: ${money(balance)}"
                                else "Saldo al día: ${money(balance)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDebtor) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text("Órdenes: ${ledger.orders.size}") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ReceiptLong,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                                AssistChip(
                                    onClick = {},
                                    label = { Text("Movimientos: ${ledger.transactions.size}") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Órdenes a Crédito",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (ledger.orders.isEmpty()) {
                    item {
                        Text(
                            "No hay órdenes registradas para este cliente.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(
                    ledger.orders,
                    key = { "order-${it.docId}" }
                ) { order -> OrderLedgerCard(order) }

                item {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Historial de Pagos y Movimientos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (ledger.transactions.isEmpty()) {
                    item {
                        Text(
                            "No hay transacciones ni pagos registrados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(
                    ledger.transactions,
                    key = { "transaction-${it.id}" }
                ) { transaction ->
                    TransactionLedgerCard(transaction)
                }
            }

            if (!state.isLoading && state.selectedCustomer == null) {
                item {
                    Text(
                        "Selecciona un cliente arriba para consultar su libreta de cuenta corriente y saldo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderLedgerCard(order: OrderModel) {
    val pending = (order.total - order.payed).coerceAtLeast(0.0)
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Orden #${order.id}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    dateTime(order.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Total: ${money(order.total)} · Pagado: ${money(order.payed)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (pending > 0) {
                    Text(
                        "Pendiente: ${money(pending)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        "Pagado",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionLedgerCard(transaction: CustomerLedgerTransaction) {
    val label = when (transaction.type) {
        "SALE" -> "Venta a Crédito"
        "PAY" -> "Pago Recibido"
        else -> "Movimiento"
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (transaction.type == "PAY") MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    dateTime(transaction.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (transaction.type == "SALE") {
                Text(
                    "Monto: ${money(transaction.amount)} · Deuda registrada: ${
                        money(
                            transaction.debt ?: 0.0
                        )
                    }",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    "Importe abonado: ${money(transaction.amount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (transaction.balanceAfter != null) {
                Text(
                    "Saldo después: ${money(transaction.balanceAfter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (transaction.orderId.isNotBlank()) {
                Text(
                    "Orden ref: #${transaction.orderId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (transaction.note.isNotBlank()) {
                Text(
                    "Nota: ${transaction.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun customerName(customer: Customer): String =
    listOf(customer.name, customer.lastname).filter(String::isNotBlank).joinToString(" ")
        .ifBlank { "Cliente ${customer.id.orEmpty()}" }
