package com.feliapp.ui.screens.stock.products

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.entities.UpdateState
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.product.ExpirationState
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.ProductAction
import com.feliapp.domain.model.product.RotationSettings
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.UrgencyLevel
import com.feliapp.domain.model.product.dailyProfitImpact
import com.feliapp.domain.model.product.expirationState
import com.feliapp.domain.model.product.salesPerDay
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.model.product.urgencyLevel
import com.feliapp.ui.navigation.NavEditProduct
import com.feliapp.ui.navigation.NavNewProduct
import com.feliapp.ui.navigation.NavOrder
import com.feliapp.ui.navigation.NavRestockReport
import com.feliapp.ui.screens.common.AppNavigationBottomSheet
import com.feliapp.ui.screens.common.CurrentOrderBottomBar
import com.feliapp.ui.screens.common.Fab
import com.feliapp.ui.screens.common.LoadingIndicator
import com.feliapp.ui.screens.common.ParentProductSelectBottomSheet
import com.feliapp.ui.viewmodel.HomeViewModel

enum class ProductFilter {
    ALL,
    GROUPED,
    EXPIRED,
    EXPIRING_SOON,
    ROTATION,
    PRICE_REVIEW,
    LOW_STOCK
}

enum class RotationSubFilter {
    ALL,
    HIGH,
    MEDIUM,
    LOW
}

enum class StockAlertSubFilter {
    ALL,
    CRITICAL,
    LOW
}

private data class StockProductGroup(
    val parent: Product,
    val variations: List<Product>,
    val childCount: Int
)

private fun Product.matchesStockFilter(
    filter: ProductFilter,
    now: Long,
    rotationSubFilter: RotationSubFilter = RotationSubFilter.ALL,
    stockAlertSubFilter: StockAlertSubFilter = StockAlertSubFilter.ALL,
    settings: RotationSettings = RotationSettings()
): Boolean = when (filter) {
    ProductFilter.ALL, ProductFilter.GROUPED -> true
    ProductFilter.EXPIRED -> expirationState(now) == ExpirationState.EXPIRED
    ProductFilter.EXPIRING_SOON -> expirationState(now) == ExpirationState.EXPIRING_SOON
    ProductFilter.ROTATION -> when (rotationSubFilter) {
        RotationSubFilter.ALL -> true
        RotationSubFilter.HIGH -> urgencyLevel(now, settings) == UrgencyLevel.HIGH
        RotationSubFilter.MEDIUM -> urgencyLevel(now, settings) == UrgencyLevel.MEDIUM
        RotationSubFilter.LOW -> urgencyLevel(now, settings) == UrgencyLevel.LOW
    }
    ProductFilter.PRICE_REVIEW -> pricingReviewPending
    ProductFilter.LOW_STOCK -> when (stockAlertSubFilter) {
        StockAlertSubFilter.ALL -> stockLevel() != StockLevel.OK
        StockAlertSubFilter.CRITICAL -> stockLevel() == StockLevel.CRITICAL
        StockAlertSubFilter.LOW -> stockLevel() == StockLevel.LOW
    }
}

