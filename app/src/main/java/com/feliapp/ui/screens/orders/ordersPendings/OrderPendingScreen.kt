package com.feliapp.ui.screens.orders.ordersPendings

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.feliapp.domain.model.order.OrderModel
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
//    var selectedOrder by remember { mutableStateOf<OrderModel?>(null) }
    var bottomSheet by remember { mutableStateOf<OrderBottomSheet?>(null) }

    BackHandler {
        onBackPressed()
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackBarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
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
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "back"
                        )
                    }
                }
            )
        },
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { padding ->

        /*selectedOrder?.let { order ->
            UpdatePayStateBottomSheet(
                order = order,
                onDismiss = { selectedOrder = null },
                onStatusChange = {
//                    vm.updatePayStatus(order, it)
                    selectedOrder = null
                }
            )
        }*/
        bottomSheet?.let { sheet ->
            when (sheet) {
                is OrderBottomSheet.PayStatus -> {
                    UpdatePayStateBottomSheet(
                        order = sheet.order,
                        onDismiss = { bottomSheet = null },
                        onStatusChange = { state ->
                            vm.updatePayState(state, sheet.order.id)
                            bottomSheet = null
                        }
                    )
                }

                is OrderBottomSheet.Details -> {
                    OrderDetailBottomSheet(
                        order = sheet.order,
                        onDismiss = { bottomSheet = null },
                    )
                }
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            LazyColumn(
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(state.orders) { index, order ->
                    OrderPendingItem(
                        order = order,
                        onClickChip = {
                            bottomSheet = OrderBottomSheet.PayStatus(order)
                            Log.i("OrderPendingScreen", "order selected: ${order.id}")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatePayStateBottomSheet(
    order: OrderModel,
    onStatusChange: (OrderPayStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cambiar estado",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "Orden #${order.id}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            OrderPayStatus.entries.forEach { status ->

                val label = when (status) {
                    OrderPayStatus.PENDING -> OrderPayStatusText.PayPending
                    OrderPayStatus.PAID -> OrderPayStatusText.Paid
                }

                val selected = status == order.payStatus

                ElevatedCard(
                    onClick = {
                        if (!selected) {
                            onStatusChange(status)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (selected)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label.text)

                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.size(20.dp))
        }
    }
}