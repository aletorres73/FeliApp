package com.feliapp.ui.screens.stock.products

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.entities.UpdateState
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.ProductAction
import com.feliapp.ui.navigation.NavOrder
import com.feliapp.ui.screens.common.CurrentOrderBottomBar
import com.feliapp.ui.screens.common.Fab
import com.feliapp.ui.screens.common.LoadingIndicator
import com.feliapp.ui.screens.stock.add.NewProductBottomSheet
import com.feliapp.ui.screens.stock.edit.EditProductBottomSheet
import com.feliapp.ui.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel = hiltViewModel(),
    addProduct: (Product, Float) -> Unit,
    isStockScreen: Boolean,
    draftIsNotEmpty: Boolean,
    orderDraft: OrderDraft,
    navigateTo: (Any) -> Unit
) {
    val state by vm.state.collectAsState()

    val snackBarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    // 🔥 Productos filtrados declarativamente
    val filteredProducts = remember(state.products, state.query) {
        val text = state.query.text.trim()

        if (text.isEmpty()) {
            state.products
        } else {
            state.products.filter {
                it.id.contains(text, true) ||
                        it.article.contains(text, true) ||
                        it.branch.contains(text, true) ||
                        it.price.toString().contains(text)
            }
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackBarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackBarHostState) },
        topBar = {
            SetHomeTopBar(
                state = state,
                vm = vm,
                scrollBehavior = scrollBehavior,
                onMenuIconClick = { nav -> navigateTo(nav) }
            )
        },
        bottomBar = {
            AnimatedVisibility(draftIsNotEmpty) {
                CurrentOrderBottomBar(
                    enable = orderDraft.items.isNotEmpty(),
                    confirmTextButton = "Ir al carrito ➡️",
                    onStockScreen = isStockScreen,
                    orderDraft = orderDraft,
                    navigateToOrderScreen = { navigateTo(NavOrder) }
                )
            }
        },
        floatingActionButton = { Fab(onClick = vm::openNewProduct) },
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { padding ->

        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
//                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = vm::openRestockReport,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.List,
                            contentDescription = "Reporte",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Reporte reposición",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredProducts) { product ->
                        ProductItem(
                            product = product,
                            onStockClick = { action ->
                                when (action) {
                                    ProductAction.Edit -> vm.openEdit(product)
                                    ProductAction.Delete -> vm.openDelete(product)
                                    ProductAction.AddToOrder -> vm.openAddToOrder(product)
                                }
                            }
                        )
                    }
                }
            }

            LoadingIndicator(
                enabled = state.loading,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }

    // ----- overlays -----

    when (val overlay = state.overlay) {

        is HomeViewModel.HomeOverlay.None -> Unit

        is HomeViewModel.HomeOverlay.RestockReport -> {
            RestockReportBottomSheet(
                items = overlay.items,
                onDismiss = vm::closeOverlay,
                onGoToProduct = { product ->
                    vm.closeOverlay()
                    vm.openEdit(product)
                },
            )
        }

        is HomeViewModel.HomeOverlay.NewProduct -> {
            NewProductBottomSheet(
                onDismiss = vm::closeOverlay,
                scope = scope,
                onSubmit = { data, empty ->
                    if (!empty) vm.addProduct(data)
                }
            )
        }

        is HomeViewModel.HomeOverlay.EditProduct -> {
            EditProductBottomSheet(
                item = overlay.product,
                onDismiss = vm::closeOverlay,
                scope = scope,
                onSubmit = vm::updateProduct
            )
        }

        is HomeViewModel.HomeOverlay.AddToOrder -> {
            AddToOrderBottomSheet(
                onDismiss = vm::closeOverlay,
                isWeight = overlay.product.saleWeight,
                onConfirm = { quantity ->
                    addProduct(overlay.product, quantity)
                    vm.closeOverlay()
                }
            )
        }

        is HomeViewModel.HomeOverlay.ConfirmDelete -> {
            AlertDialog(
                onDismissRequest = vm::closeOverlay,
                title = { Text("Eliminar producto") },
                text = {
                    Text("¿Estás seguro de que deseas eliminar este producto?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            vm.removeProduct(overlay.product.id)
                        }
                    ) { Text("Eliminar") }
                },
                dismissButton = {
                    Button(onClick = vm::closeOverlay) {
                        Text("Cancelar")
                    }
                }
            )
        }

        is HomeViewModel.HomeOverlay.UpdateApp -> {
            when (val updateState = overlay.state) {
                UpdateState.OK -> Unit
                UpdateState.OPTIONAL_UPDATE -> {
                    val context = LocalContext.current
                    UpdateDialog(
                        type = updateState,
                        releaseNotes = overlay.releasesNotes,
                        onUpdate = {
                            vm.updateApk(context)
                            vm.closeOverlay()
                        },
                        onDismiss = { vm.closeOverlay() }
                    )
                }

                UpdateState.FORCE_UPDATE -> {
                    val context = LocalContext.current
                    UpdateDialog(type = updateState,
                        releaseNotes = overlay.releasesNotes,
                        onUpdate = {
                            vm.updateApk(context)
                            vm.closeOverlay()
                        },
                        onDismiss = { vm.closeOverlay() }
                    )
                }
            }
        }
    }
}

@Composable
fun UpdateDialog(
    type: UpdateState,
    releaseNotes: String,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit
) {

    val force = type == UpdateState.FORCE_UPDATE

    AlertDialog(
        onDismissRequest = {
            if (!force) onDismiss()
        },
        title = {
            Text(
                if (force) "Actualización requerida"
                else "Nueva actualización disponible"
            )
        },
        text = {
            Column {
                Text(
                    if (force)
                        "Debes actualizar la aplicación para continuar."
                    else
                        "Hay una nueva versión disponible."
                )

                if (releaseNotes.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(releaseNotes)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onUpdate) {
                Text("Actualizar")
            }
        },
        dismissButton = {
            if (!force) {
                TextButton(onClick = onDismiss) {
                    Text("Más tarde")
                }
            }
        }
    )
}