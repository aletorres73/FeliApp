package com.feliapp.ui.screens.finance

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.DiscountType
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseItem
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.PurchaseType
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.dailyProfitImpact
import com.feliapp.domain.model.product.salesMarginPercent
import com.feliapp.domain.model.product.salesPerDay
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.model.product.urgencyLevel
import com.feliapp.ui.viewmodel.FinanceViewModel
import kotlin.math.round

enum class PurchasesViewMode {
    SUPPLIER_LIST,
    PURCHASE_NEW,
    PURCHASE_HISTORY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchasesScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    var viewMode by remember { mutableStateOf(PurchasesViewMode.SUPPLIER_LIST) }
    var supplierSearchQuery by remember { mutableStateOf("") }
    var productSearchQuery by remember { mutableStateOf("") }

    // BottomSheet controls
    var showSupplierBottomSheet by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var productForItem by remember { mutableStateOf<Product?>(null) }
    var showPaymentFor by remember { mutableStateOf<Purchase?>(null) }
    var showQuoteFor by remember { mutableStateOf<Purchase?>(null) }
    var showReceiveFor by remember { mutableStateOf<Purchase?>(null) }
    var showDetailModalFor by remember { mutableStateOf<Purchase?>(null) }
    var showDeleteConfirmFor by remember { mutableStateOf<Purchase?>(null) }
    var showCostReviewFor by remember { mutableStateOf<Pair<Purchase, Long>?>(null) }

    LaunchedEffect(Unit) { viewModel.loadPurchases() }

    LaunchedEffect(state.message) {
        if (state.message == "Compra confirmada y stock actualizado." || state.message == "Borrador de compra guardado.") {
            if (viewMode == PurchasesViewMode.PURCHASE_NEW) {
                viewMode = PurchasesViewMode.PURCHASE_HISTORY
            }
        }
    }

    val rotationSettings = state.rotationSettings
    val now = System.currentTimeMillis()

    val filteredSuppliers = remember(state.suppliers, supplierSearchQuery) {
        if (supplierSearchQuery.isBlank()) state.suppliers
        else state.suppliers.filter { supplier ->
            supplier.name.contains(supplierSearchQuery, ignoreCase = true) ||
                    supplier.contact.contains(supplierSearchQuery, ignoreCase = true)
        }
    }

    val selectedSupplier = state.selectedSupplier
    val allActiveProducts = remember(state.products) { state.products.filter(Product::active) }

    val supplierProducts = remember(allActiveProducts, selectedSupplier?.id) {
        val suppId = selectedSupplier?.id.orEmpty()
        if (suppId.isBlank()) {
            allActiveProducts
        } else {
            val linked = allActiveProducts.filter { it.lastSupplierId == suppId }
            if (linked.isNotEmpty()) linked else allActiveProducts
        }
    }

    val productSuggestions = remember(allActiveProducts, productSearchQuery) {
        val q = productSearchQuery.trim()
        if (q.isBlank()) emptyList()
        else allActiveProducts.filter {
            it.article.contains(q, ignoreCase = true) ||
                    it.branch.contains(q, ignoreCase = true) ||
                    it.id.contains(q, ignoreCase = true)
        }.take(8)
    }

    val cartItems = state.draftItems
    val itemsSubtotal = cartItems.sumOf { it.subtotal }
    val totalDiscountAmount = calculateDiscountAmount(
        itemsSubtotal,
        state.draftTotalDiscountType,
        state.draftTotalDiscountValue.toDoubleOrNull() ?: 0.0
    )
    val cartTotal = (itemsSubtotal - totalDiscountAmount).coerceAtLeast(0.0)

    val draftCash = state.draftCashPayment.toDoubleOrNull() ?: 0.0
    val draftTransfer = state.draftTransferPayment.toDoubleOrNull() ?: 0.0
    val draftCard = state.draftCardPayment.toDoubleOrNull() ?: 0.0
    val draftQr = state.draftQrPayment.toDoubleOrNull() ?: 0.0

