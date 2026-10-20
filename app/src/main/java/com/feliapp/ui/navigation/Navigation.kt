package com.feliapp.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.feliapp.ui.screens.finance.CustomerLedgerScreen
import com.feliapp.ui.screens.finance.ExpensesScreen
import com.feliapp.ui.screens.finance.FinanceDashboardScreen
import com.feliapp.ui.screens.finance.NotificationsScreen
import com.feliapp.ui.screens.finance.PurchasesScreen
import com.feliapp.ui.screens.orders.orderDraft.NewOrderScreen
import com.feliapp.ui.screens.orders.ordersPendings.OrderPendingScreen
import com.feliapp.ui.screens.promotions.PromotionsScreen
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
            ) { nav ->
                navController.navigate(nav)
            }
        }
        composable<NavOrder> {
            NewOrderScreen(
                vm = orderVm
            ) {
                navController.popBackStack()
            }
        }
        composable<NavPending> {
            OrderPendingScreen {
                navController.popBackStack()
            }
        }
        composable<NavPromotions> {
            PromotionsScreen(onBack = {
                navController.popBackStack()
            })
        }
        composable<NavLedger> {
            CustomerLedgerScreen(onBack = { navController.popBackStack() })
        }
        composable<NavPurchases> {
            PurchasesScreen(onBack = { navController.popBackStack() })
        }
        composable<NavExpenses> {
            ExpensesScreen(onBack = { navController.popBackStack() })
        }
        composable<NavDashboard> {
            FinanceDashboardScreen(onBack = { navController.popBackStack() })
        }
        composable<NavNotifications> {
            NotificationsScreen(onBack = { navController.popBackStack() })
        }
    }
}
