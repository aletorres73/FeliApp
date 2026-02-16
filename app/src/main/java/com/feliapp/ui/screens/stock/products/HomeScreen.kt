package com.feliapp.ui.screens.stock.products

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.entities.ProductAction
import com.feliapp.domain.model.Product
import com.feliapp.domain.model.StockLevel
import com.feliapp.domain.model.stockLevel
import com.feliapp.ui.screens.common.CurrentOrderBottomBar
import com.feliapp.ui.screens.common.Fab
import com.feliapp.ui.screens.common.LoadingIndicator
import com.feliapp.ui.screens.stock.add.NewProductBottomSheet
import com.feliapp.ui.screens.stock.edit.EditProductBottomSheet
import com.feliapp.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel = hiltViewModel(),
    addProduct: (Product, Float) -> Unit,
    isStockScreen: Boolean,
    draftIsNotEmpty: Boolean,
    orderDraft: OrderDraft,
    navigateToOrderScreen: () -> Unit
) {
    val state = vm.state
    val snackBarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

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
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = {
            AnimatedVisibility(draftIsNotEmpty) {
                CurrentOrderBottomBar(
                    "Ir al carrito ➡️",
                    isStockScreen,
                    orderDraft,
                ) { navigateToOrderScreen() }
            }
        },
        floatingActionButton = {
            Fab(onClick = vm::openNewProduct)
        },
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
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { vm.openRestockReport() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.List,
                            contentDescription = "Reporte",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Reporte reposición", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f) // ocupa el resto del espacio
                ) {
                    items(state.productList) { product ->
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

        HomeViewModel.HomeOverlay.None -> Unit

        is HomeViewModel.HomeOverlay.RestockReport -> {
            RestockReportBottomSheet(
                items = overlay.items,
                onDismiss = vm::closeOverlay,
                onGoToProduct = { product ->
                    vm.openEdit(product)
                    vm.closeOverlay()
                }
            )
        }


        HomeViewModel.HomeOverlay.NewProduct -> {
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
                text = { Text("¿Estás seguro de que deseas eliminar este producto?") },
                confirmButton = {
                    Button(onClick = {
                        vm.removeProduct(overlay.product.id)
                    }) { Text("Eliminar") }
                },
                dismissButton = {
                    Button(onClick = vm::closeOverlay) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RestockReportBottomSheet(
    items: List<Product>,
    onDismiss: () -> Unit,
    onGoToProduct: (Product) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = {
            scope.launch {
                sheetState.hide()
                onDismiss()
            }
        }
    ) {
        // agrupamos por nivel
        val critical = remember(items) { items.filter { it.stockLevel() == StockLevel.CRITICAL } }
        val low = remember(items) { items.filter { it.stockLevel() == StockLevel.LOW } }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Text("Reporte de reposición", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Productos en nivel bajo o crítico. Prioridad: rojo → amarillo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
            }

            // sección crítica
            if (critical.isNotEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sin stock", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("${critical.size}", style = MaterialTheme.typography.titleSmall)
                    }
                }

                items(critical) { p ->
                    RestockRow(p, StockLevel.CRITICAL, onGoToProduct)
                }
            }

            // sección baja
            if (low.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .background(Color(0xFFFFB300), CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Bajo", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("${low.size}", style = MaterialTheme.typography.titleSmall)
                    }
                }

                items(low) { p ->
                    RestockRow(p, StockLevel.LOW, onGoToProduct)
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = { /* posible acción: exportar o generar pedido */ },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Generar pedido (borrador)")
                }

                TextButton(
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp)
                ) {
                    Text("Cerrar")
                }
            }
        }
    }
}

@Composable
private fun RestockRow(p: Product, level: StockLevel, onGoToProduct: (Product) -> Unit) {
    val color = when (level) {
        StockLevel.CRITICAL -> MaterialTheme.colorScheme.error
        StockLevel.LOW -> Color(0xFFFFB300)
        else -> MaterialTheme.colorScheme.onSurface
    }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onGoToProduct(p) }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(p.article, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                val inventoryText =
                    if (p.saleWeight) "Peso: ${p.weight} kg" else "Stock: ${p.stock}"
                Text(
                    "${p.branch} · $inventoryText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(color, CircleShape)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when (level) {
                        StockLevel.CRITICAL -> "Sin stock"
                        StockLevel.LOW -> "Bajo stock"
                        else -> "Disponnible"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
        }
    }
}