    val draftPaymentMethods = remember(draftCash, draftTransfer, draftCard, draftQr) {
        listOf(
            PaymentMethod(PaymentType.CASH, draftCash),
            PaymentMethod(PaymentType.TRANSFER, draftTransfer),
            PaymentMethod(PaymentType.CARD, draftCard),
            PaymentMethod(PaymentType.QR, draftQr)
        ).filter { it.amount > 0.0 }
    }
    val paid = if (state.isDraftMode) 0.0 else draftPaymentMethods.sumOf { it.amount }
    val debt = if (state.isDraftMode) cartTotal else (cartTotal - paid)

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val isSummaryVisible = remember {
        androidx.compose.runtime.derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == "order-summary" }
        }
    }

    FinancePage("Compras y Proveedores", onBack) { modifier ->
        Box(modifier = modifier) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.error != null || state.message != null || state.isLoading) {
                item {
                    FinanceFeedback(state)
                }
            }

            // =========================================================================
            // VISTA 1: LISTA INICIAL DE PROVEEDORES (SUPPLIER_LIST)
            // =========================================================================
            if (viewMode == PurchasesViewMode.SUPPLIER_LIST) {
                item {
                    OutlinedTextField(
                        value = supplierSearchQuery,
                        onValueChange = { supplierSearchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Buscar proveedor") },
                        placeholder = { Text("Escribe nombre o contacto...") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Buscar",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (supplierSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { supplierSearchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Registrados (${filteredSuppliers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Button(
                            onClick = {
                                editingSupplier = null
                                showSupplierBottomSheet = true
                            },
                            shape = MaterialTheme.shapes.large
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Nuevo",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Proveedor")
                        }
                    }
                }

                if (filteredSuppliers.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "No se encontraron proveedores.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Crea un nuevo proveedor para comenzar a registrar sus compras y pedidos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        editingSupplier = null
                                        showSupplierBottomSheet = true
                                    },
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Text("+ Crear Proveedor")
                                }
                            }
                        }
                    }
                }

                items(filteredSuppliers, key = { "supplier-${it.id}" }) { supplier ->
                    SupplierListItemCard(
                        supplier = supplier,
                        onClick = {
                            viewModel.selectSupplier(supplier)
                            viewMode = PurchasesViewMode.PURCHASE_HISTORY
                        },
                        onEdit = {
                            editingSupplier = supplier
                            showSupplierBottomSheet = true
                        }
                    )
                }
            }

            // =========================================================================
            // VISTA 2 / 3: BARRAS Y ACCIONES COMUNES CUANDO HAY PROVEEDOR SELECCIONADO
            // =========================================================================
            if (viewMode != PurchasesViewMode.SUPPLIER_LIST && selectedSupplier != null) {
                item {
                    OutlinedButton(
                        onClick = {
                            viewMode = PurchasesViewMode.SUPPLIER_LIST
                        },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Volver a proveedores", fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    SupplierSummaryCard(
                        supplier = selectedSupplier,
                        onEdit = {
                            editingSupplier = selectedSupplier
                            showSupplierBottomSheet = true
                        }
                    )
                }
            }

            // =========================================================================
            // VISTA 2: FORMULARIO DE NUEVO PEDIDO / COMPRA (PURCHASE_NEW)
            // =========================================================================
            if (viewMode == PurchasesViewMode.PURCHASE_NEW && selectedSupplier != null) {
                if (!state.editingPurchaseId.isNullOrBlank()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(
                                    alpha = 0.25f
                                )
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "✏️ Editando Pedido: ${state.editingPurchaseId}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        "Modifica productos, bultos, cantidades o costos. Al finalizar, guarda o confirma.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.clearDraft() }
                                ) {
                                    Text("✕ Cancelar", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Nueva Compra / Ingreso de Stock",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = { viewMode = PurchasesViewMode.PURCHASE_HISTORY }
                        ) {
                            Text("Ver Historial")
                        }
                    }

                    // BUSCADOR / ESCÁNER RÁPIDO DIRECTO EN PANTALLA
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = productSearchQuery,
                        onValueChange = { productSearchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Buscar o escanear producto...") },
                        placeholder = { Text("Código, marca o artículo...") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (productSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { productSearchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large
                    )

                    // SUGERENCIAS DE AUTOCOMPLETADO DIRECTO
                    if (productSuggestions.isNotEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                productSuggestions.forEach { product ->
                                    val isSupplierHabitual =
                                        selectedSupplier?.id?.isNotBlank() == true && product.lastSupplierId == selectedSupplier.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                addFastProductToDraft(product, viewModel)
                                                productSearchQuery = ""
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (product.branch.isNotBlank()) "${product.article} · ${product.branch}" else product.article,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val currentStockText = if (product.saleWeight) "${
                                                    formatQuantity(product.weight.toDouble())
                                                } kg" else "${product.stock} uds"
                                                Text(
                                                    text = "Stock: $currentStockText · Costo base: ${
                                                        money(
                                                            product.cost.toDouble()
                                                        )
                                                    }",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (isSupplierHabitual) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            "⭐ Habitual",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(
                                                                horizontal = 6.dp,
                                                                vertical = 2.dp
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            "+ Añadir",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                                            alpha = 0.3f
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val candidates = supplierProducts
                                .filter { p -> p.active && p.stockLevel() != StockLevel.OK }
                                .sortedWith(
                                    compareBy<Product> { it.urgencyLevel(now, rotationSettings) }
                                        .thenByDescending {
                                            it.dailyProfitImpact(
                                                now,
                                                rotationSettings
                                            )
                                        }
                                        .thenByDescending { it.salesMarginPercent() }
                                        .thenByDescending { it.salesPerDay(now, rotationSettings) }
                                        .thenBy { it.stockLevel() }
                                )

                            candidates.reversed().forEach { product ->
                                val exists = cartItems.any { it.productId == product.id }
                                if (!exists) {
                                    val daily = product.salesPerDay(now, rotationSettings)
                                    val targetDays = rotationSettings.targetDaysOfStock
                                    val needed = if (product.saleWeight) {
                                        val projectedKg = daily * targetDays
                                        if (projectedKg > 0f) {
                                            maxOf(projectedKg - product.weight, 5.0f).toDouble()
                                        } else {
                                            if (product.weight <= 0f) 5.0 else 0.0
                                        }
                                    } else {
                                        val projectedUnits =
                                            kotlin.math.ceil(daily * targetDays).toInt()
                                        if (projectedUnits > 0) {
                                            maxOf(projectedUnits - product.stock, 5).toDouble()
                                        } else {
                                            if (product.stock <= 0) 10.0 else (5 - product.stock).toDouble()
                                                .coerceAtLeast(1.0)
                                        }
                                    }
                                    if (needed > 0.0) {
                                        val rawCost = roundMoney(product.cost.toDouble())
                                        val costMultiplier = if (product.saleWeight) 10.0 else 1.0
                                        val rawSubtotal =
                                            roundMoney(needed * rawCost * costMultiplier)
                                        viewModel.addDraftItem(
                                            PurchaseItem(
                                                productId = product.id,
                                                article = product.article,
                                                branch = product.branch,
                                                quantity = needed,
                                                saleWeight = product.saleWeight,
                                                unitsPerBulk = product.unitsPerBulk,
                                                bulkCost = product.bulkCost,
                                                unitCost = rawCost,
                                                rawUnitCost = rawCost,
                                                rawSubtotal = rawSubtotal,
                                                discountType = DiscountType.AMOUNT,
                                                discountValue = 0.0,
                                                subtotal = rawSubtotal,
                                                previousCost = product.cost.toDouble()
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text("Cargar sugeridos")
                    }
                }

                // TARJETAS INTERACTIVAS DEL CARRITO CON EDICIÓN DINÁMICA
                items(
                    cartItems,
                    key = { "cart-${it.productId}" }
                ) { item ->
                    val product = state.products.find { it.id == item.productId }
                    val prevCost = product?.cost?.toDouble() ?: item.previousCost
                    InteractiveCartItemCard(
                        item = item,
                        product = product,
                        previousCost = prevCost,
                        onUpdate = { transform ->
                            viewModel.updateDraftItem(
                                item.productId,
                                transform
                            )
                        },
                        onRemove = { viewModel.removeDraftItem(item.productId) }
                    )
                }

                if (cartItems.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Escanea, busca o selecciona un producto para comenzar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(28.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    item(key = "order-summary") {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = 0.35f
                                )
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Resumen de Orden",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (state.isDraftMode) "📝 Pedido" else "📥 Ingreso",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (state.isDraftMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Switch(
                                            checked = state.isDraftMode,
                                            onCheckedChange = { viewModel.setDraftMode(it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = MaterialTheme.colorScheme.tertiary,
                                                checkedTrackColor = MaterialTheme.colorScheme.tertiaryContainer
                                            )
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Subtotal acumulado",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        money(itemsSubtotal),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // DESCUENTO TOTAL DE ORDEN
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Dto total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FilterChip(
                                        selected = state.draftTotalDiscountType == DiscountType.PERCENT,
                                        onClick = { viewModel.setDraftTotalDiscountType(DiscountType.PERCENT) },
                                        label = { Text("%") }
                                    )
                                    FilterChip(
                                        selected = state.draftTotalDiscountType == DiscountType.AMOUNT,
                                        onClick = { viewModel.setDraftTotalDiscountType(DiscountType.AMOUNT) },
                                        label = { Text("$") }
                                    )
                                    OutlinedTextField(
                                        value = state.draftTotalDiscountValue,
                                        onValueChange = { viewModel.setDraftTotalDiscountValue(it) },
                                        label = { Text("Valor dto") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.large
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Total Estimado",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        money(cartTotal),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (state.isDraftMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (!state.isDraftMode) {
                                    Text(
                                        "Desglose de Pago (Efectivo / Transferencia / Tarjeta / QR):",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = state.draftCashPayment,
                                            onValueChange = { viewModel.setDraftCashPayment(it) },
                                            label = { Text("Efectivo") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = MaterialTheme.shapes.large
                                        )
                                        OutlinedTextField(
                                            value = state.draftTransferPayment,
                                            onValueChange = { viewModel.setDraftTransferPayment(it) },
                                            label = { Text("Transferencia") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = MaterialTheme.shapes.large
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = state.draftCardPayment,
                                            onValueChange = { viewModel.setDraftCardPayment(it) },
                                            label = { Text("Tarjeta") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = MaterialTheme.shapes.large
                                        )
                                        OutlinedTextField(
                                            value = state.draftQrPayment,
                                            onValueChange = { viewModel.setDraftQrPayment(it) },
                                            label = { Text("QR") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = MaterialTheme.shapes.large
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Pago Abonado Total",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            money(paid),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Saldo restante",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            money(debt),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (debt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        val activePurchase = buildPurchaseObject(
                                            docId = state.editingPurchaseId
                                                ?: "PUR-${System.currentTimeMillis()}",
                                            supplierId = selectedSupplier.id,
                                            items = cartItems,
                                            totalDiscountType = state.draftTotalDiscountType,
                                            totalDiscountValue = state.draftTotalDiscountValue.toDoubleOrNull()
                                                ?: 0.0,
                                            total = cartTotal,
                                            isDraft = state.isDraftMode,
                                            paid = paid,
                                            paymentMethods = draftPaymentMethods
                                        )
                                        showQuoteFor = activePurchase
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.Share,
                                        contentDescription = "Compartir",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Compartir Pedido / Cotización",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Button(
                                    enabled = !state.isActionInProgress,
                                    onClick = {
                                        val purchaseToConfirm = buildPurchaseObject(
                                            docId = state.editingPurchaseId
                                                ?: "PUR-${System.currentTimeMillis()}",
                                            supplierId = selectedSupplier.id,
                                            items = cartItems,
                                            totalDiscountType = state.draftTotalDiscountType,
                                            totalDiscountValue = state.draftTotalDiscountValue.toDoubleOrNull()
                                                ?: 0.0,
                                            total = cartTotal,
                                            isDraft = state.isDraftMode,
                                            paid = paid,
                                            paymentMethods = draftPaymentMethods
                                        )
                                        if (state.isDraftMode) {
                                            viewModel.savePurchaseDraft(purchaseToConfirm)
                                        } else {
                                            val hasCostChanges = cartItems.any { item ->
                                                val old =
                                                    state.products.find { it.id == item.productId }
                                                old != null && kotlin.math.abs(old.cost.toDouble() - item.unitCost) > 0.001
                                            }
                                            if (hasCostChanges) {
                                                showCostReviewFor = Pair(
                                                    purchaseToConfirm,
                                                    System.currentTimeMillis()
                                                )
                                            } else {
                                                viewModel.confirmPurchase(purchaseToConfirm)
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large
                                ) {
                                    Text(if (state.isDraftMode) "💾 Guardar Pedido" else "📥 Confirmar Ingreso")
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // VISTA 3: HISTORIAL DE PEDIDOS CON PAGINACIÓN (PURCHASE_HISTORY)
            // =========================================================================
            if (viewMode == PurchasesViewMode.PURCHASE_HISTORY && selectedSupplier != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Historial de Pedidos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = {
                                viewModel.clearDraft()
                                viewMode = PurchasesViewMode.PURCHASE_NEW
                            }
                        ) {
                            Text("+ Nuevo Pedido")
                        }
                    }
                }

                val supplierPurchases = state.supplierPurchases

                if (supplierPurchases.isEmpty() && !state.isLoading) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "Todavía no hay compras registradas para este proveedor.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        viewModel.clearDraft()
                                        viewMode = PurchasesViewMode.PURCHASE_NEW
                                    },
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Text("Crear Primer Pedido")
                                }
                            }
                        }
                    }
                }

                items(supplierPurchases, key = { "purchase-${it.docId}" }) { purchase ->
                    PurchaseHistoryCard(
                        purchase = purchase,
                        isBeingEdited = state.editingPurchaseId == purchase.docId,
                        busy = state.isActionInProgress,
                        onViewDetail = {
                            if (purchase.status == PurchaseStatus.DRAFT) {
                                showQuoteFor = purchase
                            } else {
                                showDetailModalFor = purchase
                            }
                        },
                        onResume = {
                            viewModel.loadPurchaseForEditing(purchase)
                            viewMode = PurchasesViewMode.PURCHASE_NEW
                        },
                        onReceive = {
                            showReceiveFor = purchase
                        },
                        onPay = { showPaymentFor = purchase }
                    )
                }

                if (state.hasMoreSupplierPurchases) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.loadMoreSupplierPurchases(selectedSupplier.id)
                                },
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth(0.8f)
                            ) {
                                Text("Cargar más pedidos")
                            }
                        }
                    }
                }
            }
            } // Cierra LazyColumn

            androidx.compose.animation.AnimatedVisibility(
                visible = viewMode == PurchasesViewMode.PURCHASE_NEW && cartItems.isNotEmpty() && !isSummaryVisible.value,
                enter = androidx.compose.animation.slideInVertically(initialOffsetY = { it }),
                exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Estimado",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = money(cartTotal),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (state.isDraftMode) "📝 Pedido" else "📥 Ingreso",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = state.isDraftMode,
                                onCheckedChange = { viewModel.setDraftMode(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.tertiary,
                                    checkedTrackColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        } // Cierra Box
    } // Cierra FinancePage

// =========================================================================
// BOTTOM SHEETS DE LA PANTALLA
// =========================================================================

    if (showSupplierBottomSheet) {
        SupplierBottomSheet(
            supplier = editingSupplier,
            onDismiss = { showSupplierBottomSheet = false },
            onSave = { name, contact ->
                viewModel.saveSupplier(
                    Supplier(
                        id = editingSupplier?.id.orEmpty(),
                        name = name,
                        contact = contact,
                        currentBalance = editingSupplier?.currentBalance ?: 0.0
                    )
                )
                showSupplierBottomSheet = false
            }
        )
    }



    showQuoteFor?.let { purchase ->
        val supp = state.suppliers.find { it.id == purchase.supplierId } ?: selectedSupplier
        PurchaseQuoteBottomSheet(
            purchase = purchase,
            supplierName = supp?.name.orEmpty(),
            supplierContact = supp?.contact.orEmpty(),
            busy = state.isActionInProgress,
            onDismiss = { showQuoteFor = null },
            onEditInScreen = if (purchase.status == PurchaseStatus.DRAFT) {
                {
                    viewModel.loadPurchaseForEditing(purchase)
                    viewMode = PurchasesViewMode.PURCHASE_NEW
                    showQuoteFor = null
                }
            } else null,
            onOpenReceive = if (purchase.status == PurchaseStatus.DRAFT) {
                {
                    showQuoteFor = null
                    showReceiveFor = purchase
                }
            } else null,
            onDeleteDraft = if (purchase.status == PurchaseStatus.DRAFT && state.purchases.any { it.docId == purchase.docId }) {
                {
                    showQuoteFor = null
                    showDeleteConfirmFor = purchase
                }
            } else null
        )
    }

    showReceiveFor?.let { purchase ->
        val supp = state.suppliers.find { it.id == purchase.supplierId } ?: selectedSupplier
        PurchaseDetailBottomSheet(
            purchase = purchase,
            supplierName = supp?.name.orEmpty(),
            busy = state.isActionInProgress,
            onDismiss = { showReceiveFor = null },
            onConfirmReceive = { initialPaid, paymentMethods, selectedDate ->
                val purchaseToConfirm = purchase.copy(
                    status = PurchaseStatus.RECEIVED,
                    payed = initialPaid,
                    debt = purchase.total - initialPaid,
                    paymentMethod = paymentMethods.ifEmpty { null },
                    receivedAt = selectedDate
                )
                val hasCostChanges = purchase.items.any { item ->
                    val old = state.products.find { it.id == item.productId }
                    old != null && kotlin.math.abs(old.cost.toDouble() - item.unitCost) > 0.001
                }
                showReceiveFor = null
                if (hasCostChanges) {
                    showCostReviewFor = Pair(purchaseToConfirm, selectedDate)
                } else {
                    viewModel.confirmPurchase(purchaseToConfirm)
                }
            },
            onRegisterPayment = null,
            onEditInScreen = {
                viewModel.loadPurchaseForEditing(purchase)
                viewMode = PurchasesViewMode.PURCHASE_NEW
                showReceiveFor = null
            }
        )
    }

    showCostReviewFor?.let { (purchaseToConfirm, paymentDate) ->
        val changedItems = purchaseToConfirm.items.mapNotNull { item ->
            val old = state.products.find { it.id == item.productId }
            if (old != null && kotlin.math.abs(old.cost.toDouble() - item.unitCost) > 0.001) {
                Pair(item, old.cost.toDouble())
            } else null
        }
        CostReviewBottomSheet(
            changedItems = changedItems,
            onDismiss = { showCostReviewFor = null },
            onConfirm = {
                viewModel.confirmPurchase(purchaseToConfirm.copy(receivedAt = paymentDate))
                showCostReviewFor = null
            }
        )
    }

    showDetailModalFor?.let { purchase ->
        val supp = state.suppliers.find { it.id == purchase.supplierId } ?: selectedSupplier
        PurchaseDetailBottomSheet(
            purchase = purchase,
            supplierName = supp?.name.orEmpty(),
            busy = state.isActionInProgress,
            onDismiss = { showDetailModalFor = null },
            onConfirmReceive = null,
            onRegisterPayment = { amount, methods, selectedDate ->
                viewModel.registerPurchasePayment(
                    purchase.docId,
                    purchase.supplierId,
                    amount,
                    methods,
                    selectedDate
                )
                showDetailModalFor = null
            }
        )
    }

    showPaymentFor?.let { purchase ->
        PurchasePaymentBottomSheet(
            purchase = purchase,
            busy = state.isActionInProgress,
            onDismiss = { showPaymentFor = null },
            onPay = { amount, methods ->
                viewModel.registerPurchasePayment(
                    purchase.docId,
                    purchase.supplierId,
                    amount,
                    methods
                )
                showPaymentFor = null
            }
        )
    }

    showDeleteConfirmFor?.let { purchase ->
        DeleteDraftConfirmBottomSheet(
            purchase = purchase,
            onDismiss = { showDeleteConfirmFor = null },
            onConfirmDelete = {
                viewModel.deletePurchaseDraft(purchase.docId)
                showDeleteConfirmFor = null
            }
        )
    }
}

private fun roundMoney(v: Double): Double = round(v * 100.0) / 100.0

private fun formatInputNumber(value: Double?): String {
    if (value == null || value == 0.0) return "0"
    val rounded = round(value * 100.0) / 100.0
    return if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
}

// =========================================================================
// TARJETA INTERACTIVA DE ÍTEM DEL CARRITO CON EDICIÓN DIRECTA Y STEPPERS
// =========================================================================

@Composable
private fun NumericStepperField(
    value: Double,
    onValueChange: (Double) -> Unit,
    label: String,
    step: Double = 1.0,
    minVal: Double = 0.0,
    modifier: Modifier = Modifier
) {
    var textState by remember { mutableStateOf(formatInputNumber(value)) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        if (!isFocused) {
            textState = formatInputNumber(value)
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        FilledIconButton(
            onClick = {
                val newVal = (value - step).coerceAtLeast(minVal)
                val rounded = roundMoney(newVal)
                textState = formatInputNumber(rounded)
                onValueChange(rounded)
            },
            enabled = value > minVal,
            modifier = Modifier.size(28.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = "Restar $label",
                modifier = Modifier.size(14.dp)
            )
        }

        OutlinedTextField(
            value = textState,
            onValueChange = { input ->
                textState = input
                val normalized = input.replace(',', '.').trim()
                if (normalized.isEmpty()) {
                    onValueChange(0.0)
                } else {
                    val parsed = normalized.toDoubleOrNull()
                    if (parsed != null && parsed >= minVal) {
                        onValueChange(roundMoney(parsed))
                    }
                }
            },
            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (!focusState.isFocused) {
                        textState = formatInputNumber(value)
                    }
                },
            shape = MaterialTheme.shapes.medium,
            textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center)
        )

        FilledIconButton(
            onClick = {
                val newVal = value + step
                val rounded = roundMoney(newVal)
                textState = formatInputNumber(rounded)
                onValueChange(rounded)
            },
            modifier = Modifier.size(28.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Sumar $label",
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun InteractiveCartItemCard(
    item: PurchaseItem,
    product: Product? = null,
    previousCost: Double? = null,
    onUpdate: ((PurchaseItem) -> PurchaseItem) -> Unit,
    onRemove: () -> Unit
) {
    val isBulk = item.purchaseType == PurchaseType.BULK

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (item.branch.isNotBlank()) {
                        Text(
                            item.branch.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        item.article,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val displayPreviousCost = previousCost ?: item.previousCost
                    val currentStockText = product?.let { p ->
                        if (p.saleWeight) "${formatQuantity(p.weight.toDouble())} kg" else "${p.stock} uds"
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentStockText != null) {
                            Text(
                                "Stock actual: $currentStockText",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (displayPreviousCost != null && displayPreviousCost > 0.0) {
                            Text(
                                "· Costo ant. u.: ${money(displayPreviousCost)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Default.Clear,
                        contentDescription = "Quitar",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            // CONMUTADOR POR UNIDAD / POR BULTO
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isBulk,
                    onClick = {
                        onUpdate { current ->
                            val rawCost = roundMoney(current.rawUnitCost)
                            val qty = 1.0
                            val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                            val rawSub = roundMoney(qty * rawCost * costMultiplier)
                            val sub = roundMoney(
                                (rawSub - calculateDiscountAmount(
                                    rawSub,
                                    current.discountType,
                                    current.discountValue
                                )).coerceAtLeast(0.0)
                            )
                            current.copy(
                                purchaseType = PurchaseType.UNIT,
                                bulks = 0.0,
                                bulkCost = null,
                                quantity = qty,
                                unitCost = if (qty > 0) roundMoney(sub / (qty * costMultiplier)) else rawCost,
                                rawSubtotal = rawSub,
                                subtotal = sub
                            )
                        }
                    },
                    label = { Text("Por Unidad") }
                )
                FilterChip(
                    selected = isBulk,
                    onClick = {
                        onUpdate { current ->
                            val units = current.unitsPerBulk ?: 1
                            val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                            val bCost =
                                roundMoney(
                                    current.bulkCost
                                        ?: (current.rawUnitCost * units * costMultiplier)
                                )
                            val bulks = 1.0
                            val qty = bulks * units
                            val rawSub = roundMoney(bulks * bCost)
                            val rawCost =
                                if (units > 0) roundMoney(bCost / (units * costMultiplier)) else current.rawUnitCost
                            val sub = roundMoney(
                                (rawSub - calculateDiscountAmount(
                                    rawSub,
                                    current.discountType,
                                    current.discountValue
                                )).coerceAtLeast(0.0)
                            )
                            current.copy(
                                purchaseType = PurchaseType.BULK,
                                bulks = bulks,
                                bulkCost = bCost,
                                quantity = qty,
                                rawUnitCost = rawCost,
                                unitCost = if (qty > 0) roundMoney(sub / (qty * costMultiplier)) else rawCost,
                                rawSubtotal = rawSub,
                                subtotal = sub
                            )
                        }
                    },
                    label = { Text("Por Bulto") }
                )
            }

            if (isBulk) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericStepperField(
                            value = (item.unitsPerBulk ?: 1).toDouble(),
                            onValueChange = { valNum ->
                                val units = valNum.toInt().coerceAtLeast(1)
                                onUpdate { current ->
                                    val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                                    val bulks = current.bulks
                                    val bCost =
                                        roundMoney(
                                            current.bulkCost
                                                ?: (current.rawUnitCost * units * costMultiplier)
                                        )
                                    val qty = bulks * units
                                    val rawSub = roundMoney(bulks * bCost)
                                    val rawCost =
                                        if (units > 0) roundMoney(bCost / (units * costMultiplier)) else current.rawUnitCost
                                    val sub = roundMoney(
                                        (rawSub - calculateDiscountAmount(
                                            rawSub,
                                            current.discountType,
                                            current.discountValue
                                        )).coerceAtLeast(0.0)
                                    )
                                    current.copy(
                                        unitsPerBulk = units,
                                        quantity = qty,
                                        rawUnitCost = rawCost,
                                        rawSubtotal = rawSub,
                                        subtotal = sub,
                                        unitCost = if (qty > 0) roundMoney(sub / (qty * costMultiplier)) else rawCost
                                    )
                                }
                            },
                            label = "U/Bulto",
                            step = 1.0,
                            minVal = 1.0,
                            modifier = Modifier.weight(1f)
                        )

                        NumericStepperField(
                            value = item.bulks,
                            onValueChange = { bulks ->
                                onUpdate { current ->
                                    val units = current.unitsPerBulk ?: 1
                                    val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                                    val bCost =
                                        roundMoney(
                                            current.bulkCost
                                                ?: (current.rawUnitCost * units * costMultiplier)
                                        )
                                    val qty = bulks * units
                                    val rawSub = roundMoney(bulks * bCost)
                                    val sub = roundMoney(
                                        (rawSub - calculateDiscountAmount(
                                            rawSub,
                                            current.discountType,
                                            current.discountValue
                                        )).coerceAtLeast(0.0)
                                    )
                                    current.copy(
                                        bulks = bulks,
                                        quantity = qty,
                                        rawSubtotal = rawSub,
                                        subtotal = sub,
                                        unitCost = if (qty > 0) roundMoney(sub / (qty * costMultiplier)) else current.rawUnitCost
                                    )
                                }
                            },
                            label = "Bultos",
                            step = 1.0,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    NumericStepperField(
                        value = item.bulkCost ?: 0.0,
                        onValueChange = { bCost ->
                            onUpdate { current ->
                                val units = current.unitsPerBulk ?: 1
                                val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                                val bulks = current.bulks
                                val qty = bulks * units
                                val rawSub = roundMoney(bulks * bCost)
                                val rawCost =
                                    if (units > 0) roundMoney(bCost / (units * costMultiplier)) else 0.0
                                val sub = roundMoney(
                                    (rawSub - calculateDiscountAmount(
                                        rawSub,
                                        current.discountType,
                                        current.discountValue
                                    )).coerceAtLeast(0.0)
                                )
                                current.copy(
                                    bulkCost = bCost,
                                    rawUnitCost = rawCost,
                                    rawSubtotal = rawSub,
                                    subtotal = sub,
                                    unitCost = if (qty > 0) roundMoney(sub / (qty * costMultiplier)) else rawCost
                                )
                            }
                        },
                        label = "Costo x bulto",
                        step = 100.0,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericStepperField(
                        value = item.quantity,
                        onValueChange = { qty ->
                            onUpdate { current ->
                                val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                                val rawSub = roundMoney(qty * current.rawUnitCost * costMultiplier)
                                val sub = roundMoney(
                                    (rawSub - calculateDiscountAmount(
                                        rawSub,
                                        current.discountType,
                                        current.discountValue
                                    )).coerceAtLeast(0.0)
                                )
                                current.copy(
                                    quantity = qty,
                                    rawSubtotal = rawSub,
                                    subtotal = sub,
                                    unitCost = if (qty > 0) roundMoney(sub / (qty * costMultiplier)) else current.rawUnitCost
                                )
                            }
                        },
                        label = if (item.saleWeight) "Cant. (kg)" else "Cantidad",
                        step = if (item.saleWeight) 0.5 else 1.0,
                        modifier = Modifier.weight(1f)
                    )

                    NumericStepperField(
                        value = item.rawUnitCost,
                        onValueChange = { rawCost ->
                            onUpdate { current ->
                                val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                                val rawSub = roundMoney(current.quantity * rawCost * costMultiplier)
                                val sub = roundMoney(
                                    (rawSub - calculateDiscountAmount(
                                        rawSub,
                                        current.discountType,
                                        current.discountValue
                                    )).coerceAtLeast(0.0)
                                )
                                current.copy(
                                    rawUnitCost = rawCost,
                                    rawSubtotal = rawSub,
                                    subtotal = sub,
                                    unitCost = if (current.quantity > 0) roundMoney(sub / (current.quantity * costMultiplier)) else rawCost
                                )
                            }
                        },
                        label = "Costo unitario",
                        step = 100.0,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // CONTROLES DE DESCUENTO POR ÍTEM (% / $)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Descuento:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilterChip(
                    selected = item.discountType == DiscountType.PERCENT,
                    onClick = {
                        onUpdate { current ->
                            val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                            val sub = (current.rawSubtotal - calculateDiscountAmount(
                                current.rawSubtotal,
                                DiscountType.PERCENT,
                                current.discountValue
                            )).coerceAtLeast(0.0)
                            current.copy(
                                discountType = DiscountType.PERCENT,
                                subtotal = sub,
                                unitCost = if (current.quantity > 0) sub / (current.quantity * costMultiplier) else current.rawUnitCost
                            )
                        }
                    },
                    label = { Text("%") }
                )
                FilterChip(
                    selected = item.discountType == DiscountType.AMOUNT,
                    onClick = {
                        onUpdate { current ->
                            val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                            val sub = (current.rawSubtotal - calculateDiscountAmount(
                                current.rawSubtotal,
                                DiscountType.AMOUNT,
                                current.discountValue
                            )).coerceAtLeast(0.0)
                            current.copy(
                                discountType = DiscountType.AMOUNT,
                                subtotal = sub,
                                unitCost = if (current.quantity > 0) sub / (current.quantity * costMultiplier) else current.rawUnitCost
                            )
                        }
                    },
                    label = { Text("$") }
                )
                NumericStepperField(
                    value = item.discountValue,
                    onValueChange = { dVal ->
                        onUpdate { current ->
                            val costMultiplier = if (current.saleWeight) 10.0 else 1.0
                            val sub = (current.rawSubtotal - calculateDiscountAmount(
                                current.rawSubtotal,
                                current.discountType,
                                dVal
                            )).coerceAtLeast(0.0)
                            current.copy(
                                discountValue = dVal,
                                subtotal = sub,
                                unitCost = if (current.quantity > 0) sub / (current.quantity * costMultiplier) else current.rawUnitCost
                            )
                        }
                    },
                    label = "Valor dto",
                    step = if (item.discountType == DiscountType.PERCENT) 1.0 else 100.0,
                    modifier = Modifier.weight(1f)
                )
            }

            // BANDEROLA DE SUBTOTAL DEL ÍTEM
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Subtotal ítem",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            money(item.subtotal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        "Cantidad total: ${formatQuantity(item.quantity)} ${if (item.saleWeight) "kg" else "uds"} · Costo u. efec: ${
                            money(
                                item.unitCost
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

// =========================================================================
// TARJETAS Y COMPONENTES SECUNDARIOS
// =========================================================================

private fun getSupplierInitials(name: String): String {
    val parts = name.split(" ").filter(String::isNotBlank)
    return when {
        parts.size >= 2 -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "P"
    }
}

@Composable
private fun SupplierListItemCard(
    supplier: Supplier,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val isDebtor = supplier.currentBalance > 0
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = if (isDebtor) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = getSupplierInitials(supplier.name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = supplier.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (supplier.contact.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = supplier.contact,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Saldo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = money(supplier.currentBalance),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDebtor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                val hasCredit = supplier.currentBalance < -0.001
                val badgeText = when {
                    isDebtor -> "DEUDOR"
                    hasCredit -> "A FAVOR"
                    else -> "AL DÍA"
                }

                Surface(
                    shape = CircleShape,
                    color = if (isDebtor) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SupplierSummaryCard(
    supplier: Supplier,
    onEdit: () -> Unit
) {
    val isDebtor = supplier.currentBalance > 0
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isDebtor) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                color = if (isDebtor) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = getSupplierInitials(supplier.name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onError
                            else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = supplier.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (supplier.contact.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer.copy(
                                        alpha = 0.7f
                                    )
                                    else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = supplier.contact,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer.copy(
                                        alpha = 0.8f
                                    )
                                    else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val hasCredit = supplier.currentBalance < -0.001
                    val badgeText = when {
                        isDebtor -> "DEUDOR"
                        hasCredit -> "A FAVOR"
                        else -> "AL DÍA"
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isDebtor) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onError
                            else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            HorizontalDivider(
                color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saldo",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Text(
                    text = money(supplier.currentBalance),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDebtor) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PurchaseHistoryCard(
    purchase: Purchase,
    isBeingEdited: Boolean,
    busy: Boolean,
    onViewDetail: () -> Unit,
    onResume: () -> Unit,
    onReceive: () -> Unit,
    onPay: () -> Unit
) {
    OutlinedCard(
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isBeingEdited) MaterialTheme.colorScheme.tertiaryContainer.copy(
                alpha = 0.2f
            )
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            0.5.dp,
            if (isBeingEdited) MaterialTheme.colorScheme.tertiary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (purchase.docId.isNotBlank()) {
                    Text(
                        purchase.docId,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    dateOnly(purchase.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val itemCount = purchase.items.size
            val totalUnits = purchase.items.sumOf { it.quantity }
            val hasWeight = purchase.items.any { it.saleWeight }
            val unitLabel = if (hasWeight) "kg" else "uds"
            Text(
                "$itemCount art. (${formatQuantity(totalUnits)} $unitLabel)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    money(purchase.total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (purchase.status == PurchaseStatus.DRAFT) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.primary
                )

                if (isBeingEdited) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            "✏️ Editando",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else when (purchase.status) {
                    PurchaseStatus.DRAFT -> {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                "● Borrador",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    PurchaseStatus.RECEIVED -> {
                        if (purchase.debt > 0.0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    "● Pendiente",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    "● Pagada",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    PurchaseStatus.CANCELLED -> {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                "Cancelada",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (purchase.status == PurchaseStatus.DRAFT) {
                    TextButton(
                        enabled = !busy,
                        onClick = onViewDetail,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("👁️ Ver / Compartir", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(4.dp))
                    OutlinedButton(
                        enabled = !busy,
                        onClick = onResume,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("✏️ Editar", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(4.dp))
                    OutlinedButton(
                        enabled = !busy,
                        onClick = onReceive,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            "📥 Recepcionar",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    TextButton(
                        enabled = !busy,
                        onClick = onViewDetail,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("👁️ Ver Detalle", style = MaterialTheme.typography.labelSmall)
                    }
                    if (purchase.debt > 0.0) {
                        Spacer(Modifier.width(4.dp))
                        OutlinedButton(
                            enabled = !busy,
                            onClick = onPay,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(
                                "💳 Abonar",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// MODALES BOTTOM SHEET (CON SOPORTE PARA PAGOS MIXTOS MULTI-MEDIO)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierBottomSheet(
    supplier: Supplier?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(supplier) { mutableStateOf(supplier?.name.orEmpty()) }
    var contact by remember(supplier) { mutableStateOf(supplier?.contact.orEmpty()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (supplier == null) "Nuevo Proveedor" else "Editar Proveedor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider()

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre de la empresa / proveedor") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            OutlinedTextField(
                value = contact,
                onValueChange = { contact = it },
                label = { Text("Teléfono / Contacto") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = name.isNotBlank(),
                    onClick = { onSave(name.trim(), contact.trim()) },
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseQuoteBottomSheet(
    purchase: Purchase,
    supplierName: String,
    supplierContact: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onEditInScreen: (() -> Unit)?,
    onOpenReceive: (() -> Unit)?,
    onDeleteDraft: (() -> Unit)?
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isDraft = purchase.status == PurchaseStatus.DRAFT
    val textToShare =
        remember(purchase, supplierName) { generateWhatsAppText(purchase, supplierName) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (isDraft) "Pedido / Cotización" else "Detalle de Compra",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isDraft) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                if (isDraft) "BORRADOR" else "RECIBIDO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDraft) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        "${if (supplierName.isNotBlank()) "Proveedor: $supplierName · " else ""}Fecha: ${
                            dateOnly(
                                purchase.createdAt
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(purchase.items, key = { "item-${it.productId}" }) { item ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            val itemTitle =
                                if (item.branch.isNotBlank()) "[${item.branch.uppercase()}] ${item.article}" else item.article
                            Text(
                                itemTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (item.purchaseType == PurchaseType.BULK) {
                                val unitsPerBulk = item.unitsPerBulk ?: 1
                                val bulkCost = item.bulkCost ?: (item.unitCost * unitsPerBulk)
                                Text(
                                    "Por Bulto: ${formatQuantity(item.bulks)} bultos (${unitsPerBulk} u/bulto)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Costo x bulto: ${money(bulkCost)} (Unit: ${money(item.unitCost)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    "Cantidad: ${formatQuantity(item.quantity)} ${if (item.saleWeight) "kg" else "uds"} · Costo unitario: ${
                                        money(
                                            item.unitCost
                                        )
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "Subtotal: ${money(item.subtotal)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Total Estimado:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    money(purchase.total),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        shareViaWhatsApp(context, supplierContact, textToShare)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("💬 Compartir por WhatsApp Directo", fontWeight = FontWeight.Bold)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            shareViaShareSheet(
                                context,
                                textToShare,
                                "Compartir Pedido con $supplierName"
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text("📤 Otras Apps")
                    }

                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(textToShare))
                            Toast.makeText(
                                context,
                                "¡Texto copiado al portapapeles!",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text("📋 Copiar Texto")
                    }
                }

                if (isDraft) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        onEditInScreen?.let {
                            OutlinedButton(
                                onClick = it,
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.large
                            ) { Text("✏️ Editar") }
                        }
                        onOpenReceive?.let {
                            Button(
                                onClick = it,
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.large
                            ) { Text("📥 Recepcionar") }
                        }
                    }
                    onDeleteDraft?.let {
                        TextButton(
                            onClick = it,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("🗑️ Eliminar Borrador", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// BOTTOM SHEET CON SOPORTE COMPLETO PARA PAGOS MIXTOS (Efectivo, Transferencia, Tarjeta, QR)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseDetailBottomSheet(
    purchase: Purchase,
    supplierName: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReceive: ((Double, List<PaymentMethod>, Long) -> Unit)?,
    onRegisterPayment: ((Double, List<PaymentMethod>, Long) -> Unit)?,
    onEditInScreen: (() -> Unit)? = null
) {
    val isDraft = purchase.status == PurchaseStatus.DRAFT
    val hasPendingDebt = purchase.debt > 0.0

    var cashAmountText by remember(purchase.docId) { mutableStateOf("") }
    var transferAmountText by remember(purchase.docId) { mutableStateOf("") }
    var cardAmountText by remember(purchase.docId) { mutableStateOf("") }
    var qrAmountText by remember(purchase.docId) { mutableStateOf("") }
    var paymentDate by remember(purchase.docId) { mutableStateOf(System.currentTimeMillis()) }

    val cash = cashAmountText.toDoubleOrNull() ?: 0.0
    val transfer = transferAmountText.toDoubleOrNull() ?: 0.0
    val card = cardAmountText.toDoubleOrNull() ?: 0.0
    val qr = qrAmountText.toDoubleOrNull() ?: 0.0

    val totalPaymentCalculated = cash + transfer + card + qr
    val targetTotal = if (isDraft) purchase.total else purchase.debt

    val paymentMethods = remember(cash, transfer, card, qr) {
        listOf(
            PaymentMethod(PaymentType.CASH, cash),
            PaymentMethod(PaymentType.TRANSFER, transfer),
            PaymentMethod(PaymentType.CARD, card),
            PaymentMethod(PaymentType.QR, qr)
        ).filter { it.amount > 0.0 }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val modalTitle = when {
        isDraft -> "Recepcionar Pedido a Stock"
        hasPendingDebt -> "Abonar Saldo de Compra"
        else -> "Detalle de Compra"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                modalTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${if (supplierName.isNotBlank()) "Proveedor: $supplierName · " else ""}ID: ${purchase.docId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            if (isDraft && onEditInScreen != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "💡 ¿Deseas modificar ítems antes de ingresar?",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onEditInScreen) {
                            Text("✏️ Editar en Pantalla")
                        }
                    }
                }
            }

            Text(
                "Artículos del pedido (${purchase.items.size}):",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(purchase.items, key = { "detail-item-${it.productId}" }) { item ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            val itemTitle =
                                if (item.branch.isNotBlank()) "[${item.branch.uppercase()}] ${item.article}" else item.article
                            Text(
                                itemTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (item.purchaseType == PurchaseType.BULK) {
                                val unitsPerBulk = item.unitsPerBulk ?: 1
                                val bulkCost = item.bulkCost ?: (item.unitCost * unitsPerBulk)
                                Text(
                                    "Por Bulto: ${formatQuantity(item.bulks)} bultos (${unitsPerBulk} u/bulto) · Costo bulto: ${
                                        money(
                                            bulkCost
                                        )
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    "Cantidad: ${formatQuantity(item.quantity)} ${if (item.saleWeight) "kg" else "uds"} · Costo unitario: ${
                                        money(
                                            item.unitCost
                                        )
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "Subtotal: ${money(item.subtotal)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Total Compra",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    money(purchase.total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (!isDraft) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Monto pagado", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        money(purchase.payed),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Saldo pendiente", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        money(purchase.debt),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (purchase.debt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (!isDraft && !hasPendingDebt) {
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Button(onClick = onDismiss, shape = MaterialTheme.shapes.large) {
                        Text("Cerrar")
                    }
                }
            } else {
                Text(
                    "Desglose de Pago (Efectivo / Transferencia / Tarjeta / QR):",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cashAmountText,
                        onValueChange = { cashAmountText = it },
                        label = { Text("Efectivo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                    OutlinedTextField(
                        value = transferAmountText,
                        onValueChange = { transferAmountText = it },
                        label = { Text("Transferencia") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cardAmountText,
                        onValueChange = { cardAmountText = it },
                        label = { Text("Tarjeta") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                    OutlinedTextField(
                        value = qrAmountText,
                        onValueChange = { qrAmountText = it },
                        label = { Text("QR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Total Abonado Ahora:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        money(totalPaymentCalculated),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val remainingDebt = targetTotal - totalPaymentCalculated
                Text(
                    "Saldo: ${money(remainingDebt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (remainingDebt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !busy && totalPaymentCalculated >= 0.0 && (isDraft || totalPaymentCalculated > 0.0),
                        onClick = {
                            if (isDraft) {
                                onConfirmReceive?.invoke(
                                    totalPaymentCalculated,
                                    paymentMethods,
                                    paymentDate
                                )
                            } else {
                                onRegisterPayment?.invoke(
                                    totalPaymentCalculated,
                                    paymentMethods,
                                    paymentDate
                                )
                            }
                        },
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text(if (isDraft) "Confirmar Recepción e Ingresar" else "Registrar Pago")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CostReviewBottomSheet(
    changedItems: List<Pair<PurchaseItem, Double>>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Revisión de Cambios de Costo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider()

            Text(
                "El costo unitario cambió en ${changedItems.size} producto(s). El precio de venta actual se conservará para ajuste manual.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(changedItems, key = { it.first.productId }) { (item, oldCost) ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.article,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.branch.isNotBlank()) {
                                    Text(
                                        item.branch,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                "${money(oldCost)} → ${money(item.unitCost)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onConfirm, shape = MaterialTheme.shapes.large) {
                    Text("Confirmar Ingreso a Stock")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchasePaymentBottomSheet(
    purchase: Purchase,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPay: (Double, List<PaymentMethod>) -> Unit
) {
    var cashText by remember(purchase.docId) { mutableStateOf("") }
    var transferText by remember(purchase.docId) { mutableStateOf("") }
    var cardText by remember(purchase.docId) { mutableStateOf("") }
    var qrText by remember(purchase.docId) { mutableStateOf("") }

    val cash = cashText.toDoubleOrNull() ?: 0.0
    val transfer = transferText.toDoubleOrNull() ?: 0.0
    val card = cardText.toDoubleOrNull() ?: 0.0
    val qr = qrText.toDoubleOrNull() ?: 0.0

    val totalCalculated = cash + transfer + card + qr
    val paymentMethods = remember(cash, transfer, card, qr) {
        listOf(
            PaymentMethod(PaymentType.CASH, cash),
            PaymentMethod(PaymentType.TRANSFER, transfer),
            PaymentMethod(PaymentType.CARD, card),
            PaymentMethod(PaymentType.QR, qr)
        ).filter { it.amount > 0.0 }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Pagar Compra a Proveedor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider()

            Text(
                "Deuda pendiente: ${money(purchase.debt)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )

            if (purchase.debt <= 0) {
                Text(
                    "No hay saldo pendiente por abonar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Button(onClick = onDismiss, shape = MaterialTheme.shapes.large) {
                        Text("Cerrar")
                    }
                }
            } else {
                Text(
                    "Ingresa los importes por medio de pago:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cashText,
                        onValueChange = { cashText = it },
                        label = { Text("Efectivo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                    OutlinedTextField(
                        value = transferText,
                        onValueChange = { transferText = it },
                        label = { Text("Transferencia") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cardText,
                        onValueChange = { cardText = it },
                        label = { Text("Tarjeta") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                    OutlinedTextField(
                        value = qrText,
                        onValueChange = { qrText = it },
                        label = { Text("QR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Total Abonado:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        money(totalCalculated),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val remainingDebt = purchase.debt - totalCalculated
                Text(
                    "Saldo: ${money(remainingDebt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (remainingDebt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !busy && totalCalculated > 0.0,
                        onClick = { onPay(totalCalculated, paymentMethods) },
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text("Registrar Pago")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteDraftConfirmBottomSheet(
    purchase: Purchase,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Eliminar Pedido Borrador",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
            HorizontalDivider()

            Text(
                "¿Estás seguro de eliminar el pedido borrador ${purchase.docId}? Esta acción no se puede deshacer.",
                style = MaterialTheme.typography.bodyMedium
            )

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("Eliminar Borrador")
                }
            }
        }
    }
}

// =========================================================================
// FUNCIONES AUXILIARES DE CÁLCULO Y CONSTRUCCIÓN
// =========================================================================

private fun addFastProductToDraft(product: Product, viewModel: FinanceViewModel) {
    val rawCost = roundMoney(product.cost.toDouble())
    val costMultiplier = if (product.saleWeight) 10.0 else 1.0
    val rawSubtotal = roundMoney(1.0 * rawCost * costMultiplier)
    val newItem = PurchaseItem(
        productId = product.id,
        article = product.article,
        branch = product.branch,
        quantity = 1.0,
        saleWeight = product.saleWeight,
        bulks = 0.0,
        unitsPerBulk = product.unitsPerBulk,
        purchaseType = PurchaseType.UNIT,
        unitCost = rawCost,
        bulkCost = product.bulkCost,
        rawUnitCost = rawCost,
        rawSubtotal = rawSubtotal,
        discountType = DiscountType.AMOUNT,
        discountValue = 0.0,
        subtotal = rawSubtotal,
        previousCost = product.cost.toDouble()
    )
    viewModel.addDraftItem(newItem)
}

private fun buildPurchaseObject(
    docId: String,
    supplierId: String,
    items: List<PurchaseItem>,
    totalDiscountType: DiscountType,
    totalDiscountValue: Double,
    total: Double,
    isDraft: Boolean,
    paid: Double,
    paymentMethods: List<PaymentMethod>?
): Purchase {
    val methods = if (!isDraft && paid > 0.0) paymentMethods else null
    val debt = if (isDraft) total else (total - paid).coerceAtLeast(0.0)
    val status = if (isDraft) PurchaseStatus.DRAFT else PurchaseStatus.RECEIVED
    return Purchase(
        docId = docId,
        supplierId = supplierId,
        status = status,
        items = items,
        totalDiscountType = totalDiscountType,
        totalDiscountValue = totalDiscountValue,
        total = total,
        payed = if (isDraft) 0.0 else paid,
        debt = debt,
        payStatus = if (isDraft) com.feliapp.domain.model.finance.PurchasePayStatus.PENDING else (if (debt <= 0.0) com.feliapp.domain.model.finance.PurchasePayStatus.PAID else com.feliapp.domain.model.finance.PurchasePayStatus.PENDING),
        paymentMethod = methods,
        createdAt = System.currentTimeMillis()
    )
}

private fun calculateDiscountAmount(
    rawValue: Double,
    discountType: DiscountType,
    discountValue: Double
): Double {
    val value = discountValue.coerceAtLeast(0.0)
    val discounted = if (discountType == DiscountType.PERCENT) {
        rawValue * (1.0 - (value.coerceAtMost(100.0) / 100.0))
    } else {
        rawValue - value
    }
    val discountAmount = rawValue - discounted
    return round(discountAmount.coerceAtLeast(0.0) * 100.0) / 100.0
}

private fun shareViaWhatsApp(context: Context, phone: String, text: String) {
    if (phone.isBlank()) {
        Toast.makeText(
            context,
            "El proveedor no tiene teléfono de contacto registrado.",
            Toast.LENGTH_SHORT
        ).show()
        return
    }
    val cleanPhone = phone.replace(Regex("[^0-9]"), "")
    if (cleanPhone.isBlank()) {
        Toast.makeText(context, "El teléfono del proveedor no es válido.", Toast.LENGTH_SHORT)
            .show()
        return
    }
    val encodedText = java.net.URLEncoder.encode(text, "UTF-8")
    val url = "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedText"
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "No se pudo abrir WhatsApp: ${e.message}", Toast.LENGTH_SHORT)
            .show()
    }
}

private fun shareViaShareSheet(context: Context, text: String, title: String = "Compartir Pedido") {
    try {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, title).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(shareIntent)
    } catch (e: Exception) {
        Toast.makeText(context, "No se pudo compartir: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun generateWhatsAppText(
    purchase: Purchase,
    supplierName: String
): String {
    val dateStr = dateOnly(purchase.createdAt)
    val sb = StringBuilder()
    sb.append("📦 *PEDIDO DE MERCADERÍA*\n")
    if (purchase.docId.isNotBlank()) sb.append("ID: ${purchase.docId}\n")
    sb.append("Fecha: $dateStr\n")
    if (supplierName.isNotBlank()) sb.append("Proveedor: $supplierName\n")
    sb.append("----------------------------------------\n")

    purchase.items.forEachIndexed { index, item ->
        val branchText = if (item.branch.isNotBlank()) "[${item.branch.uppercase()}] " else ""
        sb.append("${index + 1}. *${branchText}${item.article}*\n")
        if (item.purchaseType == PurchaseType.BULK) {
            val bulksStr = formatQuantity(item.bulks)
            val totalQtyStr = formatQuantity(item.quantity)
            val unitLabel = if (item.saleWeight) "kg" else "uds"
            val unitsPerBulk = item.unitsPerBulk ?: 1
            sb.append("   • Cantidad: $bulksStr bulto(s) ($unitsPerBulk u/bulto = $totalQtyStr $unitLabel)\n")
            val bulkCost = item.bulkCost ?: (item.unitCost * unitsPerBulk)
            sb.append("   • Precio x bulto: ${money(bulkCost)} (Unit: ${money(item.unitCost)})\n")
        } else {
            val qtyStr = formatQuantity(item.quantity)
            val unitLabel = if (item.saleWeight) "kg" else "unidades"
            sb.append("   • Cantidad: $qtyStr $unitLabel\n")
            sb.append("   • Precio unitario: ${money(item.unitCost)}\n")
        }
        if (item.discountValue > 0) {
            val discLabel =
                if (item.discountType == DiscountType.PERCENT) "${item.discountValue}%" else "$${item.discountValue}"
            sb.append("   • Descuento: $discLabel\n")
        }
        sb.append("   • Subtotal: ${money(item.subtotal)}\n\n")
    }

    sb.append("----------------------------------------\n")
    if (purchase.totalDiscountValue > 0) {
        val totalDiscLabel =
            if (purchase.totalDiscountType == DiscountType.PERCENT) "${purchase.totalDiscountValue}%" else "$${purchase.totalDiscountValue}"
        sb.append("🏷️ Descuento general: $totalDiscLabel\n")
    }
    sb.append("💰 *TOTAL ESTIMADO: ${money(purchase.total)}*")
    return sb.toString()
}
