package com.feliapp.ui.screens.finance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.finance.CustomerLedgerTransaction
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.ui.screens.orders.ordersPendings.UpdatePayedValueBottomSheet
import com.feliapp.ui.viewmodel.FinanceViewModel

enum class CustomerLedgerViewMode {
    CUSTOMER_LIST,
    CUSTOMER_DETAIL
}

enum class CustomerDetailTab {
    ORDERS,
    MOVEMENTS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerLedgerScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.state.collectAsState()
    var viewMode by remember { mutableStateOf(CustomerLedgerViewMode.CUSTOMER_LIST) }
    var detailTab by remember { mutableStateOf(CustomerDetailTab.ORDERS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedOrderForPayment by remember { mutableStateOf<OrderModel?>(null) }
    var showCustomerBottomSheet by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }

    LaunchedEffect(Unit) { viewModel.loadCustomers() }

    val debtorsList = remember(state.customers) {
        state.customers.filter { it.currentBalance > 0 }
    }
    val totalPendingToCollect = remember(debtorsList) {
        debtorsList.sumOf { it.currentBalance }
    }

    val onlyDebtors = state.onlyDebtorsFilter

    val displayedCustomers = remember(state.customers, searchQuery, onlyDebtors) {
        val base = if (onlyDebtors) {
            state.customers.filter { it.currentBalance > 0 }
                .sortedByDescending { it.currentBalance }
        } else {
            state.customers
        }
        if (searchQuery.isBlank()) base
        else base.filter { customer ->
            val fullName = customerName(customer)
            fullName.contains(searchQuery, ignoreCase = true) ||
                    customer.phone.contains(searchQuery, ignoreCase = true)
        }
    }

    FinancePage("Cuenta Corriente", onBack) { modifier ->
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.error != null || state.message != null || state.isLoading) {
                item {
                    FinanceFeedback(state)
                }
            }

            // =========================================================================
            // VISTA 1: LISTA DE CLIENTES (CUSTOMER_LIST)
            // =========================================================================
            if (viewMode == CustomerLedgerViewMode.CUSTOMER_LIST) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (totalPendingToCollect > 0) MaterialTheme.colorScheme.errorContainer.copy(
                                alpha = 0.35f
                            )
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pendiente de Cobro Total",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (debtorsList.isNotEmpty()) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${debtorsList.size} pendientes de cobro",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (debtorsList.isNotEmpty()) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 4.dp
                                        )
                                    )
                                }
                            }
                            Text(
                                text = money(totalPendingToCollect),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (totalPendingToCollect > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Monto acumulado de ventas a crédito en cuenta corriente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Buscar cliente") },
                        placeholder = { Text("Escribe nombre, apellido o teléfono...") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Buscar",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (onlyDebtors) "+Saldo (${displayedCustomers.size})" else "Clientes (${displayedCustomers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !onlyDebtors,
                                onClick = { viewModel.setOnlyDebtorsFilter(false) },
                                label = {
                                    Text(
                                        "Todos",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                            FilterChip(
                                selected = onlyDebtors,
                                onClick = { viewModel.setOnlyDebtorsFilter(true) },
                                label = {
                                    Text(
                                        "+Saldo (${debtorsList.size})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            )
                        }
                    }
                }

                if (displayedCustomers.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "No se encontraron clientes.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (onlyDebtors) "No hay clientes con saldo pendiente de cobro."
                                    else if (searchQuery.isBlank()) "No hay clientes registrados en el sistema."
                                    else "No coinciden clientes con \"$searchQuery\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(displayedCustomers, key = { "customer-${it.id}" }) { customer ->
                    CustomerListItemCard(
                        customer = customer,
                        onClick = {
                            viewModel.selectCustomer(customer)
                            viewMode = CustomerLedgerViewMode.CUSTOMER_DETAIL
                        },
                        onEdit = {
                            editingCustomer = customer
                            showCustomerBottomSheet = true
                        }
                    )
                }
            }

            // =========================================================================
            // VISTA 2: DETALLE DE CUENTA CORRIENTE (CUSTOMER_DETAIL)
            // =========================================================================
            if (viewMode == CustomerLedgerViewMode.CUSTOMER_DETAIL) {
                item {
                    OutlinedButton(
                        onClick = { viewMode = CustomerLedgerViewMode.CUSTOMER_LIST },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Volver a clientes", fontWeight = FontWeight.Bold)
                    }
                }

                state.ledger?.let { ledger ->
                    val balance = ledger.customer.currentBalance
                    val isDebtor = balance > 0

                    // Card de Resumen del Cliente con Pestañas
                    item {
                        CustomerBalanceCard(
                            customer = ledger.customer,
                            balance = balance,
                            isDebtor = isDebtor,
                            ordersCount = ledger.orders.size,
                            transactionsCount = ledger.transactions.size,
                            selectedTab = detailTab,
                            onSelectTab = { detailTab = it },
                            onEdit = {
                                editingCustomer = ledger.customer
                                showCustomerBottomSheet = true
                            }
                        )
                    }

                    // Pestaña 1: Órdenes a Crédito
                    if (detailTab == CustomerDetailTab.ORDERS) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Órdenes a Crédito",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FilterChip(
                                    selected = state.onlyPendingOrders,
                                    onClick = { viewModel.togglePendingOrders() },
                                    label = { Text("Sólo pendientes") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        if (ledger.orders.isEmpty()) {
                            item {
                                OutlinedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Text(
                                        "No hay órdenes registradas para este cliente.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }

                        items(
                            ledger.orders,
                            key = { "order-${it.docId}" }
                        ) { order ->
                            ExpandableOrderLedgerCard(
                                order = order,
                                allTransactions = ledger.transactions,
                                onManagePayment = { selectedOrderForPayment = it }
                            )
                        }

                        if (ledger.hasMoreOrders) {
                            item {
                                androidx.compose.material3.TextButton(
                                    onClick = { viewModel.loadMoreOrders() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Cargar más órdenes")
                                }
                            }
                        }
                    }

                    // Pestaña 2: Historial de Pagos y Movimientos
                    if (detailTab == CustomerDetailTab.MOVEMENTS) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Historial de Pagos y Movimientos",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${ledger.transactions.size} movimiento(s)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (ledger.transactions.isEmpty()) {
                            item {
                                OutlinedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Text(
                                        "No hay transacciones ni pagos registrados.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }

                        items(
                            ledger.transactions,
                            key = { "transaction-${it.id}" }
                        ) { transaction ->
                            CleanTransactionLedgerCard(transaction)
                        }

                        if (ledger.hasMoreTransactions) {
                            item {
                                androidx.compose.material3.TextButton(
                                    onClick = { viewModel.loadMoreTransactions() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Cargar más movimientos")
                                }
                            }
                        }
                    }
                }

                if (!state.isLoading && state.selectedCustomer == null) {
                    item {
                        EmptyCustomerSelectionState()
                    }
                }
            }
        }
    }

    // Bottom Sheet para editar cliente
    if (showCustomerBottomSheet) {
        CustomerBottomSheet(
            customer = editingCustomer,
            onDismiss = { showCustomerBottomSheet = false },
            onSave = { name, lastname, phone, address ->
                val current = editingCustomer
                viewModel.saveCustomer(
                    Customer(
                        id = current?.id,
                        name = name,
                        lastname = lastname,
                        phone = phone,
                        address = address,
                        currentBalance = current?.currentBalance ?: 0.0,
                        lastPurchaseDate = current?.lastPurchaseDate
                    )
                )
                showCustomerBottomSheet = false
            }
        )
    }

    // Modal Bottom Sheet para gestionar pagos
    if (selectedOrderForPayment != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedOrderForPayment = null }
        ) {
            UpdatePayedValueBottomSheet(
                order = selectedOrderForPayment!!,
                updateOrder = { amountPaid, paymentMethod, discountAmount ->
                    viewModel.registerOrderPayment(
                        order = selectedOrderForPayment!!,
                        amountPaid = amountPaid,
                        paymentMethod = paymentMethod,
                        discountAmount = discountAmount
                    )
                    selectedOrderForPayment = null
                }
            )
        }
    }
}

@Composable
private fun CustomerListItemCard(
    customer: Customer,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val isDebtor = customer.currentBalance > 0
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = if (isDebtor) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = getInitials(customer),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = customerName(customer),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (customer.phone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = customer.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Editar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isDebtor) "Saldo Pendiente" else "Saldo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = money(customer.currentBalance),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDebtor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isDebtor) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isDebtor) "PENDIENTE" else "AL DÍA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerBalanceCard(
    customer: Customer,
    balance: Double,
    isDebtor: Boolean,
    ordersCount: Int,
    transactionsCount: Int,
    selectedTab: CustomerDetailTab,
    onSelectTab: (CustomerDetailTab) -> Unit,
    onEdit: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isDebtor) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = if (isDebtor) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = getInitials(customer),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onError
                            else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = customerName(customer),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (customer.phone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer.copy(
                                        alpha = 0.7f
                                    )
                                    else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = customer.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer.copy(
                                        alpha = 0.8f
                                    )
                                    else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDebtor) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = if (isDebtor) "PENDIENTE" else "AL DÍA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onError
                            else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            HorizontalDivider(
                color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
            )

            Column {
                Text(
                    text = if (isDebtor) "Saldo a cobrar" else "Saldo actual",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Text(
                    text = money(balance),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDebtor) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }

            // Pestañas de selección
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == CustomerDetailTab.ORDERS,
                    onClick = { onSelectTab(CustomerDetailTab.ORDERS) },
                    label = { Text("Órdenes: $ordersCount", fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
                FilterChip(
                    selected = selectedTab == CustomerDetailTab.MOVEMENTS,
                    onClick = { onSelectTab(CustomerDetailTab.MOVEMENTS) },
                    label = {
                        Text(
                            "Movimientos: $transactionsCount",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}

@Composable
private fun ExpandableOrderLedgerCard(
    order: OrderModel,
    allTransactions: List<CustomerLedgerTransaction>,
    onManagePayment: (OrderModel) -> Unit
) {
    val pending = (order.total - order.payed).coerceAtLeast(0.0)
    var isExpanded by remember { mutableStateOf(false) }

    // Descuentos aplicados
    val manualDiscount =
        order.discount.takeIf { it > 0 } ?: order.pricing?.manualDiscount?.takeIf { it > 0 } ?: 0.0
    val promoDiscount = (order.promotionDiscount ?: 0.0).takeIf { it > 0 }
        ?: order.pricing?.promotionDiscount?.takeIf { it > 0 } ?: 0.0
    val volumeDiscount = (order.pricing?.volumeDiscount ?: 0.0).takeIf { it > 0 } ?: 0.0
    val totalDiscount = manualDiscount + promoDiscount + volumeDiscount
    val grossSubtotal = order.pricing?.grossSubtotal ?: (order.total + totalDiscount)

    // Filtrar transacciones/pagos asociados a esta orden
    val orderTransactions = remember(order, allTransactions) {
        allTransactions.filter {
            it.orderId == order.docId || (order.id > 0 && it.orderId == order.id.toString())
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado: Número de Orden, Fecha, Tag de Estado y Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Orden ${order.id}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dateTime(order.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = when {
                            pending <= 0.0 -> MaterialTheme.colorScheme.primaryContainer
                            order.payed > 0.0 -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                    ) {
                        Text(
                            text = when {
                                pending <= 0.0 -> "PAGADO"
                                order.payed > 0.0 -> "PARCIAL"
                                else -> "PENDIENTE"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                pending <= 0.0 -> MaterialTheme.colorScheme.onPrimaryContainer
                                order.payed > 0.0 -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Colapsar" else "Desplegar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // Desglose Financiero Estructurado en Columnas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = money(order.total),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column {
                    Text(
                        text = "Pagado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = money(order.payed),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (order.payed > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Pendiente",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pending > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = money(pending),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (pending > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Mapeo de Descuentos si aplican
            if (totalDiscount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (grossSubtotal > order.total) "Subtotal: ${money(grossSubtotal)}" else "Descuento aplicado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "-${money(totalDiscount)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Botón para Gestionar Pago
            if (pending > 0) {
                Button(
                    onClick = { onManagePayment(order) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Gestionar Pago",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Sección Desplegable con Productos Y Pagos Registrados (animación coordinada sin animateContentSize duplicado)
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = tween(300)) + fadeIn(
                    animationSpec = tween(
                        300
                    )
                ),
                exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(
                    animationSpec = tween(
                        300
                    )
                )
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Detalle de Productos
                        Text(
                            text = "Productos (${order.items.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (order.items.isEmpty()) {
                            Text(
                                text = "Sin productos cargados en esta orden.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            order.items.forEach { item ->
                                val itemSubtotal =
                                    if (item.subtotal > 0) item.subtotal else item.unitPrice * item.quantity.toDouble()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.article} (${formatQuantity(item.quantity.toDouble())} u)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = money(itemSubtotal),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )

                        // 2. Historial de Pagos / Transacciones de esta orden
                        Text(
                            text = "Pagos y Movimientos de esta Orden (${orderTransactions.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (orderTransactions.isEmpty()) {
                            Text(
                                text = "No se registran pagos individuales para esta orden.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            orderTransactions.forEach { tx ->
                                val txLabel = if (tx.type == "PAY") "Pago" else "Movimiento"
                                val cleanNote = tx.note.replace("#", "")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$txLabel - ${dateTime(tx.createdAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (cleanNote.isNotBlank()) {
                                            Text(
                                                text = cleanNote,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = money(tx.amount),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (tx.type == "PAY") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (!order.comments.isNullOrBlank()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 2.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            Text(
                                text = "Nota: ${order.comments}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanTransactionLedgerCard(transaction: CustomerLedgerTransaction) {
    val isPay = transaction.type == "PAY"
    val label = when (transaction.type) {
        "SALE" -> "Venta a Crédito"
        "PAY" -> "Pago Recibido"
        else -> "Movimiento"
    }
    val cleanNote = transaction.note.replace("#", "")

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                if (isPay) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.errorContainer,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPay) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isPay) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }

                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = dateTime(transaction.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isPay) "Monto abonado" else "Monto venta",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = money(transaction.amount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isPay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                if (transaction.balanceAfter != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Saldo resultante",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = money(transaction.balanceAfter),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (transaction.type == "SALE" && transaction.debt != null) {
                Text(
                    text = "Deuda registrada: ${money(transaction.debt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (cleanNote.isNotBlank()) {
                Text(
                    text = "Nota: $cleanNote",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyCustomerSelectionState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.PersonSearch,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            "Selecciona o busca un cliente",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Usa el buscador arriba para consultar la libreta de cuenta corriente, ver las órdenes a crédito y el historial de pagos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerBottomSheet(
    customer: Customer?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember(customer) { mutableStateOf(customer?.name.orEmpty()) }
    var lastname by remember(customer) { mutableStateOf(customer?.lastname.orEmpty()) }
    var phone by remember(customer) { mutableStateOf(customer?.phone.orEmpty()) }
    var address by remember(customer) { mutableStateOf(customer?.address.orEmpty()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (customer == null) "Nuevo Cliente" else "Editar Cliente",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider()

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            OutlinedTextField(
                value = lastname,
                onValueChange = { lastname = it },
                label = { Text("Apellido") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Teléfono") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Dirección") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSave(
                            name.trim(),
                            lastname.trim(),
                            phone.trim(),
                            address.trim()
                        )
                    },
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}

private fun customerName(customer: Customer): String =
    listOf(customer.name, customer.lastname).filter(String::isNotBlank).joinToString(" ")
        .ifBlank { "Cliente ${customer.id.orEmpty()}" }

private fun getInitials(customer: Customer): String {
    val first = customer.name.take(1).uppercase()
    val last = customer.lastname.take(1).uppercase()
    return (first + last).ifBlank { "C" }
}
