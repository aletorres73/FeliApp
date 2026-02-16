package com.feliapp.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.feliapp.ui.screens.orders.NewOrderScreen
import com.feliapp.ui.screens.stock.products.HomeScreen
import com.feliapp.ui.viewmodel.OrderViewModel

@Composable
fun Navigation(onBackHandler: () -> Unit = {}) {
    val navController = rememberNavController()
    val orderVm: OrderViewModel = hiltViewModel()
    val orderState by orderVm.state.collectAsState()

    BackHandler {
        onBackHandler()
    }

    NavHost(
        modifier = Modifier.fillMaxWidth(),
        navController = navController,
        startDestination = NavStock
    ) {
        composable<NavStock> {
            HomeScreen(
                addProduct = orderVm::addProduct,
                isStockScreen = orderState.isStockScreen,
                orderDraft = orderState.draft,
                draftIsNotEmpty = orderState.draftIsNotEmpty
            ) {
                navController.navigate(NavOrder)
            }
        }
        composable<NavOrder> {
            NewOrderScreen(
                orderState.draft,
                onRemoveItem = { orderVm.removeProduct(it) },
                onDeleteOrderAction = { orderVm.clearOrder() },
            ) {
                navController.navigate(NavStock)
            }
        }
    }
}
