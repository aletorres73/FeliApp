package com.feliapp.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.dailyProfitImpact
import com.feliapp.domain.model.product.salesMarginPercent
import com.feliapp.domain.model.product.salesPerDay
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.model.product.urgencyLevel
import com.feliapp.ui.screens.common.AppBottomNavigationBar
import com.feliapp.ui.screens.finance.CustomerLedgerScreen
import com.feliapp.ui.screens.finance.ExpensesScreen
import com.feliapp.ui.screens.finance.FinanceDashboardScreen
import com.feliapp.ui.screens.finance.NotificationsScreen
import com.feliapp.ui.screens.finance.purchases.NewPurchaseScreen
import com.feliapp.ui.screens.finance.purchases.PurchaseHistoryScreen
import com.feliapp.ui.screens.finance.purchases.SupplierListScreen
import com.feliapp.ui.screens.orders.orderDraft.NewOrderScreen
import com.feliapp.ui.screens.orders.ordersPendings.OrderPendingScreen
import com.feliapp.ui.screens.promotions.PromotionsScreen
import com.feliapp.ui.screens.stock.add.NewProductScreen
import com.feliapp.ui.screens.stock.edit.EditProductScreen
import com.feliapp.ui.screens.stock.products.HomeScreen
import com.feliapp.ui.screens.stock.products.RestockReportScreen
import com.feliapp.ui.screens.update.AppUpdateDialog
import com.feliapp.ui.screens.update.AppUpdateViewModel
import com.feliapp.ui.viewmodel.FinanceViewModel
import com.feliapp.ui.viewmodel.HomeViewModel
import com.feliapp.ui.viewmodel.OrderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Navigation(onBackHandler: () -> Unit = {}) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val appUpdateVm: AppUpdateViewModel = hiltViewModel()
    val appUpdateState by appUpdateVm.uiState.collectAsState()

    AppUpdateDialog(
        uiState = appUpdateState,
        onStartDownload = { appUpdateVm.startDownload(context) },
        onDismiss = { appUpdateVm.dismissDialog() },
        onClearError = { appUpdateVm.clearError() }
    )

    val orderVm: OrderViewModel = hiltViewModel()
    val orderState by orderVm.state.collectAsState()

    val homeVm: HomeViewModel = hiltViewModel()
    val homeState by homeVm.state.collectAsState()

    val financeVm: FinanceViewModel = hiltViewModel()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = navBackStackEntry?.destination?.route

    val currentRouteObject = when {
        currentRouteName?.contains("NavStock") == true -> NavStock
        currentRouteName?.contains("NavPending") == true -> NavPending
        currentRouteName?.contains("NavPromotions") == true -> NavPromotions
        currentRouteName?.contains("NavDashboard") == true -> NavDashboard
        currentRouteName?.contains("NavOrder") == true -> NavOrder
        currentRouteName?.contains("NavLedger") == true -> NavLedger()
        currentRouteName?.contains("NavSuppliers") == true -> NavSuppliers
        currentRouteName?.contains("NavSupplierHistory") == true -> NavSupplierHistory
        currentRouteName?.contains("NavNewPurchase") == true -> NavNewPurchase
        currentRouteName?.contains("NavExpenses") == true -> NavExpenses
        currentRouteName?.contains("NavNotifications") == true -> NavNotifications
        currentRouteName?.contains("NavRestockReport") == true -> NavRestockReport
        currentRouteName?.contains("NavEditProduct") == true -> NavEditProduct("")
        currentRouteName?.contains("NavNewProduct") == true -> NavNewProduct
        currentRouteName?.contains("NavRotationSettings") == true -> NavRotationSettings
        else -> NavStock
    }

    val isTopLevelScreen = currentRouteObject in listOf(
        NavStock, NavPending, NavLedger(), NavDashboard
    )

    var isBottomBarVisible by remember { mutableStateOf(true) }

    LaunchedEffect(currentRouteObject) {
        isBottomBarVisible = true
    }

    BackHandler {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        } else {
            onBackHandler()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            modifier = Modifier.fillMaxSize(),
            navController = navController,
            startDestination = NavStock,
            enterTransition = { slideInHorizontally { fullWidth -> fullWidth } },
            exitTransition = { slideOutHorizontally { fullWidth -> -fullWidth } },
            popEnterTransition = { slideInHorizontally { fullWidth -> -fullWidth } },
            popExitTransition = { slideOutHorizontally { fullWidth -> fullWidth } }
        ) {
            composable<NavStock> {
                HomeScreen(
                    vm = homeVm,
                    addProduct = orderVm::addProduct,
                    isStockScreen = orderState.isStockScreen,
                    orderDraft = orderState.draft,
                    draftIsNotEmpty = orderState.draftIsNotEmpty,
                    isBottomBarVisible = isBottomBarVisible,
                    onBottomBarVisibilityChange = { isBottomBarVisible = it }
                ) { nav ->
                    navController.navigate(nav)
                }
            }
            composable<NavRestockReport> {
                val now = System.currentTimeMillis()
                val settings = homeState.rotationSettings
                val recentSalesMap = homeState.recentSalesMap
                val restockItems = remember(homeState.products, settings, recentSalesMap) {
                    homeState.products
                        .filter { it.stockLevel(settings = settings) != StockLevel.OK }
                        .sortedWith(
                            compareBy<Product> {
                                it.urgencyLevel(
                                    now,
                                    settings,
                                    recentSalesMap[it.id]
                                )
                            }
                                .thenByDescending {
                                    it.dailyProfitImpact(
                                        now,
                                        settings,
                                        recentSalesMap[it.id]
                                    )
                                }
                                .thenByDescending { it.salesMarginPercent() }
                                .thenByDescending {
                                    it.salesPerDay(
                                        now,
                                        settings,
                                        recentSalesMap[it.id]
                                    )
                                }
                                .thenBy { it.stockLevel(settings = settings) }
                        )
                }
                RestockReportScreen(
                    items = restockItems,
                    onBackPressed = { navController.popBackStack() },
                    onGoToProduct = { product ->
                        navController.navigate(NavEditProduct(productId = product.id))
                    },
                    onGoToPurchases = { navController.navigate(NavSuppliers) },
                    rotationSettings = settings,
                    recentSalesMap = recentSalesMap
                )
            }
            composable<NavEditProduct> { backStackEntry ->
                val args = backStackEntry.toRoute<NavEditProduct>()
                val product = homeState.products.find { p -> p.id == args.productId }
                val financeState by financeVm.state.collectAsState()
                if (product != null) {
                    EditProductScreen(
                        item = product,
                        availableProducts = homeState.products,
                        suppliers = homeState.suppliers,
                        priceSummary = com.feliapp.domain.services.getProductPriceSummary(
                            financeState.priceHistoryIndex,
                            product
                        ),
                        onEnsurePriceHistory = {
                            if (financeState.priceHistoryIndex.isEmpty()) {
                                financeVm.loadPriceHistory()
                            }
                        },
                        onBackPressed = { navController.popBackStack() },
                        onUploadImage = { bitmap, callback ->
                            homeVm.processAndUploadProductImage(product.id, bitmap, callback)
                        },
                        onSubmit = { updatedProduct ->
                            homeVm.updateProduct(updatedProduct)
                        }
                    )
                }
            }
            composable<NavNewProduct> {
                NewProductScreen(
                    availableProducts = homeState.products,
                    suppliers = homeState.suppliers,
                    onBackPressed = { navController.popBackStack() },
                    onUploadImage = { bitmap, callback ->
                        homeVm.processAndUploadProductImage(
                            "new_${System.currentTimeMillis()}",
                            bitmap,
                            callback
                        )
                    },
                    onSubmit = { newProduct ->
                        homeVm.addProduct(newProduct)
                    }
                )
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
                    onNavigateToLedger = {
                        navController.navigate(NavLedger()) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = false
                        }
                    },
                    onEditOrderInPos = { order, customer ->
                        orderVm.loadDraftFromOrder(order, customer)
                        navController.navigate(NavOrder)
                    },
                    onBottomBarVisibilityChange = { isBottomBarVisible = it }
                )
            }
            composable<NavPromotions> {
                PromotionsScreen(onBack = {
                    navController.popBackStack()
                })
            }
            composable<NavLedger> { backStackEntry ->
                val args = backStackEntry.toRoute<NavLedger>()
                CustomerLedgerScreen(
                    initialFilterParam = args.initialFilter,
                    navigationEntryId = backStackEntry.id,
                    onEditOrderInPos = { order, customer ->
                        orderVm.loadDraftFromOrder(order, customer)
                        navController.navigate(NavOrder)
                    },
                    onBack = null
                )
            }
            composable<NavSuppliers> {
                SupplierListScreen(
                    viewModel = financeVm,
                    onBack = { navController.popBackStack() },
                    onSupplierSelected = {
                        navController.navigate(NavSupplierHistory)
                    },
                    onNewPurchase = {
                        navController.navigate(NavNewPurchase)
                    }
                )
            }
            composable<NavSupplierHistory> {
                PurchaseHistoryScreen(
                    viewModel = financeVm,
                    onBack = { navController.popBackStack() },
                    onNewPurchase = {
                        navController.navigate(NavNewPurchase)
                    }
                )
            }
            composable<NavNewPurchase> {
                NewPurchaseScreen(
                    viewModel = financeVm,
                    onBack = { navController.popBackStack() },
                    onGoToHistory = {
                        navController.navigate(NavSupplierHistory) {
                            popUpTo(NavSupplierHistory) { inclusive = true }
                        }
                    }
                )
            }
            composable<NavExpenses> {
                ExpensesScreen(
                    viewModel = financeVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable<NavDashboard> {
                FinanceDashboardScreen(
                    viewModel = financeVm,
                    onBack = null,
                    onNavigateToExpenses = { navController.navigate(NavExpenses) },
                    onNavigateToLedger = {
                        navController.navigate(NavLedger(initialFilter = "DEBTORS")) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = false
                        }
                    }
                )
            }
            composable<NavNotifications> {
                NotificationsScreen(
                    viewModel = financeVm,
                    onBack = { navController.popBackStack() },
                    onActionRoute = { route ->
                        when {
                            route.startsWith("/stock") -> {
                                if (route.contains("openRestock=essential")) {
                                    homeVm.setProductFilter(com.feliapp.ui.screens.stock.products.ProductFilter.ESSENTIAL)
                                }
                                navController.navigate(NavStock) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = false
                                }
                            }

                            route.startsWith("/purchases") -> navController.navigate(NavSuppliers)
                            route.startsWith("/customers") -> navController.navigate(NavLedger())
                        }
                    }
                )
            }
            composable<NavRotationSettings> {
                com.feliapp.ui.screens.settings.RotationSettingsScreen(onBack = { navController.popBackStack() })
            }
        }

        if (isTopLevelScreen) {
            AnimatedVisibility(
                visible = isBottomBarVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                AppBottomNavigationBar(
                    currentRoute = currentRouteObject,
                    onNavigate = { route ->
                        val isLedgerRoute = route is NavLedger
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = !isLedgerRoute
                            }
                            launchSingleTop = true
                            restoreState = !isLedgerRoute
                        }
                    }
                )
            }
        }
    }
}
