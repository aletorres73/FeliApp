package com.feliapp.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.feliapp.ui.screens.common.AppBottomNavigationBar
import com.feliapp.ui.screens.common.AppNavigationBottomSheet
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Navigation(onBackHandler: () -> Unit = {}) {
    val navController = rememberNavController()
    val orderVm: OrderViewModel = hiltViewModel()
    val orderState by orderVm.state.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = navBackStackEntry?.destination?.route

    var showMoreSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val currentRouteObject = when {
        currentRouteName?.contains("NavStock") == true -> NavStock
        currentRouteName?.contains("NavPending") == true -> NavPending
        currentRouteName?.contains("NavPromotions") == true -> NavPromotions
        currentRouteName?.contains("NavDashboard") == true -> NavDashboard
        currentRouteName?.contains("NavOrder") == true -> NavOrder
        currentRouteName?.contains("NavLedger") == true -> NavLedger
        currentRouteName?.contains("NavPurchases") == true -> NavPurchases
        currentRouteName?.contains("NavExpenses") == true -> NavExpenses
        currentRouteName?.contains("NavNotifications") == true -> NavNotifications
        else -> NavStock
    }

    val isTopLevelScreen = currentRouteObject in listOf(
        NavStock, NavPending, NavPromotions, NavDashboard
    )

    BackHandler {
        if (showMoreSheet) {
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                showMoreSheet = false
            }
        } else if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        } else {
            onBackHandler()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isTopLevelScreen) {
                AppBottomNavigationBar(
                    currentRoute = currentRouteObject,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenMoreSheet = {
                        showMoreSheet = true
                    }
                )
            }
        }
    ) { innerPadding ->
        if (showMoreSheet) {
            AppNavigationBottomSheet(
                sheetState = sheetState,
                onDismissRequest = { showMoreSheet = false },
                onNavigate = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        NavHost(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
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
                OrderPendingScreen(
                    onBackPressed = { navController.popBackStack() },
                    onNavigateToLedger = { navController.navigate(NavLedger) }
                )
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
                FinanceDashboardScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToExpenses = { navController.navigate(NavExpenses) },
                    onNavigateToLedger = { navController.navigate(NavLedger) }
                )
            }
            composable<NavNotifications> {
                NotificationsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
