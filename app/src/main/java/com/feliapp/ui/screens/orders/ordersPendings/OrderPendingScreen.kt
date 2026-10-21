package com.feliapp.ui.screens.orders.ordersPendings

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.People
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderBottomSheet
import com.feliapp.domain.model.order.OrderFilter
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderPayStatusText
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
    onNavigateToLedger: () -> Unit = {}
) {
    val state by vm.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val snackBarHostState = remember { SnackbarHostState() }
    var bottomSheet by remember { mutableStateOf<OrderBottomSheet?>(null) }
    val customerSelected = state.customerSelected
    val selectedDate = state.selectedDate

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
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToLedger) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = "Cuenta Corriente"
                        )
                    }
                }
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { padding ->

        OrderBottomSheetHandler(
            currentSheet = bottomSheet,
            onDismiss = { bottomSheet = null },
            onSheetChange = { bottomSheet = it },
            vm = vm
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {

            FilterPayStatusRow(vm)

            HorizontalDivider(Modifier.padding(horizontal = 12.dp))

            FilterClientRow(
                customerSelected,
                onClear = { vm.clearConfig(customer = true) },
                onClick = { bottomSheet = OrderBottomSheet.CustomerSelector(state.customerList) }
            )

            HorizontalDivider(Modifier.padding(horizontal = 12.dp))

            FilterTimeStampRow(
                selectedDate = selectedDate,
                onClick = { bottomSheet = OrderBottomSheet.DatePicker },
                onClear = { vm.clearConfig(date = true) },
            )

            OrderList(
                state,
                vm,
                onClick = { bottomSheet = it }
            )

            LoadingIndicator(
                enabled = state.loading,
            )
        }
    }
}

@Composable
fun FilterTimeStampRow(
    selectedDate: String?,
    onClear: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CalendarToday,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        TextButton(onClick = onClick) {
            Text(
                selectedDate ?: "Seleccionar fecha",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        IconButton(onClick = onClear) {
            Icon(Icons.Default.Clear, contentDescription = "limpiar filtro")
        }
    }
}

@Composable
fun FilterClientRow(
    customerSelected: Customer?,
    onClear: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = "cliente",
            tint = MaterialTheme.colorScheme.primary
        )
        if (customerSelected != null) {
            val name = listOf(
                customerSelected.name,
                customerSelected.lastname
            ).filter(String::isNotBlank).joinToString(" ")
            val balance = customerSelected.currentBalance
            val balanceText = if (balance > 0) " · Saldo: ${money(balance)}" else " · Saldo al día"
            val isDebtor = balance > 0

            TextButton(onClick = onClick) {
                Text(
                    text = name + balanceText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isDebtor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        } else {
            TextButton(onClick = onClick) {
                Text(
                    "Seleccionar cliente",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        IconButton(onClick = onClear) {
            Icon(Icons.Default.Clear, contentDescription = "limpiar cliente")
        }
    }
}

@Composable
private fun OrderList(
    state: OrderPendingViewModel.UiState,
    vm: OrderPendingViewModel,
    onClick: (OrderBottomSheet) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(state.orders) { index, order ->
            OrderPendingItem(
                order = order,
                client = vm.getCustomerName(order.client ?: "0"),
                onClickChip = {
                    onClick(OrderBottomSheet.PayStatus(order))
                    Log.i("FeliAppOnly", "OrderPendingScreen --- order selected: ${order.id}")
                },
                onClickCard = { onClick(OrderBottomSheet.Details(order)) }
            )
            if (index == state.orders.size - 1 && state.hasMore) {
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
    onSheetChange: (OrderBottomSheet?) -> Unit,
    vm: OrderPendingViewModel
) {
    val sheet = currentSheet ?: return
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        when (sheet) {
            is OrderBottomSheet.PayStatus -> {
                UpdatePayStateBottomSheet(
                    order = sheet.order,
                    onStatusChange = { state ->
                        if (state == OrderPayStatus.PAID)
                            onSheetChange(OrderBottomSheet.UpdatePayedValue(sheet.order, state))
                    }
                )
            }

            is OrderBottomSheet.Details -> {
                OrderDetailBottomSheet(
                    order = sheet.order,
                )
            }

            is OrderBottomSheet.UpdatePayedValue -> {
                UpdatePayedValueBottomSheet(sheet.order) { payed, paymentMethod ->
                    vm.updateOrder(
                        order = sheet.order,
                        amountPaid = payed,
                        paymentMethod = paymentMethod
                    )
                    onDismiss()
                }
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

@Composable
fun FilterPayStatusRow(vm: OrderPendingViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        var payStatusSelected by remember { mutableStateOf(false) }
        Icon(
            imageVector = Icons.Default.FilterAlt,
            contentDescription = "filtro pago",
            tint = MaterialTheme.colorScheme.primary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InputChip(
                selected = !payStatusSelected,
                onClick = {
                    payStatusSelected = !payStatusSelected
                    vm.updateOrderFilter(OrderFilter.PayStatusPayed)
                },
                label = { Text(OrderPayStatusText.Paid.text) }
            )
            InputChip(
                selected = payStatusSelected,
                onClick = {
                    payStatusSelected = !payStatusSelected
                    vm.updateOrderFilter(OrderFilter.PayStatusPending)
                },
                label = { Text(OrderPayStatusText.PayPending.text) }
            )
        }
    }
}
