package com.feliapp.ui.screens.home.composables

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.feliapp.data.model.Parameters
import com.feliapp.ui.screens.home.common.Fab
import com.feliapp.ui.screens.home.common.LoadingIndicator
import com.feliapp.ui.screens.home.viewmodel.HomeViewModel
import com.feliapp.ui.theme.Screen
import com.feliapp.ui.screens.home.common.bottomsheet.BottomSheet
import kotlinx.coroutines.launch
import java.lang.reflect.Parameter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel = hiltViewModel()) {
    Screen {
        val query = vm.query
        val isSearchBarVisible = vm.searchBarVisible
        val focusRequester = remember { FocusRequester() }
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        val scope = rememberCoroutineScope()
        var isSheetOpen by rememberSaveable { mutableStateOf(false) }

        Scaffold(
            topBar = {
                SetHomeTopBar(
                    isSearchBarVisible = isSearchBarVisible,
                    query = query,
                    vm = vm,
                    focusRequester = focusRequester,
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = { Fab(onClick = { isSheetOpen = true }) },
            floatingActionButtonPosition = FabPosition.End,
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        ) { padding ->
            val state = vm.state
            if (isSheetOpen) {
                BottomSheet(
                    onDismiss = { isSheetOpen = false },
                    scope = scope,
                    onSubmit = { dataProduct, onEmptyField ->
                        if (onEmptyField) {
                            Log.e("onSubmit", "Campos vacíos: ${dataProduct.keys}")
                        } else {
                            Log.i("onSubmit", "Info producto: $dataProduct")
                            vm.addProduct(dataProduct)
                        }
                    }
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (state.productList.isEmpty()) {
                    Log.i("HomeScreen", "Lista de producto vacía")
                    vm.setLoadingState(false)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(4.dp),
                        modifier = Modifier.padding(padding)
                    ) {
                        items(state.productList, key = { it.id }) { product ->
                            AnimatedVisibility(
                                visible = !state.loading,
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
                                            Parameters.EDIT -> {
                                                Log.i("HomeScreen", "Clicked Edit")
                                            }

                                            Parameters.DELETE -> {
                                                Log.i("HomeScreen", "Clicked Delete")
                                                vm.removeProduct(product.id)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                LoadingIndicator(
                    enabled = state.loading,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}
