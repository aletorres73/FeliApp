package com.feliapp.ui.screens.orders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feliapp.domain.entities.OrderStatus
import com.feliapp.domain.entities.toFloatSafe
import com.feliapp.ui.screens.common.CurrentOrderBottomBar
import com.feliapp.ui.viewmodel.OrderViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewOrderScreen(
    vm: OrderViewModel,
    onBackHandler: () -> Unit,
) {
    BackHandler {
        onBackHandler()
    }
    val state by vm.state.collectAsState()
    val snackBarState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackBarState) },
        topBar = {
            TopAppBar(
                title = { Text("Feli App - Nuevo pedido", fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackHandler) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = vm::onDeleteOrder) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            )
        },
        bottomBar = {
            CurrentOrderBottomBar(
                confirmTextButton = "Cobrar",
                onStockScreen = false,
                orderDraft = state.draft,
                onConfirm = { orderStatus -> vm.onConfirmOrder(orderStatus) }
            )
        },
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Encabezado
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Artículo", modifier = Modifier.weight(0.4f))
                Text("Cant.", modifier = Modifier.weight(0.2f))
                Text("P.U", modifier = Modifier.weight(0.2f))
                Text("Total", modifier = Modifier.weight(0.2f))
            }

            Divider()

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.draft.items, key = { it.productId }) { item ->
                    SwappableOrderItemRow(
                        item = item,
                        onSwipeRight = { vm.removeProduct(item.productId) }
                    )
                }
            }
        }
    }

    when (val overlay = state.overlay) {
        OrderViewModel.OrderOverlay.BackToStock -> {
            LaunchedEffect(Unit) {
                scope.launch {
                    if (state.message != null)
                        snackBarState.showSnackbar(state.message!!)
                    vm.clearOverlay()
                    onBackHandler()
                }
            }
        }

        is OrderViewModel.OrderOverlay.ConfirmDelete -> {
            AlertDialog(
                onDismissRequest = vm::clearOverlay,
                confirmButton = {
                    Button(onClick = vm::clearOrder) { Text("Eliminar") }
                },
                dismissButton = {
                    Button(onClick = vm::clearOverlay) { Text("Cancelar") }
                },
                title = { Text("¿Eliminar el pedido?") },
                text = { Text("Se borrará el pedido completo.") }
            )

        }

        OrderViewModel.OrderOverlay.Error -> {
            LaunchedEffect(Unit) {
                scope.launch {
                    if (state.message != null)
                        snackBarState.showSnackbar(state.message!!)
                    vm.clearOverlay()
                    vm.clearMessage()
                }
            }
        }

        OrderViewModel.OrderOverlay.None -> {}
        is OrderViewModel.OrderOverlay.ConfirmOrder -> {
            if (overlay.status == OrderStatus.PENDING)
                vm.commitOrder(overlay.status)

            if (overlay.status == OrderStatus.CONFIRMED) {
                AddPayedBottomSheet(vm, overlay)
            }
        }

    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
private fun AddPayedBottomSheet(
    vm: OrderViewModel,
    overlay: OrderViewModel.OrderOverlay.ConfirmOrder
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val scopeModal = rememberCoroutineScope()
    ModalBottomSheet(
        modifier = Modifier.imeNestedScroll(),
        onDismissRequest = {
            scopeModal.launch {
                sheetState.hide()
                vm.clearOverlay()
            }
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            var payed by remember { mutableStateOf("") }
            val focusRequester = remember { FocusRequester() }

            Text("Agragar monto a pagar", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = payed,
                onValueChange = { newValue ->
                    if (newValue.isEmpty() || newValue.count { it == '.' } <= 1) {
                        payed = newValue
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                prefix = { Text("$") },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(
                    textAlign = TextAlign.Center,
                    fontSize = MaterialTheme.typography.headlineSmall.fontSize
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(Modifier.height(24.dp))

            FilledTonalButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = { vm.commitOrder(overlay.status, payed.toFloatSafe()) },
            ) {
                Text("Aceptar")
            }
        }
    }
}