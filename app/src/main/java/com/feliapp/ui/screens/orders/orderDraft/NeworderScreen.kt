package com.feliapp.ui.screens.orders.orderDraft

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feliapp.domain.model.customers.isAnonymous
import com.feliapp.domain.model.customers.resolveCustomerPricingPolicy
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.ui.screens.common.CurrentOrderBottomBar
import com.feliapp.ui.screens.common.CustomerListBottomSheet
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

    LaunchedEffect(state.message, state.overlay) {
        val msg = state.message
        if (msg != null && state.overlay == OrderViewModel.OrderOverlay.None) {
            snackBarState.showSnackbar(msg, duration = SnackbarDuration.Short)
            vm.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackBarState) },
        topBar = {
            TopAppBar(
                title = { Text("Feli App - Nuevo pedido", fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackHandler) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = vm::openQuickPromotions) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = "Promociones rápidas"
                        )
                    }
                    IconButton(onClick = vm::onDeleteOrder) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                // Compact row for Comments & Manual Discount
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.draft.comments ?: "",
                        onValueChange = { vm.onCommentChange(it) },
                        modifier = Modifier.weight(0.6f),
                        placeholder = { Text("Comentario...", fontSize = 13.sp) },
                        singleLine = true,
                        maxLines = 1
                    )

                    OutlinedTextField(
                        value = state.manualDiscountInput
                            ?: if (state.draft.discount == 0.0) "" else state.draft.discount.toString(),
                        onValueChange = vm::onManualDiscountChange,
                        modifier = Modifier.weight(0.4f),
                        placeholder = { Text("Desc. ($)", fontSize = 13.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "DELIVERED" to "Entregar ahora",
                        "PENDING" to "Pendiente de retiro"
                    ).forEach { (statusValue, label) ->
                        FilterChip(
                            modifier = Modifier.weight(1f),
                            selected = state.deliveryStatus == statusValue,
                            onClick = { vm.setDeliveryStatus(statusValue) },
                            label = { Text(label) }
                        )
                    }
                }

                CurrentOrderBottomBar(
                    enable = state.draft.items.isNotEmpty() && state.pricingReady,
                    confirmTextButton = "Cobrar",
                    onStockScreen = false,
                    orderDraft = state.draft,
                    allowPending = !state.onCustomerSelected.isAnonymous(),
                    onConfirm = { orderStatus -> vm.onConfirmOrder(orderStatus) }
                )
            }
        },
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val activePolicy = resolveCustomerPricingPolicy(
                customer = state.onCustomerSelected,
                pricingModeOverride = state.draft.pricingModeOverride,
                stackWithPromotionsOverride = state.draft.stackWithPromotionsOverride,
                stackWithVolumePricesOverride = state.draft.stackWithVolumePricesOverride
            )
            CustomerSelector(
                selectedCustomer = state.onCustomerSelected,
                pricingPolicy = activePolicy,
                onToggleInternalConsumption = { vm.toggleInternalConsumption() },
                onStackWithPromotionsChange = { vm.onStackingOverrideChange(stackWithPromotions = it) },
                onStackWithVolumePricesChange = { vm.onStackingOverrideChange(stackWithVolumePrices = it) },
                onSelectClick = { vm.openCustomerBottomSheet() }
            )
            state.pricingError?.let { error ->
                Text(
                    error,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
            // Encabezado
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Text("Artículo", modifier = Modifier.weight(0.45f))
                Text("Cant.", modifier = Modifier.weight(0.15f))
                Text("P.U", modifier = Modifier.weight(0.2f))
                Text("Total", modifier = Modifier.weight(0.2f))
            }

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(
                    state.draft.items,
                    key = { "${it.productId}:${it.promotionId.orEmpty()}:${it.quantity}:${it.subtotal}" }) { item ->
                    SwappableOrderItemRow(
                        item = item,
                        onSwipeRight = { vm.removeProduct(item.productId) }
                    )
                }
            }
        }
    }

    when (val overlay = state.overlay) {
        is OrderViewModel.OrderOverlay.BackToStock -> {
            LaunchedEffect(Unit) {
                scope.launch {
                    if (state.message != null)
                        snackBarState.showSnackbar(
                            state.message!!,
                            duration = SnackbarDuration.Short
                        )
                    vm.clearOverlay()
                    onBackHandler()
                }
            }
        }

        is OrderViewModel.OrderOverlay.ConfirmDelete -> {
            AlertDialog(
                onDismissRequest = vm::clearOverlay,
                confirmButton = {
                    Button(onClick = {
                        vm.clearOrder()
                        onBackHandler()
                    }) { Text("Eliminar") }
                },
                dismissButton = {
                    Button(onClick = vm::clearOverlay) { Text("Cancelar") }
                },
                title = { Text("¿Eliminar el pedido?") },
                text = { Text("Se borrará el pedido completo.") }
            )

        }

        is OrderViewModel.OrderOverlay.Error -> {
            LaunchedEffect(Unit) {
                scope.launch {
                    if (state.message != null)
                        snackBarState.showSnackbar(
                            state.message!!,
                            duration = SnackbarDuration.Short
                        )
                    vm.clearOverlay()
                }
            }
        }

        is OrderViewModel.OrderOverlay.None -> {}

        is OrderViewModel.OrderOverlay.ConfirmOrder -> {
            if (overlay.payStatus == OrderPayStatus.PENDING)
                vm.commitOrder(overlay.payStatus)

            if (overlay.payStatus == OrderPayStatus.PAID) {
                AddPayedBottomSheet(
                    overlay = overlay,
                    clearOverlay = vm::clearOverlay,
                    accounts = state.treasuryAccounts,
                    deliveryStatus = state.deliveryStatus,
                    onDeliveryStatusChange = vm::setDeliveryStatus
                ) { status, payed, paymentMethod ->
                    Log.i("FeliAppOnly", "NewOrderScreen --- status: $status, payed: $payed")
                    vm.commitOrder(
                        payStatus = status,
                        payed = payed,
                        paymentMethod = paymentMethod
                    )
                }
            }
        }

        is OrderViewModel.OrderOverlay.SelectCustomer -> {
            CustomerListBottomSheet(
                customers = state.customersList,
                onCustomerSelected = { vm.onCustomerSelected(it) },
                onDismiss = vm::clearOverlay,
                onAddNewCustomer = { vm.openNewCustomerDialog() }
            )
        }

        is OrderViewModel.OrderOverlay.CreateCustomer -> {
            NewCustomerDialog(
                onDismiss = { vm.clearOverlay() },
                onConfirm = { profile ->
                    vm.saveCustomer(
                        name = profile.name,
                        lastname = profile.lastname,
                        phone = profile.phone,
                        address = profile.address,
                        pricingMode = profile.pricingMode,
                        discountPercent = profile.discountPercent,
                        stackWithPromotions = profile.stackWithPromotions,
                        stackWithVolumePrices = profile.stackWithVolumePrices
                    )
                    vm.clearOverlay()
                }
            )
        }

        is OrderViewModel.OrderOverlay.QuickPromotions -> {
            QuickPromotionsBottomSheet(
                promotions = state.promotions,
                products = state.products,
                cartItems = state.draft.items,
                onDismiss = vm::clearOverlay,
                onApplyPromotion = { promo, selectedGroups ->
                    vm.applyPromotionToDraft(promo, selectedGroups)
                },
                onSaveQuickPromotion = { promo, applyToDraft, imported ->
                    vm.saveQuickPromotion(promo, applyToDraft, imported)
                }
            )
        }
    }
}

