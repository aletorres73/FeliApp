package com.feliapp.ui.screens.orders.ordersPendings

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.feliapp.domain.model.order.OrderBottomSheet
import com.feliapp.domain.model.order.OrderFilter
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderPayStatusText
import com.feliapp.ui.screens.common.LoadingIndicator
import com.feliapp.ui.viewmodel.OrderPendingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderPendingScreen(
    vm: OrderPendingViewModel = hiltViewModel(),
    onBackPressed: () -> Unit = {}
) {

    val state by vm.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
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
                title = { Text("FeliApp - Ventas") },
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "back"
                        )
                    }
                }
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { padding ->

        bottomSheet?.let { sheet ->
            val sheetState = rememberModalBottomSheetState()

            ModalBottomSheet(
                onDismissRequest = { bottomSheet = null },
                sheetState = sheetState
            ) {
                when (sheet) {
                    is OrderBottomSheet.PayStatus -> {
                        UpdatePayStateBottomSheet(
                            order = sheet.order,
                            onStatusChange = { state ->
                                if (state == OrderPayStatus.PAID)
                                    bottomSheet =
                                        OrderBottomSheet.UpdatePayedValue(sheet.order, state)
                            }
                        )
                    }

                    is OrderBottomSheet.Details -> {
                        OrderDetailBottomSheet(
                            order = sheet.order,
                        )
                    }

                    is OrderBottomSheet.UpdatePayedValue -> {
                        UpdatePayedValueBottomSheet(sheet.order) { payed ->
                            vm.updateOrder(
                                order = sheet.order,
                                payed = payed,
                                status = sheet.status
                            )
                            Log.i("FeliAppOnly", "OrderPendingScreen --- payed: $payed")
                            bottomSheet = null
                        }
                    }
                }

            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var payStatusSelected by remember { mutableStateOf(false) }
                Icon(
                    imageVector = Icons.Default.FilterAlt,
                    contentDescription = "pay status filter"
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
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

            LazyColumn(
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                itemsIndexed(state.orders) { index, order ->
                    OrderPendingItem(
                        order = order,
                        client = vm.getCustomerName(order.client ?: "0"),
                        onClickChip = {
                            bottomSheet = OrderBottomSheet.PayStatus(order)
                            Log.i(
                                "FeliAppOnly",
                                "OrderPendingScreen --- order selected: ${order.id}"
                            )
                        },
                        onClickCard = {
                            bottomSheet = OrderBottomSheet.Details(order)
                        }
                    )
                    if (index == state.orders.size - 1 && state.hasMore) {
                        vm.loadMore()
                    }
                }
            }
            LoadingIndicator(
                enabled = state.loading,
            )
        }
    }
}
