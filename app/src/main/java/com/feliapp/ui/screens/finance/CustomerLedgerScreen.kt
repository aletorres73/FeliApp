package com.feliapp.ui.screens.finance

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerPricingMode
import com.feliapp.domain.model.customers.CustomerProfileUpdate
import com.feliapp.domain.model.customers.normalizeDiscountPercent
import com.feliapp.domain.model.finance.CustomerBalanceStatus
import com.feliapp.domain.model.finance.CustomerLedgerFilter
import com.feliapp.domain.model.finance.CustomerLedgerTransaction
import com.feliapp.domain.model.finance.LedgerTransactionDirection
import com.feliapp.domain.model.finance.customerFullName
import com.feliapp.domain.model.finance.customerInitials
import com.feliapp.domain.model.finance.formatPartialCount
import com.feliapp.domain.model.finance.getCustomerBalanceStatus
import com.feliapp.domain.model.finance.getLedgerTransactionPresentation
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.ui.screens.orders.ordersPendings.OrderDetailBottomSheet
import com.feliapp.ui.screens.orders.ordersPendings.UpdatePayedValueBottomSheet
import com.feliapp.ui.viewmodel.CustomerDetailTab
import com.feliapp.ui.viewmodel.CustomerLedgerEvent
import com.feliapp.ui.viewmodel.CustomerLedgerViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerLedgerScreen(
    initialFilterParam: String? = null,
    navigationEntryId: String = "",
    viewModel: CustomerLedgerViewModel = hiltViewModel(),
    onEditOrderInPos: (OrderModel, Customer) -> Unit = { _, _ -> },
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedOrderForPayment by remember { mutableStateOf<OrderModel?>(null) }
    var selectedOrderForDetail by remember { mutableStateOf<OrderModel?>(null) }
    var selectedOrderForShare by remember { mutableStateOf<OrderModel?>(null) }
    var shareBalanceActive by remember { mutableStateOf(false) }
    var showCustomerBottomSheet by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }

    LaunchedEffect(navigationEntryId, initialFilterParam) {
        selectedOrderForPayment = null
        selectedOrderForDetail = null
        selectedOrderForShare = null
        shareBalanceActive = false
        showCustomerBottomSheet = false
        editingCustomer = null
        viewModel.onEnterScreen(CustomerLedgerFilter.fromParam(initialFilterParam))
    }

    LaunchedEffect(state.selectedCustomerId) {
        selectedOrderForShare = null
        shareBalanceActive = false
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CustomerLedgerEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is CustomerLedgerEvent.ShowError -> snackbarHostState.showSnackbar(event.message)
                CustomerLedgerEvent.CloseCustomerForm -> {
                    showCustomerBottomSheet = false
                    editingCustomer = null
                }

                CustomerLedgerEvent.ClosePaymentSheet -> {
                    selectedOrderForPayment = null
                }
            }
        }
    }

    BackHandler(enabled = state.isDetailView) {
        selectedOrderForPayment = null
        selectedOrderForShare = null
        shareBalanceActive = false
        viewModel.backToCustomerList()
    }

    FinancePage(
        title = "Cuenta Corriente",
        onBack = onBack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        actions = {
            if (!state.isDetailView) {
                IconButton(
                    onClick = {
                        editingCustomer = null
                        showCustomerBottomSheet = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Nuevo cliente"
                    )
                }
            }
        }
    ) { modifier ->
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
            val isLoading =
                if (state.isDetailView) state.isLoadingLedger else state.isLoadingCustomers
            if (isLoading || state.isActionInProgress) {
                item(key = "loading-bar") {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }

            // =========================================================================
            // VISTA 1: LISTA DE CLIENTES
            // =========================================================================
            if (!state.isDetailView) {
                state.customersError?.let { errorMsg ->
                    item(key = "customers-error") {
                        ErrorRetryBanner(
                            message = errorMsg,
                            onRetry = { viewModel.loadCustomers(forceRefresh = true) }
                        )
                    }
                }

                item(key = "summary-kpi") {
                    val summary = state.summary
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (summary.totalPendingToCollect > 0.0) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            }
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
                                    color = if (summary.debtorsCount > 0) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                ) {
                                    Text(
                                        text = "${summary.debtorsCount} con deuda",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (summary.debtorsCount > 0) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 4.dp
                                        )
                                    )
                                }
                            }
                            Text(
                                text = money(summary.totalPendingToCollect),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (summary.totalPendingToCollect > 0.0) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            Text(
                                text = "Monto acumulado de ventas a crédito en cuenta corriente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (summary.creditCustomersCount > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Saldos a favor (${summary.creditCustomersCount})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = money(summary.totalCreditBalance),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "search-bar") {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Buscar cliente") },
                        placeholder = { Text("Nombre, apellido, teléfono o ID...") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Buscar",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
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

                item(key = "filter-row") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val titleText = when (state.filter) {
                                CustomerLedgerFilter.ALL -> "Clientes (${state.displayedCustomers.size})"
                                CustomerLedgerFilter.DEBTORS -> "Deudores (${state.displayedCustomers.size})"
                                CustomerLedgerFilter.CREDIT -> "A favor (${state.displayedCustomers.size})"
                                CustomerLedgerFilter.INTERNAL -> "Internos (${state.displayedCustomers.size})"
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = {
                                    editingCustomer = null
                                    showCustomerBottomSheet = true
                                }
                            ) {
                                Icon(
                                    Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Nuevo cliente")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.filter == CustomerLedgerFilter.ALL,
                                onClick = { viewModel.setFilter(CustomerLedgerFilter.ALL) },
                                label = {
                                    Text("Todos", style = MaterialTheme.typography.labelMedium)
                                }
                            )
                            FilterChip(
                                selected = state.filter == CustomerLedgerFilter.DEBTORS,
                                onClick = { viewModel.setFilter(CustomerLedgerFilter.DEBTORS) },
                                label = {
                                    Text(
                                        "Deudores (${state.summary.debtorsCount})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            )
                            FilterChip(
                                selected = state.filter == CustomerLedgerFilter.CREDIT,
                                onClick = { viewModel.setFilter(CustomerLedgerFilter.CREDIT) },
                                label = {
                                    Text(
                                        "A favor (${state.summary.creditCustomersCount})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                            FilterChip(
                                selected = state.filter == CustomerLedgerFilter.INTERNAL,
                                onClick = { viewModel.setFilter(CustomerLedgerFilter.INTERNAL) },
                                label = {
                                    Text(
                                        "Internos (${state.summary.internalCustomersCount})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            )
                        }
                    }
                }

                if (!state.isLoadingCustomers && state.customersError == null && state.displayedCustomers.isEmpty()) {
                    item(key = "empty-customers") {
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
                                    when {
                                        state.searchQuery.isNotBlank() ->
                                            "No coinciden clientes con \"${state.searchQuery}\"."

                                        state.filter == CustomerLedgerFilter.DEBTORS ->
                                            "No hay clientes con saldo pendiente de cobro."

                                        state.filter == CustomerLedgerFilter.CREDIT ->
                                            "No hay clientes con saldo a favor."

                                        state.filter == CustomerLedgerFilter.INTERNAL ->
                                            "No hay perfiles de consumo interno registrados."

                                        else -> "No hay clientes registrados en el sistema."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = state.displayedCustomers,
                    key = { index, customer ->
                        val idPart = customer.id?.takeIf(String::isNotBlank) ?: "idx-$index"
                        "customer-$idPart-$index"
                    }
                ) { _, customer ->
                    CustomerListItemCard(
                        customer = customer,
                        onClick = { viewModel.selectCustomer(customer) },
                        onEdit = {
                            editingCustomer = customer
                            showCustomerBottomSheet = true
                        }
                    )
                }
            }

            // =========================================================================
            // VISTA 2: DETALLE DE CUENTA CORRIENTE
            // =========================================================================
            if (state.isDetailView) {
                item(key = "back-to-list") {
                    OutlinedButton(
                        onClick = { viewModel.backToCustomerList() },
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

                state.ledgerError?.let { errorMsg ->
                    item(key = "ledger-error") {
                        ErrorRetryBanner(
                            message = errorMsg,
                            onRetry = { viewModel.retryLedger() }
                        )
                    }
                }

                val activeCustomer = state.ledger?.customer ?: state.selectedCustomer
                activeCustomer?.let { customer ->
                    val ledger = state.ledger
                    val ordersCountLabel = ledger?.let {
                        formatPartialCount(it.orders.size, it.hasMoreOrders)
                    } ?: "0"
                    val txCountLabel = ledger?.let {
                        formatPartialCount(it.transactions.size, it.hasMoreTransactions)
                    } ?: "0"

                    item(key = "customer-balance-card") {
                        CustomerBalanceCard(
                            customer = customer,
                            ordersCountLabel = ordersCountLabel,
                            transactionsCountLabel = txCountLabel,
                            selectedTab = state.detailTab,
                            onSelectTab = viewModel::selectDetailTab,
                            onEdit = {
                                editingCustomer = customer
                                showCustomerBottomSheet = true
                            },
                            onShareBalance = {
                                viewModel.prepareBalanceShare()
                                shareBalanceActive = true
                            }
                        )
                    }

                    if (ledger != null) {
                        if (state.detailTab == CustomerDetailTab.ORDERS) {
                            item(key = "orders-header") {
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Órdenes a Crédito ($ordersCountLabel)",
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
                                item(key = "empty-orders") {
                                    OutlinedCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.outlinedCardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        )
                                    ) {
                                        Text(
                                            if (state.onlyPendingOrders) {
                                                "No hay órdenes pendientes de cobro para este cliente."
                                            } else {
                                                "No hay órdenes registradas para este cliente."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            }

                            itemsIndexed(
                                items = ledger.orders,
                                key = { index, order ->
                                    val idPart = order.docId.ifBlank { "id-${order.id}-$index" }
                                    "order-$idPart-$index"
                                }
                            ) { _, order ->
                                val orderTransactions =
                                    remember(order.docId, order.id, state.transactionsByOrderKey) {
                                        buildList {
                                            if (order.docId.isNotBlank()) {
                                                addAll(state.transactionsByOrderKey[order.docId].orEmpty())
                                            }
                                            if (order.id > 0) {
                                                val byNumeric =
                                                    state.transactionsByOrderKey[order.id.toString()].orEmpty()
                                                byNumeric.forEach { tx ->
                                                    if (none { it.id == tx.id }) add(tx)
                                                }
                                            }
                                        }
                                    }
                                ExpandableOrderLedgerCard(
                                    order = order,
                                    orderTransactions = orderTransactions,
                                    onManagePayment = { selectedOrderForPayment = it },
                                    onOpenDetail = { selectedOrderForDetail = it },
                                    onShareOrder = { selectedOrderForShare = it }
                                )
                            }

                            if (ledger.hasMoreOrders) {
                                item(key = "load-more-orders") {
                                    TextButton(
                                        onClick = { viewModel.loadMoreOrders() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Cargar más órdenes")
                                    }
                                }
                            }
                        }

                        if (state.detailTab == CustomerDetailTab.MOVEMENTS) {
                            item(key = "movements-header") {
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
                                        "$txCountLabel movimiento(s)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (ledger.transactions.isEmpty()) {
                                item(key = "empty-transactions") {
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

                            itemsIndexed(
                                items = ledger.transactions,
                                key = { index, tx ->
                                    val idPart = tx.id.ifBlank { "idx-$index" }
                                    "transaction-$idPart-$index"
                                }
                            ) { _, transaction ->
                                CleanTransactionLedgerCard(transaction)
                            }

                            if (ledger.hasMoreTransactions) {
                                item(key = "load-more-transactions") {
                                    TextButton(
                                        onClick = { viewModel.loadMoreTransactions() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Cargar más movimientos")
                                    }
                                }
                            }
                        }
                    }
                }

                if (!state.isLoadingLedger && state.selectedCustomer == null) {
                    item(key = "empty-selection") {
                        EmptyCustomerSelectionState()
                    }
                }
            }
        }
    }

    if (showCustomerBottomSheet) {
        CustomerBottomSheet(
            customer = editingCustomer,
            isSubmitting = state.isActionInProgress,
            onDismiss = {
                if (!state.isActionInProgress) {
                    showCustomerBottomSheet = false
                    editingCustomer = null
                }
            },
            onSave = { profile ->
                val targetId = editingCustomer?.id?.trim()
                if (targetId.isNullOrEmpty()) {
                    viewModel.createCustomer(profile)
                } else {
                    viewModel.updateCustomerProfile(targetId, profile)
                }
            }
        )
    }

    if (selectedOrderForPayment != null) {
        ModalBottomSheet(
            onDismissRequest = {
                if (!state.isActionInProgress) {
                    selectedOrderForPayment = null
                }
            }
        ) {
            UpdatePayedValueBottomSheet(
                order = selectedOrderForPayment!!,
                isSubmitting = state.isActionInProgress,
                accounts = state.treasuryAccounts,
                updateOrder = { amountPaid, paymentMethods, discountAmount ->
                    viewModel.registerOrderPayment(
                        order = selectedOrderForPayment!!,
                        amountPaid = amountPaid,
                        paymentMethods = paymentMethods,
                        discountAmount = discountAmount
                    )
                }
            )
        }
    }

    if (selectedOrderForDetail != null) {
        val freshOrder = state.ledger?.orders
            ?.find { it.docId == selectedOrderForDetail!!.docId }
            ?: selectedOrderForDetail!!
        ModalBottomSheet(
            onDismissRequest = {
                if (!state.isActionInProgress) {
                    selectedOrderForDetail = null
                }
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            OrderDetailBottomSheet(
                order = freshOrder,
                treasuryAccounts = state.treasuryAccounts,
                busy = state.isActionInProgress,
                onUpdateDelivery = { quantities ->
                    viewModel.updateOrderDelivery(freshOrder, quantities)
                },
                onCancelOrder = { reason, returnStock, depositDisposition ->
                    viewModel.cancelOrder(freshOrder, reason, returnStock, depositDisposition) {
                        selectedOrderForDetail = null
                    }
                },
                onEditInPos = { depositDisposition ->
                    viewModel.editOrderInPos(freshOrder, depositDisposition) { ord, customer ->
                        selectedOrderForDetail = null
                        onEditOrderInPos(ord, customer)
                    }
                },
                onCreateCreditNote = { amount, reason, returnStock, returnedItems, disposition, accountId, reopenPayment ->
                    viewModel.createOrderCreditNote(
                        order = freshOrder,
                        amount = amount,
                        reason = reason,
                        returnStock = returnStock,
                        returnedItems = returnedItems,
                        refundDisposition = disposition,
                        refundAccountId = accountId,
                        reopenPayment = reopenPayment
                    )
                },
                onReopenCreditNotePayment = { creditNoteId ->
                    viewModel.reopenCreditNotePayment(freshOrder, creditNoteId)
                }
            )
        }
    }

    val activeShareCustomer = state.ledger?.customer ?: state.selectedCustomer
    if (activeShareCustomer != null && (shareBalanceActive || selectedOrderForShare != null)) {
        CustomerShareBottomSheet(
            customer = activeShareCustomer,
            order = selectedOrderForShare,
            pendingOrders = state.shareBalanceOrders,
            hasMorePendingOrders = state.shareBalanceHasMore,
            isLoadingPendingOrders = shareBalanceActive && state.isLoadingShareBalance,
            warning = if (shareBalanceActive) state.shareBalanceWarning else null,
            onDismiss = {
                shareBalanceActive = false
                selectedOrderForShare = null
            },
            onCopied = {
                scope.launch {
                    snackbarHostState.showSnackbar("Mensaje copiado al portapapeles")
                }
            }
        )
    }
}

@Composable
private fun ErrorRetryBanner(
    message: String,
    onRetry: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onRetry) {
                Text(
                    text = "Reintentar",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun CustomerListItemCard(
    customer: Customer,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val status = getCustomerBalanceStatus(customer.currentBalance)
    val badgeContainer = when (status) {
        CustomerBalanceStatus.DEBTOR -> MaterialTheme.colorScheme.errorContainer
        CustomerBalanceStatus.CREDIT -> MaterialTheme.colorScheme.secondaryContainer
        CustomerBalanceStatus.SETTLED -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeContent = when (status) {
        CustomerBalanceStatus.DEBTOR -> MaterialTheme.colorScheme.onErrorContainer
        CustomerBalanceStatus.CREDIT -> MaterialTheme.colorScheme.onSecondaryContainer
        CustomerBalanceStatus.SETTLED -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val amountColor = when (status) {
        CustomerBalanceStatus.DEBTOR -> MaterialTheme.colorScheme.error
        CustomerBalanceStatus.CREDIT -> MaterialTheme.colorScheme.secondary
        CustomerBalanceStatus.SETTLED -> MaterialTheme.colorScheme.primary
    }
    val balanceLabel = when (status) {
        CustomerBalanceStatus.DEBTOR -> "Saldo Pendiente"
        CustomerBalanceStatus.CREDIT -> "Saldo a Favor"
        CustomerBalanceStatus.SETTLED -> "Saldo"
    }
    val statusText = when (status) {
        CustomerBalanceStatus.DEBTOR -> "PENDIENTE"
        CustomerBalanceStatus.CREDIT -> "A FAVOR"
        CustomerBalanceStatus.SETTLED -> "AL DÍA"
    }
    val displayAmount = when (status) {
        CustomerBalanceStatus.CREDIT -> money(abs(customer.currentBalance))
        CustomerBalanceStatus.SETTLED -> money(0.0)
        CustomerBalanceStatus.DEBTOR -> money(customer.currentBalance)
    }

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
                            .background(color = badgeContainer, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = customerInitials(customer),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeContent
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = customerFullName(customer),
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
                        contentDescription = "Editar ${customerFullName(customer)}",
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
                        text = balanceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = displayAmount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = amountColor
                    )
                }

                Surface(shape = CircleShape, color = badgeContainer) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeContent,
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
    ordersCountLabel: String,
    transactionsCountLabel: String,
    selectedTab: CustomerDetailTab,
    onSelectTab: (CustomerDetailTab) -> Unit,
    onEdit: () -> Unit,
    onShareBalance: () -> Unit
) {
    val status = getCustomerBalanceStatus(customer.currentBalance)
    val containerColor = when (status) {
        CustomerBalanceStatus.DEBTOR -> MaterialTheme.colorScheme.errorContainer
        CustomerBalanceStatus.CREDIT -> MaterialTheme.colorScheme.secondaryContainer
        CustomerBalanceStatus.SETTLED -> MaterialTheme.colorScheme.primaryContainer
    }
    val onContainerColor = when (status) {
        CustomerBalanceStatus.DEBTOR -> MaterialTheme.colorScheme.onErrorContainer
        CustomerBalanceStatus.CREDIT -> MaterialTheme.colorScheme.onSecondaryContainer
        CustomerBalanceStatus.SETTLED -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val accentColor = when (status) {
        CustomerBalanceStatus.DEBTOR -> MaterialTheme.colorScheme.error
        CustomerBalanceStatus.CREDIT -> MaterialTheme.colorScheme.secondary
        CustomerBalanceStatus.SETTLED -> MaterialTheme.colorScheme.primary
    }
    val onAccentColor = when (status) {
        CustomerBalanceStatus.DEBTOR -> MaterialTheme.colorScheme.onError
        CustomerBalanceStatus.CREDIT -> MaterialTheme.colorScheme.onSecondary
        CustomerBalanceStatus.SETTLED -> MaterialTheme.colorScheme.onPrimary
    }
    val statusText = when (status) {
        CustomerBalanceStatus.DEBTOR -> "PENDIENTE"
        CustomerBalanceStatus.CREDIT -> "A FAVOR"
        CustomerBalanceStatus.SETTLED -> "AL DÍA"
    }
    val balanceLabel = when (status) {
        CustomerBalanceStatus.DEBTOR -> "Saldo a cobrar"
        CustomerBalanceStatus.CREDIT -> "Saldo a favor del cliente"
        CustomerBalanceStatus.SETTLED -> "Saldo actual"
    }
    val displayAmount = when (status) {
        CustomerBalanceStatus.CREDIT -> money(abs(customer.currentBalance))
        CustomerBalanceStatus.SETTLED -> money(0.0)
        CustomerBalanceStatus.DEBTOR -> money(customer.currentBalance)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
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
                            .background(color = accentColor, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = customerInitials(customer),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = onAccentColor
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = customerFullName(customer),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = onContainerColor
                        )
                        if (customer.phone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = onContainerColor.copy(alpha = 0.7f)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = customer.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = onContainerColor.copy(alpha = 0.8f)
                                )
                            }
                        }
                        if (customer.address.isNotBlank()) {
                            Text(
                                text = customer.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = onContainerColor.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = accentColor) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = onAccentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar ${customerFullName(customer)}",
                            tint = onContainerColor
                        )
                    }
                }
            }

            HorizontalDivider(color = onContainerColor.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = balanceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = onContainerColor.copy(alpha = 0.8f)
                    )
                    Text(
                        text = displayAmount,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                }

                OutlinedButton(
                    onClick = onShareBalance,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Compartir", fontWeight = FontWeight.Bold)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == CustomerDetailTab.ORDERS,
                    onClick = { onSelectTab(CustomerDetailTab.ORDERS) },
                    label = { Text("Órdenes: $ordersCountLabel", fontWeight = FontWeight.Bold) },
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
                            "Movimientos: $transactionsCountLabel",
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
    orderTransactions: List<CustomerLedgerTransaction>,
    onManagePayment: (OrderModel) -> Unit,
    onOpenDetail: (OrderModel) -> Unit,
    onShareOrder: (OrderModel) -> Unit
) {
    val isCancelled = order.status == OrderStatus.CANCELLED
    val pending = if (isCancelled) 0.0 else (order.total - order.payed).coerceAtLeast(0.0)
    var isExpanded by remember(order.docId) { mutableStateOf(false) }

    val manualDiscount =
        order.discount.takeIf { it > 0 } ?: order.pricing?.manualDiscount?.takeIf { it > 0 } ?: 0.0
    val promoDiscount = (order.promotionDiscount ?: 0.0).takeIf { it > 0 }
        ?: order.pricing?.promotionDiscount?.takeIf { it > 0 } ?: 0.0
    val volumeDiscount = (order.pricing?.volumeDiscount ?: 0.0).takeIf { it > 0 } ?: 0.0
    val customerDiscount =
        (order.pricing?.customerDiscount ?: order.customerDiscount ?: 0.0).takeIf { it > 0 } ?: 0.0
    val totalDiscount = manualDiscount + promoDiscount + volumeDiscount + customerDiscount
    val grossSubtotal = order.pricing?.grossSubtotal ?: (order.total + totalDiscount)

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
                            isCancelled -> MaterialTheme.colorScheme.surfaceVariant
                            pending <= 0.0 -> MaterialTheme.colorScheme.primaryContainer
                            order.payed > 0.0 -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                    ) {
                        Text(
                            text = when {
                                isCancelled -> "ANULADA"
                                pending <= 0.0 -> "PAGADO"
                                order.payed > 0.0 -> "PARCIAL"
                                else -> "PENDIENTE"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isCancelled -> MaterialTheme.colorScheme.onSurfaceVariant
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

            if (!isCancelled && pending > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onShareOrder(order) },
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Compartir",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = { onManagePayment(order) },
                        modifier = Modifier.weight(1f),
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
            } else {
                OutlinedButton(
                    onClick = { onShareOrder(order) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Compartir comprobante",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedButton(
                onClick = { onOpenDetail(order) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = "Detalle / Gestionar orden",
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = tween(300)) + fadeIn(
                    animationSpec = tween(300)
                ),
                exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(
                    animationSpec = tween(300)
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
                                val presentation = getLedgerTransactionPresentation(tx)
                                val isCredit =
                                    presentation.direction == LedgerTransactionDirection.CREDIT
                                val cleanNote = tx.note.replace("#", "")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${presentation.label} - ${dateTime(tx.createdAt)}",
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
                                        text = money(presentation.primaryAmount),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCredit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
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
    val presentation = getLedgerTransactionPresentation(transaction)
    val isCredit = presentation.direction == LedgerTransactionDirection.CREDIT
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                if (isCredit) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.errorContainer,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCredit) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isCredit) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }

                    Text(
                        text = presentation.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCredit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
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
                        text = presentation.primaryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = money(presentation.primaryAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isCredit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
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

            if (presentation.debtLabel != null && presentation.debtAmount != null) {
                Text(
                    text = "${presentation.debtLabel}: ${money(presentation.debtAmount)}",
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
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (CustomerProfileUpdate) -> Unit
) {
    var name by remember(customer?.id) { mutableStateOf(customer?.name.orEmpty()) }
    var lastname by remember(customer?.id) { mutableStateOf(customer?.lastname.orEmpty()) }
    var phone by remember(customer?.id) { mutableStateOf(customer?.phone.orEmpty()) }
    var address by remember(customer?.id) { mutableStateOf(customer?.address.orEmpty()) }
    var pricingMode by remember(customer?.id) {
        mutableStateOf(CustomerPricingMode.normalize(customer?.pricingMode))
    }
    var discountInput by remember(customer?.id) {
        mutableStateOf(
            if ((customer?.discountPercent
                    ?: 0.0) > 0.0
            ) customer?.discountPercent.toString() else ""
        )
    }
    var stackWithPromotions by remember(customer?.id) {
        mutableStateOf(customer?.stackWithPromotions ?: false)
    }
    var stackWithVolumePrices by remember(customer?.id) {
        mutableStateOf(customer?.stackWithVolumePrices ?: false)
    }
    val isInternal = pricingMode == CustomerPricingMode.INTERNAL_COST
    val parsedDiscount = normalizeDiscountPercent(discountInput.replace(',', '.').toDoubleOrNull())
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
                enabled = !isSubmitting,
                label = { Text("Nombre *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            OutlinedTextField(
                value = lastname,
                onValueChange = { lastname = it },
                enabled = !isSubmitting,
                label = { Text("Apellido") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                enabled = !isSubmitting,
                label = { Text("Teléfono") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                enabled = !isSubmitting,
                label = { Text("Dirección (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )

            Text(
                text = "Perfil de precio",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = !isInternal,
                    enabled = !isSubmitting,
                    onClick = { pricingMode = CustomerPricingMode.STANDARD },
                    label = { Text("Cliente estándar") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = isInternal,
                    enabled = !isSubmitting,
                    onClick = { pricingMode = CustomerPricingMode.INTERNAL_COST },
                    label = { Text("Consumo interno") },
                    modifier = Modifier.weight(1f)
                )
            }

            if (isInternal) {
                Text(
                    text = "Se factura al costo exacto sin redondeo ni promociones y se excluye de ventas/ganancias.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                OutlinedTextField(
                    value = discountInput,
                    onValueChange = { discountInput = it },
                    enabled = !isSubmitting,
                    label = { Text("Descuento fijo % (piso: costo)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                )
                if (parsedDiscount > 0.0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = stackWithPromotions,
                            enabled = !isSubmitting,
                            onClick = { stackWithPromotions = !stackWithPromotions },
                            label = { Text("Acum. promos") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = stackWithVolumePrices,
                            enabled = !isSubmitting,
                            onClick = { stackWithVolumePrices = !stackWithVolumePrices },
                            label = { Text("Acum. volumen") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                TextButton(enabled = !isSubmitting, onClick = onDismiss) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = !isSubmitting && name.isNotBlank(),
                    onClick = {
                        onSave(
                            CustomerProfileUpdate(
                                name = name.trim(),
                                lastname = lastname.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                pricingMode = pricingMode,
                                discountPercent = if (isInternal) 0.0 else parsedDiscount,
                                stackWithPromotions = if (isInternal) false else stackWithPromotions,
                                stackWithVolumePrices = if (isInternal) false else stackWithVolumePrices
                            )
                        )
                    },
                    shape = MaterialTheme.shapes.large
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Guardar")
                    }
                }
            }
        }
    }
}
