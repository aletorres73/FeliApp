package com.feliapp.ui.screens.stock.products

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.feliapp.domain.entities.ProductAction
import com.feliapp.domain.model.local.Product
import com.feliapp.ui.screens.common.Fab
import com.feliapp.ui.screens.common.LoadingIndicator
import com.feliapp.ui.screens.stock.add.NewProductBottomSheet
import com.feliapp.ui.screens.stock.edit.EditProductBottomSheet
import com.feliapp.ui.theme.Screen
import com.feliapp.ui.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel = hiltViewModel()) {
    Screen {
        val query = vm.query
        val isSearchBarVisible = vm.searchBarVisible
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        val scope = rememberCoroutineScope()
        var isSheetOpen by rememberSaveable { mutableStateOf(false) }
        var editingProductId by rememberSaveable { mutableStateOf<String?>(null) }
        val snackBarHostState = remember { SnackbarHostState() }
        var onDeleteItem by remember { mutableStateOf(false) }
        var productToAdd by rememberSaveable { mutableStateOf<Product?>(null) }

        productToAdd?.let {
            AddToOrderBottomSheet(
                onDismiss = { productToAdd = null },
                isWeight = false
            )
        }


        Scaffold(
            snackbarHost = { SnackbarHost(snackBarHostState) },
            topBar = {
                SetHomeTopBar(
                    isSearchBarVisible = isSearchBarVisible,
                    query = query,
                    vm = vm,
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = { Fab(onClick = { isSheetOpen = true }) },
            floatingActionButtonPosition = FabPosition.End,
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        ) { padding ->
            val state = vm.state

            // Mover el setLoadingState a LaunchedEffect para evitar loops de recomposición
            LaunchedEffect(state.productList, state.loading) {
                if (state.productList.isEmpty()) {
                    Log.i("HomeScreen", "Lista de producto vacía")
                    vm.setLoadingState(false)
                }
            }

            LaunchedEffect(state.message) {
                if (state.message.isNotBlank()) {
                    snackBarHostState.showSnackbar(state.message)
                    vm.clearMessage() // limpiar el mensaje después de mostrarlo
                }
            }

            if (isSheetOpen) {
                NewProductBottomSheet(
                    onDismiss = { isSheetOpen = false },
                    scope = scope,
                    onSubmit = { dataProduct, onEmptyField ->
                        if (onEmptyField) {
                            Log.e("onSubmit", "Campos vacíos: $dataProduct")
                        } else {
                            Log.i("onSubmit", "Info producto: $dataProduct")
                            vm.addProduct(dataProduct)
                        }
                    }
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    contentPadding = PaddingValues(4.dp),
                    modifier = Modifier.padding(padding),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(state.productList) { _, product ->
                        AnimatedVisibility(
                            visible = true, // siempre visible, no dependiente de loading
                            enter = expandVertically(animationSpec = tween(300)) + fadeIn(
                                animationSpec = tween(300)
                            ),
                            exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(
                                animationSpec = tween(300)
                            )
                        ) {
                            ProductItem(
                                product = product,
                                onStockClick = { iconClickable ->
                                    when (iconClickable) {
                                        ProductAction.Edit -> {
                                            editingProductId = product.id
                                            Log.i("HomeScreen", "Clicked Edit")
                                        }

                                        ProductAction.Delete -> {
                                            Log.i("HomeScreen", "Clicked Delete")
                                            onDeleteItem = true
                                        }
                                        ProductAction.AddToOrder -> {
                                            productToAdd = product
                                        }

                                    }
                                }
                            )

                            if (onDeleteItem) {
                                AlertDialog(
                                    onDismissRequest = { onDeleteItem = false },
                                    title = { Text("Eliminar producto") },
                                    text = { Text("¿Estás seguro de que deseas eliminar este producto?") },
                                    confirmButton = {
                                        Button(
                                            onClick = {
                                                onDeleteItem = false
                                                vm.removeProduct(product.id)
                                            }
                                        ) { Text("Eliminar") }
                                    },
                                    dismissButton = {
                                        Button(onClick = { onDeleteItem = false }) {
                                            Text("Cancelar")
                                        }
                                    }
                                )
                            }

                            if (editingProductId == product.id) {
                                EditProductBottomSheet(
                                    item = product,
                                    onDismiss = { editingProductId = null },
                                    scope = scope,
                                    onSubmit = { dataProduct ->
                                            Log.i("onSubmit", "Info producto: $dataProduct")
                                            vm.updateProduct(dataProduct)
                                    }
                                )
                            }
                        }
                    }
                }

                // Loading indicator centrado
                LoadingIndicator(
                    enabled = state.loading,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}
