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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.product.ExpirationState
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.ProductAction
import com.feliapp.domain.model.product.RotationSettings
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.UrgencyLevel
import com.feliapp.domain.model.product.dailyProfitImpact
import com.feliapp.domain.model.product.expirationState
import com.feliapp.domain.model.product.salesMarginPercent
import com.feliapp.domain.model.product.salesPerDay
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.model.product.urgencyLevel
import com.feliapp.ui.navigation.NavEditProduct
import com.feliapp.ui.navigation.NavNewProduct
import com.feliapp.ui.navigation.NavOrder
import com.feliapp.ui.screens.common.AppNavigationBottomSheet
import com.feliapp.ui.screens.common.CurrentOrderBottomBar
import com.feliapp.ui.screens.common.Fab
import com.feliapp.ui.screens.common.LoadingIndicator
import com.feliapp.ui.screens.common.ParentProductSelectBottomSheet
import com.feliapp.ui.screens.flyers.FlyerPreviewDialog
import com.feliapp.ui.viewmodel.HomeViewModel

enum class ProductFilter {
    ALL,
    WITH_PHOTOS,
    GROUPED,
    EXPIRED,
    EXPIRING_SOON,
    ROTATION,
    PRICE_REVIEW,
    LOW_STOCK,
    ESSENTIAL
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
    settings: RotationSettings = RotationSettings(),
    recentSalesMap: Map<String, Float> = emptyMap()
): Boolean = when (filter) {
    ProductFilter.ALL, ProductFilter.GROUPED -> true
    ProductFilter.WITH_PHOTOS -> !imageUrl.isNullOrBlank()
    ProductFilter.EXPIRED -> expirationState(now) == ExpirationState.EXPIRED
    ProductFilter.EXPIRING_SOON -> expirationState(now) == ExpirationState.EXPIRING_SOON
    ProductFilter.ROTATION -> {
        val sales = recentSalesMap[id]
        when (rotationSubFilter) {
            RotationSubFilter.ALL -> true
            RotationSubFilter.HIGH -> urgencyLevel(now, settings, sales) == UrgencyLevel.HIGH
            RotationSubFilter.MEDIUM -> urgencyLevel(now, settings, sales) == UrgencyLevel.MEDIUM
            RotationSubFilter.LOW -> urgencyLevel(now, settings, sales) == UrgencyLevel.LOW
        }
    }
    ProductFilter.PRICE_REVIEW -> pricingReviewPending
    ProductFilter.LOW_STOCK -> when (stockAlertSubFilter) {
        StockAlertSubFilter.ALL -> stockLevel(settings = settings) != StockLevel.OK
        StockAlertSubFilter.CRITICAL -> stockLevel(settings = settings) == StockLevel.CRITICAL
        StockAlertSubFilter.LOW -> stockLevel(settings = settings) == StockLevel.LOW
    }
    ProductFilter.ESSENTIAL -> isEssential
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
    var showFlyerDialog by remember { mutableStateOf(false) }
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
    val rawProductGroups =
        if (productFilter == ProductFilter.ROTATION || productFilter == ProductFilter.LOW_STOCK) {
        state.products.mapNotNull { product ->
            if (product.matchesStockSearch(text) && product.matchesStockFilter(
                    productFilter,
                    now,
                    rotationSubFilter,
                    stockAlertSubFilter,
                    rotationSettings,
                    state.recentSalesMap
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
                        rotationSettings,
                        state.recentSalesMap
                    )
                }
                val parentMatchesFilter = parent.matchesStockFilter(
                    productFilter,
                    now,
                    rotationSubFilter,
                    stockAlertSubFilter,
                    rotationSettings,
                    state.recentSalesMap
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
                            rotationSettings,
                            state.recentSalesMap
                        )
                    }
                } else {
                    matchingChildren
                }.sortedBy { it.expirationDate ?: Long.MAX_VALUE }

                StockProductGroup(parent, visibleChildren, allChildren.size)
            }
    }

    val recentSalesMap = state.recentSalesMap
    val filteredProductGroups = remember(
        rawProductGroups,
        productFilter,
        rotationSubFilter,
        stockAlertSubFilter,
        now,
        rotationSettings,
        recentSalesMap
    ) {
        when (productFilter) {
            ProductFilter.ROTATION -> rawProductGroups.sortedWith(
                compareBy<StockProductGroup> {
                    it.parent.urgencyLevel(
                        now,
                        rotationSettings,
                        recentSalesMap[it.parent.id]
                    )
                }
                    .thenByDescending {
                        it.parent.dailyProfitImpact(
                            now,
                            rotationSettings,
                            recentSalesMap[it.parent.id]
                        )
                    }
                    .thenByDescending { it.parent.salesMarginPercent() }
                    .thenByDescending {
                        it.parent.salesPerDay(
                            now,
                            rotationSettings,
                            recentSalesMap[it.parent.id]
                        )
                    }
            )

            ProductFilter.LOW_STOCK -> rawProductGroups.sortedWith(
                compareBy<StockProductGroup> { it.parent.stockLevel(settings = rotationSettings) }
                    .thenBy {
                        it.parent.urgencyLevel(
                            now,
                            rotationSettings,
                            recentSalesMap[it.parent.id]
                        )
                    }
                    .thenByDescending {
                        it.parent.dailyProfitImpact(
                            now,
                            rotationSettings,
                            recentSalesMap[it.parent.id]
                        )
                    }
                    .thenByDescending { it.parent.salesMarginPercent() }
                    .thenByDescending {
                        it.parent.salesPerDay(
                            now,
                            rotationSettings,
                            recentSalesMap[it.parent.id]
                        )
                    }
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
                onOpenNavigationSheet = { showNavSheet = true }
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Catálogo de Productos",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val productsWithPhotos = remember(state.products) {
                        state.products.filter { !it.imageUrl.isNullOrBlank() }
                    }
                    if (productsWithPhotos.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                selectedProductIds = productsWithPhotos.map { it.id }.toSet()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Sel. con foto (${productsWithPhotos.size})",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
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
                                        ProductFilter.WITH_PHOTOS -> "Con fotos"
                                        ProductFilter.GROUPED -> "Grupos"
                                        ProductFilter.EXPIRED -> "Vencidos"
                                        ProductFilter.EXPIRING_SOON -> "Vencen < 15 dias"
                                        ProductFilter.ROTATION -> "Rotación"
                                        ProductFilter.PRICE_REVIEW -> "Revisar precio"
                                        ProductFilter.LOW_STOCK -> "Alertas de stock"
                                        ProductFilter.ESSENTIAL -> "Indispensables"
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
                    val parentCandidates = remember(state.products, selectedProductIds) {
                        state.products.filter {
                            it.parentId.isNullOrBlank() && it.id !in selectedProductIds
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "${selectedProductIds.size} sel.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    enabled = !state.loading,
                                    onClick = { showFlyerDialog = true },
                                    contentPadding = PaddingValues(
                                        horizontal = 10.dp,
                                        vertical = 4.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Crear Flyer",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                if (parentCandidates.isNotEmpty()) {
                                    OutlinedButton(
                                        enabled = !state.loading,
                                        onClick = { showParentBottomSheet = true },
                                        contentPadding = PaddingValues(
                                            horizontal = 10.dp,
                                            vertical = 4.dp
                                        )
                                    ) {
                                        Text(
                                            "Agrupar",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { selectedProductIds = emptySet() },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cancelar selección",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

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
                            productFilter != ProductFilter.ROTATION && productFilter != ProductFilter.LOW_STOCK && (group.parent.isParent || group.childCount > 0)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProductItem(
                                product = group.parent,
                                isGroup = isParentOrGroup,
                                selected = group.parent.id in selectedProductIds,
                                selectionEnabled = true,
                                onSelectionChange = { checked ->
                                    selectedProductIds = if (checked) {
                                        selectedProductIds + group.parent.id
                                    } else {
                                        selectedProductIds - group.parent.id
                                    }
                                },
                                canDelete = group.childCount == 0,
                                isExpanded = isGroupExpanded,
                                rotationSettings = rotationSettings,
                                recentSales = state.recentSalesMap[group.parent.id],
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
                                            recentSales = state.recentSalesMap[variation.id],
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
    }

    if (showNavSheet) {
        AppNavigationBottomSheet(
            sheetState = sheetState,
            onDismissRequest = { showNavSheet = false },
            onNavigate = { nav -> navigateTo(nav) }
        )
    }

    if (showFlyerDialog) {
        val flyerProducts = remember(state.products, selectedProductIds) {
            state.products.filter { it.id in selectedProductIds }
        }
        FlyerPreviewDialog(
            selectedProducts = flyerProducts,
            onDismiss = { showFlyerDialog = false }
        )
    }
}