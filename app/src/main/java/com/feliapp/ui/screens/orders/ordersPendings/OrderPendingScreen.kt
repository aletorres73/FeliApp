package com.feliapp.ui.screens.orders.ordersPendings

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderBottomSheet
import com.feliapp.domain.model.order.OrderFilter
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.ui.screens.common.LoadingIndicator
import com.feliapp.ui.screens.finance.money
import com.feliapp.ui.viewmodel.OrderPendingViewModel
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderPendingScreen(
    vm: OrderPendingViewModel = hiltViewModel(),
    onBackPressed: () -> Unit = {},
    onNavigateToLedger: () -> Unit = {},
    onEditOrderInPos: (OrderModel, Customer) -> Unit = { _, _ -> },
    onBottomBarVisibilityChange: (Boolean) -> Unit = {}
) {
    val state by vm.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -5f) {
                    onBottomBarVisibilityChange(false)
                } else if (available.y > 5f) {
                    onBottomBarVisibilityChange(true)
                }
                return Offset.Zero
            }
        }
    }
    val snackBarHostState = remember { SnackbarHostState() }
    var bottomSheet by remember { mutableStateOf<OrderBottomSheet?>(null) }

    BackHandler {
        onBackPressed()
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackBarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            vm.cleanMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackBarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pedidos y Ventas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .nestedScroll(nestedScrollConnection)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { padding ->

        OrderBottomSheetHandler(
            currentSheet = bottomSheet,
            onDismiss = { bottomSheet = null },
            onEditOrderInPos = onEditOrderInPos,
            vm = vm
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {

            LoadingIndicator(
                enabled = state.loading
            )

            // Consolidated Horizontal Filter Bar
            ConsolidatedFilterBar(
                state = state,
                vm = vm,
                onOpenCustomerSelector = {
                    bottomSheet = OrderBottomSheet.CustomerSelector(state.customerList)
                },
                onOpenDatePicker = { bottomSheet = OrderBottomSheet.DatePicker }
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp
            )

            OrderList(
                state,
                vm,
                onClick = { bottomSheet = it }
            )
        }
    }
}

@Composable
fun ConsolidatedFilterBar(
    state: OrderPendingViewModel.UiState,
    vm: OrderPendingViewModel,
    onOpenCustomerSelector: () -> Unit,
    onOpenDatePicker: () -> Unit
) {
    val customerSelected = state.customerSelected
    val selectedDate = state.selectedDate
    val currentPayStatus = state.config.payStatus

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pay Status Chips
        InputChip(
            selected = currentPayStatus == OrderPayStatus.PAID,
            onClick = { vm.updateOrderFilter(OrderFilter.PayStatusPayed) },
            label = { Text("Cobrados", style = MaterialTheme.typography.labelMedium) }
        )

        InputChip(
            selected = currentPayStatus == OrderPayStatus.PENDING,
            onClick = { vm.updateOrderFilter(OrderFilter.PayStatusPending) },
            label = { Text("Pendientes", style = MaterialTheme.typography.labelMedium) }
        )

        InputChip(
            selected = state.onlyPendingDelivery,
            onClick = { vm.togglePendingDeliveryFilter() },
            label = { Text("Pend. retiro", style = MaterialTheme.typography.labelMedium) }
        )

        // Customer Chip
        if (customerSelected != null) {
            val name = listOf(customerSelected.name, customerSelected.lastname)
                .filter(String::isNotBlank).joinToString(" ")
            InputChip(
                selected = true,
                onClick = onOpenCustomerSelector,
                label = {
                    Text(
                        text = if (name.length > 15) name.take(12) + "..." else name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpiar cliente",
                        modifier = Modifier
                            .clickable { vm.clearConfig(customer = true) }
                            .padding(2.dp)
                    )
                }
            )
        } else {
            InputChip(
                selected = false,
                onClick = onOpenCustomerSelector,
                label = { Text("Cliente", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )
        }

        // Date Chip
        if (selectedDate != null) {
            InputChip(
                selected = true,
                onClick = onOpenDatePicker,
                label = {
                    Text(
                        text = selectedDate,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpiar fecha",
                        modifier = Modifier
                            .clickable { vm.clearConfig(date = true) }
                            .padding(2.dp)
                    )
                }
            )
        } else {
            InputChip(
                selected = false,
                onClick = onOpenDatePicker,
                label = { Text("Fecha", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )
        }
    }
}



@Composable
private fun OrderList(
    state: OrderPendingViewModel.UiState,
    vm: OrderPendingViewModel,
    onClick: (OrderBottomSheet) -> Unit
) {
    val visibleOrders = remember(state.orders, state.onlyPendingDelivery) {
        if (state.onlyPendingDelivery) {
            state.orders.filter {
                it.status != com.feliapp.domain.model.order.OrderStatus.CANCELLED &&
                        it.deliveryStatus == "PENDING"
            }
        } else {
            state.orders
        }
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(visibleOrders) { index, order ->
            OrderPendingItem(
                order = order,
                client = vm.getCustomerName(order.client ?: "0"),
                onClickChip = {
                    Log.i("FeliAppOnly", "OrderPendingScreen --- order selected: ${order.id}")
                },
                onClickCard = { onClick(OrderBottomSheet.Details(order)) }
            )
            if (index == visibleOrders.size - 1 && state.hasMore) {
                vm.loadMore()
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun OrderBottomSheetHandler(
    currentSheet: OrderBottomSheet?,
    onDismiss: () -> Unit,
    onEditOrderInPos: (OrderModel, Customer) -> Unit,
    vm: OrderPendingViewModel
) {
    val sheet = currentSheet ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uiState by vm.state.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        when (sheet) {
            is OrderBottomSheet.Details -> {
                val freshOrder =
                    uiState.orders.find { it.docId == sheet.order.docId } ?: sheet.order
                OrderDetailBottomSheet(
                    order = freshOrder,
                    treasuryAccounts = uiState.treasuryAccounts,
                    busy = uiState.isActionInProgress,
                    onUpdateDelivery = { quantities ->
                        vm.updateOrderDelivery(freshOrder, quantities)
                    },
                    onCancelOrder = { reason, returnStock, depositDisposition ->
                        vm.cancelOrder(freshOrder, reason, returnStock, depositDisposition) {
                            onDismiss()
                        }
                    },
                    onEditInPos = { depositDisposition ->
                        vm.editOrderInPos(freshOrder, depositDisposition) { ord, customer ->
                            onDismiss()
                            onEditOrderInPos(ord, customer)
                        }
                    },
                    onCreateCreditNote = { amount, reason, returnStock, returnedItems, disposition, accountId, reopenPayment ->
                        vm.createOrderCreditNote(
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
                        vm.reopenCreditNotePayment(freshOrder, creditNoteId)
                    }
                )
            }

            is OrderBottomSheet.UpdatePayedValue -> {
                // Removido intencionalmente: Los pagos solo se gestionan en CustomerLedgerScreen
                onDismiss()
            }

            is OrderBottomSheet.CustomerSelector -> {
                CustomerListSelector(
                    customers = sheet.customerList,
                    onCustomerSelected = { selected ->
                        vm.updateCustomerSelected(selected)
                        onDismiss()
                    },
                )
            }

            is OrderBottomSheet.DatePicker -> {
                val uiState by vm.state.collectAsState()
                val initialDateMillis = remember(uiState.config.dateRange) {
                    val deviceZone = TimeZone.getDefault()
                    uiState.config.dateRange?.first?.let { startLocalMillis ->
                        val calLocal = Calendar.getInstance(deviceZone)
                            .apply { timeInMillis = startLocalMillis }
                        val y = calLocal.get(Calendar.YEAR)
                        val m = calLocal.get(Calendar.MONTH)
                        val d = calLocal.get(Calendar.DAY_OF_MONTH)
                        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            clear()
                            set(y, m, d)
                        }.timeInMillis
                    } ?: run {
                        val calToday = Calendar.getInstance(deviceZone)
                        val y = calToday.get(Calendar.YEAR)
                        val m = calToday.get(Calendar.MONTH)
                        val d = calToday.get(Calendar.DAY_OF_MONTH)
                        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            clear()
                            set(y, m, d)
                        }.timeInMillis
                    }
                }
                val datePickerState = rememberDatePickerState(
                    initialSelectedDateMillis = initialDateMillis
                )
                val confirmEnabled =
                    remember { derivedStateOf { datePickerState.selectedDateMillis != null } }

                DatePickerDialog(
                    onDismissRequest = onDismiss,
                    confirmButton = {
                        TextButton(
                            onClick = {
                                datePickerState.selectedDateMillis?.let { vm.updateDateFilter(it) }
                                onDismiss()
                            },
                            enabled = confirmEnabled.value
                        ) { Text("Aceptar") }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }
        }
    }
}

@Composable
fun CustomerListSelector(
    customers: List<Customer>,
    onCustomerSelected: (Customer) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filteredCustomers = remember(customers, query) {
        customers.filter {
            it.name.contains(query, ignoreCase = true) || it.lastname.contains(
                query,
                ignoreCase = true
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp)
    ) {
        Text(
            "Seleccionar Cliente",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(16.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("Buscar cliente por nombre...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = null)
                    }
                }
            },
            singleLine = true
        )

        Spacer(Modifier.height(8.dp))

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item {
                ListItem(
                    headlineContent = {
                        Text(
                            "Consumidor Final",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingContent = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier.clickable { onCustomerSelected(AnonymousCustomer) }
                )
            }

            items(filteredCustomers) { customer ->
                val fullName =
                    listOf(customer.name, customer.lastname).filter(String::isNotBlank)
                        .joinToString(" ")
                val isDebtor = customer.currentBalance > 0

                ListItem(
                    headlineContent = {
                        Text(
                            fullName,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    supportingContent = {
                        Text(
                            if (isDebtor) "Saldo a cobrar: ${money(customer.currentBalance)}" else "Saldo al día: ${
                                money(
                                    customer.currentBalance
                                )
                            }",
                            color = if (isDebtor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingContent = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier.clickable { onCustomerSelected(customer) }
                )
            }
        }
    }
}
