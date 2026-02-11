package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.feliapp.domain.entities.ProductAction
import com.feliapp.ui.screens.common.Fab
import com.feliapp.ui.screens.common.LoadingIndicator
import com.feliapp.ui.screens.stock.add.NewProductBottomSheet
import com.feliapp.ui.screens.stock.edit.EditProductBottomSheet
import com.feliapp.ui.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel = hiltViewModel()) {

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

            LazyColumn(
                contentPadding = PaddingValues(
                    horizontal = 12.dp,
                    vertical = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

            LoadingIndicator(
                enabled = state.loading,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }

    // ----- overlays -----

    when (val overlay = state.overlay) {

        HomeViewModel.HomeOverlay.None -> Unit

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
                isWeight = true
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