private fun Product.matchesStockSearch(query: String): Boolean =
    query.isBlank() || id.contains(query, true) || article.contains(query, true) ||
            branch.contains(query, true) || price.toString().contains(query)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel = hiltViewModel(),
    addProduct: (Product, Float) -> Unit,
    isStockScreen: Boolean,
    draftIsNotEmpty: Boolean,
    orderDraft: OrderDraft,
    isBottomBarVisible: Boolean = true,
    onBottomBarVisibilityChange: (Boolean) -> Unit = {},
    navigateTo: (Any) -> Unit
) {
    val state by vm.state.collectAsState()
    val productFilter = state.productFilter
    val rotationSubFilter = state.rotationSubFilter
    val stockAlertSubFilter = state.stockAlertSubFilter
    var selectedProductIds by remember { mutableStateOf(emptySet<String>()) }
    var expandedGroupIds by remember { mutableStateOf(emptySet<String>()) }
    var collapsedGroupIds by remember { mutableStateOf(emptySet<String>()) }
    var showParentBottomSheet by remember { mutableStateOf(false) }
    var groupToAssign by remember { mutableStateOf<Product?>(null) }
    var groupToDissolve by remember { mutableStateOf<Product?>(null) }

    val snackBarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())

    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarOffset by animateDpAsState(
        targetValue = if (isBottomBarVisible) 88.dp + navBarBottomPadding else 0.dp,
        label = "bottomBarOffset"
    )

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -5f) {
                    onBottomBarVisibilityChange(false)
                } else if (available.y > 5f) {
                    onBottomBarVisibilityChange(true)
                }
                return Offset.Zero
            }
        }
    }

    val now = System.currentTimeMillis()
    val text = state.query.text.trim()

    LaunchedEffect(text) {
        expandedGroupIds = emptySet()
        collapsedGroupIds = emptySet()
    }
    val rotationSettings = state.rotationSettings
    val childrenByParent = state.products
        .filter { !it.parentId.isNullOrBlank() }
        .groupBy { it.parentId }
    val rawProductGroups = if (productFilter == ProductFilter.ROTATION) {
        state.products.mapNotNull { product ->
            if (product.matchesStockSearch(text) && product.matchesStockFilter(
                    productFilter,
                    now,
                    rotationSubFilter,
                    stockAlertSubFilter,
                    rotationSettings
                )
            ) {
                StockProductGroup(
                    parent = product,
                    variations = emptyList(),
                    childCount = 0
                )
            } else {
                null
            }
        }
    } else {
        state.products
            .filter { it.parentId.isNullOrBlank() }
            .mapNotNull { parent ->
                val allChildren = childrenByParent[parent.id].orEmpty()
                val isGroup = parent.isParent || allChildren.isNotEmpty()
                if (productFilter == ProductFilter.GROUPED && !isGroup) return@mapNotNull null

                val parentMatchesSearch = parent.matchesStockSearch(text)
                val matchingChildren = allChildren.filter { child ->
                    child.matchesStockSearch(text) && child.matchesStockFilter(
                        productFilter,
                        now,
                        rotationSubFilter,
                        stockAlertSubFilter,
                        rotationSettings
                    )
                }
                val parentMatchesFilter = parent.matchesStockFilter(
                    productFilter,
                    now,
                    rotationSubFilter,
                    stockAlertSubFilter,
                    rotationSettings
                )
                val groupMatches = productFilter == ProductFilter.GROUPED && isGroup &&
                        (parentMatchesSearch || matchingChildren.isNotEmpty())
                if (!groupMatches && !(parentMatchesSearch && parentMatchesFilter) && matchingChildren.isEmpty()) {
                    return@mapNotNull null
                }

                val visibleChildren = if (text.isBlank() || parentMatchesSearch) {
                    allChildren.filter {
                        it.matchesStockFilter(
                            productFilter,
                            now,
                            rotationSubFilter,
                            stockAlertSubFilter,
                            rotationSettings
                        )
                    }
                } else {
                    matchingChildren
                }.sortedBy { it.expirationDate ?: Long.MAX_VALUE }

                StockProductGroup(parent, visibleChildren, allChildren.size)
            }
    }

    val filteredProductGroups = remember(
        rawProductGroups,
        productFilter,
        rotationSubFilter,
        stockAlertSubFilter,
        now,
        rotationSettings
    ) {
        when (productFilter) {
            ProductFilter.ROTATION -> rawProductGroups.sortedWith(
                compareBy<StockProductGroup> { it.parent.urgencyLevel(now, rotationSettings) }
                    .thenByDescending { it.parent.salesPerDay(now, rotationSettings) }
                    .thenByDescending { it.parent.dailyProfitImpact(now, rotationSettings) }
            )

            ProductFilter.LOW_STOCK -> rawProductGroups.sortedWith(
                compareBy<StockProductGroup> { it.parent.stockLevel() }
                    .thenBy { it.parent.urgencyLevel(now, rotationSettings) }
                    .thenByDescending { it.parent.salesPerDay(now, rotationSettings) }
                    .thenByDescending { it.parent.dailyProfitImpact(now, rotationSettings) }
            )

            else -> rawProductGroups
        }
    }

    var showNavSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    LaunchedEffect(state.message) {
        state.message?.let { message ->
            snackBarHostState.showSnackbar(message)
            if (message == "Productos agrupados correctamente") selectedProductIds = emptySet()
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
                onMenuIconClick = { nav -> navigateTo(nav) },
                onOpenNavigationSheet = { showNavSheet = true },
                onOpenRestockReport = { navigateTo(NavRestockReport) }
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = draftIsNotEmpty,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                CurrentOrderBottomBar(
                    enable = orderDraft.items.isNotEmpty(),
                    confirmTextButton = "Ir al carrito ➡️",
                    onStockScreen = isStockScreen,
                    orderDraft = orderDraft,
                    modifier = Modifier.padding(bottom = bottomBarOffset),
                    navigateToOrderScreen = { navigateTo(NavOrder) }
                )
            }
        },
        floatingActionButton = {
            Fab(
                onClick = { navigateTo(NavNewProduct) },
                modifier = Modifier.padding(bottom = bottomBarOffset)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .nestedScroll(nestedScrollConnection)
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
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Catálogo de Productos",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProductFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = productFilter == filter,
                            onClick = { vm.setProductFilter(filter) },
                            label = {
                                Text(
                                    when (filter) {
                                        ProductFilter.ALL -> "Todos"
                                        ProductFilter.GROUPED -> "Grupos"
                                        ProductFilter.EXPIRED -> "Vencidos"
                                        ProductFilter.EXPIRING_SOON -> "Vencen < 15 dias"
                                        ProductFilter.ROTATION -> "Rotación"
                                        ProductFilter.PRICE_REVIEW -> "Revisar precio"
                                        ProductFilter.LOW_STOCK -> "Alertas de stock"
                                    }
                                )
                            }
                        )
                    }
                }

                AnimatedVisibility(productFilter == ProductFilter.ROTATION) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RotationSubFilter.entries.forEach { sub ->
                            FilterChip(
                                selected = rotationSubFilter == sub,
                                onClick = { vm.setRotationSubFilter(sub) },
                                label = {
                                    Text(
                                        when (sub) {
                                            RotationSubFilter.ALL -> "Todas"
                                            RotationSubFilter.HIGH -> "Alta rotación"
                                            RotationSubFilter.MEDIUM -> "Demanda media"
                                            RotationSubFilter.LOW -> "Baja rotación"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(productFilter == ProductFilter.LOW_STOCK) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StockAlertSubFilter.entries.forEach { sub ->
                            FilterChip(
                                selected = stockAlertSubFilter == sub,
                                onClick = { vm.setStockAlertSubFilter(sub) },
                                label = {
                                    Text(
                                        when (sub) {
                                            StockAlertSubFilter.ALL -> "Todas las alertas"
                                            StockAlertSubFilter.CRITICAL -> "Sin stock"
                                            StockAlertSubFilter.LOW -> "Bajo stock"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }

                if (selectedProductIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "${selectedProductIds.size} seleccionados",
                            modifier = Modifier.weight(1f)
                        )
                        val parentCandidates = remember(state.products, selectedProductIds) {
                            state.products.filter {
                                it.parentId.isNullOrBlank() && it.id !in selectedProductIds
                            }
                        }

                        OutlinedButton(
                            enabled = !state.loading && parentCandidates.isNotEmpty(),
                            onClick = { showParentBottomSheet = true }
                        ) { Text("Agrupar en...") }

                        if (showParentBottomSheet) {
                            ParentProductSelectBottomSheet(
                                products = parentCandidates,
                                selectedParentId = groupToAssign?.id.orEmpty(),
                                onParentSelected = { parent ->
                                    groupToAssign = parent
                                    showParentBottomSheet = false
                                },
                                onClearParent = {
                                    groupToAssign = null
                                    showParentBottomSheet = false
                                },
                                onDismiss = { showParentBottomSheet = false }
                            )
                        }

                        TextButton(onClick = { selectedProductIds = emptySet() }) {
                            Text("Cancelar")
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(top = 2.dp, bottom = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredProductGroups, key = { it.parent.id }) { group ->
                        val isGroupExpanded = when {
                            group.parent.id in collapsedGroupIds -> false
                            group.parent.id in expandedGroupIds -> true
                            else -> text.isNotBlank() && group.variations.isNotEmpty()
                        }

                        val isParentOrGroup =
                            productFilter != ProductFilter.ROTATION && (group.parent.isParent || group.childCount > 0)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProductItem(
                                product = group.parent,
                                isGroup = isParentOrGroup,
                                selected = group.parent.id in selectedProductIds,
                                selectionEnabled = !isParentOrGroup,
                                onSelectionChange = if (!isParentOrGroup) {
                                    { checked ->
                                        selectedProductIds = if (checked) {
                                            selectedProductIds + group.parent.id
                                        } else {
                                            selectedProductIds - group.parent.id
                                        }
                                    }
                                } else null,
                                canDelete = group.childCount == 0,
                                isExpanded = isGroupExpanded,
                                rotationSettings = rotationSettings,
                                onStockClick = { action ->
                                    when (action) {
                                        ProductAction.Edit -> navigateTo(NavEditProduct(group.parent.id))
                                        ProductAction.Delete -> vm.openDelete(group.parent)
                                        ProductAction.AddToOrder -> vm.openAddToOrder(group.parent)
                                        ProductAction.ToggleExpand -> {
                                            if (isGroupExpanded) {
                                                collapsedGroupIds =
                                                    collapsedGroupIds + group.parent.id
                                                expandedGroupIds =
                                                    expandedGroupIds - group.parent.id
                                            } else {
                                                expandedGroupIds =
                                                    expandedGroupIds + group.parent.id
                                                collapsedGroupIds =
                                                    collapsedGroupIds - group.parent.id
                                            }
                                        }
                                    }
                                }
                            )
                            AnimatedVisibility(visible = isGroupExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (group.childCount > 0) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${group.childCount} variaciones",
                                                modifier = Modifier.weight(1f),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            TextButton(
                                                enabled = !state.loading,
                                                onClick = { groupToDissolve = group.parent }
                                            ) { Text("Disolver grupo") }
                                        }
                                    }
                                    group.variations.forEach { variation ->
                                        ProductItem(
                                            product = variation,
                                            modifier = Modifier.padding(start = 16.dp),
                                            selected = variation.id in selectedProductIds,
                                            selectionEnabled = true,
                                            rotationSettings = rotationSettings,
                                            onSelectionChange = { checked ->
                                                selectedProductIds = if (checked) {
                                                    selectedProductIds + variation.id
                                                } else {
                                                    selectedProductIds - variation.id
                                                }
                                            },
                                            onStockClick = { action ->
                                                when (action) {
                                                    ProductAction.Edit -> navigateTo(
                                                        NavEditProduct(
                                                            variation.id
                                                        )
                                                    )
                                                    ProductAction.Delete -> vm.openDelete(variation)
                                                    ProductAction.AddToOrder -> vm.openAddToOrder(
                                                        variation
                                                    )

                                                    ProductAction.ToggleExpand -> Unit
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LoadingIndicator(
                enabled = state.loading,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (groupToAssign != null) {
        val parent = requireNotNull(groupToAssign)
        AlertDialog(
            onDismissRequest = { groupToAssign = null },
            title = { Text("Agrupar productos") },
            text = {
                Text("¿Agrupar ${selectedProductIds.size} productos dentro de ${parent.article}? Heredarán su precio, costo y margen.")
            },
            confirmButton = {
                TextButton(
                    enabled = !state.loading,
                    onClick = {
                        vm.assignProductsToGroup(parent.id, selectedProductIds.toList())
                        groupToAssign = null
                        selectedProductIds = emptySet()
                    }
                ) { Text("Agrupar") }
            },
            dismissButton = {
                TextButton(onClick = { groupToAssign = null }) { Text("Cancelar") }
            }
        )
    }

    if (groupToDissolve != null) {
        val parent = requireNotNull(groupToDissolve)
        AlertDialog(
            onDismissRequest = { groupToDissolve = null },
            title = { Text("Disolver grupo") },
            text = { Text("Las ${parent.article} variaciones quedarán como productos independientes. El stock actual no cambiará.") },
            confirmButton = {
                TextButton(
                    enabled = !state.loading,
                    onClick = {
                        vm.destroyGroup(parent.id)
                        groupToDissolve = null
                    }
                ) { Text("Disolver") }
            },
            dismissButton = {
                TextButton(onClick = { groupToDissolve = null }) { Text("Cancelar") }
            }
        )
    }

    // ----- overlays -----

    when (val overlay = state.overlay) {

        is HomeViewModel.HomeOverlay.None -> Unit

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

    if (showNavSheet) {
        AppNavigationBottomSheet(
            sheetState = sheetState,
            onDismissRequest = { showNavSheet = false },
            onNavigate = { nav -> navigateTo(nav) }
        )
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