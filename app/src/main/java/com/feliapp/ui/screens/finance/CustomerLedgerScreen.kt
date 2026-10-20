package com.feliapp.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.Modifier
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

    FinancePage("Cuenta corriente", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FinanceFeedback(state)
                OutlinedButton(
                    onClick = { customerMenu = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(state.selectedCustomer?.let(::customerName) ?: "Seleccionar cliente")
                }
                DropdownMenu(expanded = customerMenu, onDismissRequest = { customerMenu = false }) {
                    state.customers.forEach { customer ->
                        DropdownMenuItem(
                            text = { Text(customerName(customer)) },
                            onClick = {
                                customerMenu = false
                                viewModel.selectCustomer(customer)
                            }
                        )
                    }
                }
            }
            state.ledger?.let { ledger ->
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                customerName(ledger.customer),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("Saldo actual: ${money(ledger.customer.currentBalance)}")
                            Text("?rdenes: ${ledger.orders.size} ? Movimientos: ${ledger.transactions.size}")
                        }
                    }
                }
                item {
                    Text(
                        "?rdenes",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (ledger.orders.isEmpty()) item { Text("No hay ?rdenes para este cliente.") }
                items(
                    ledger.orders,
                    key = { "order-${it.docId}" }) { order -> OrderLedgerCard(order) }
                item {
                    Text(
                        "Pagos y movimientos",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (ledger.transactions.isEmpty()) item { Text("No hay transacciones registradas.") }
                items(
                    ledger.transactions,
                    key = { "transaction-${it.id}" }) { transaction ->
                    TransactionLedgerCard(
                        transaction
                    )
                }
            }
            if (!state.isLoading && state.selectedCustomer == null) {
                item { Text("Selecciona un cliente para consultar su saldo e historial.") }
            }
        }
    }
}

@Composable
private fun OrderLedgerCard(order: OrderModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                "Orden #${order.id} ? ${dateTime(order.createdAt)}",
                style = MaterialTheme.typography.titleSmall
            )
            Text("Total: ${money(order.total)} ? Pagado: ${money(order.payed)}")
            Text("Pendiente: ${money((order.total - order.payed).coerceAtLeast(0.0))}")
        }
    }
}

@Composable
private fun TransactionLedgerCard(transaction: CustomerLedgerTransaction) {
    val label = when (transaction.type) {
        "SALE" -> "Venta"
        "PAY" -> "Pago"
        else -> "Movimiento"
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                "$label ? ${dateTime(transaction.createdAt)}",
                style = MaterialTheme.typography.titleSmall
            )
            if (transaction.type == "SALE") {
                Text("Pagado: ${money(transaction.amount)} ? Deuda: ${money(transaction.debt ?: 0.0)}")
            } else {
                Text("Importe: ${money(transaction.amount)}")
            }
            if (transaction.balanceAfter != null) Text("Saldo despu?s: ${money(transaction.balanceAfter)}")
            if (transaction.orderId.isNotBlank()) Text("Orden: ${transaction.orderId}")
            if (transaction.note.isNotBlank()) Text(transaction.note)
        }
    }
}

private fun customerName(customer: Customer): String =
    listOf(customer.name, customer.lastname).filter(String::isNotBlank).joinToString(" ")
        .ifBlank { "Cliente ${customer.id.orEmpty()}" }
