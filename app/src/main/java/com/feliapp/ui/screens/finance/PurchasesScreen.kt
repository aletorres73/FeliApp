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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.data.repositories.RotationSettingsRepository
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
import com.feliapp.domain.model.product.salesPerDay
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.model.product.urgencyLevel
import com.feliapp.ui.viewmodel.FinanceViewModel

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
    val context = LocalContext.current
    val purchaseItems = remember { mutableStateListOf<PurchaseItem>() }

    var viewMode by remember { mutableStateOf(PurchasesViewMode.SUPPLIER_LIST) }
    var supplierSearchQuery by remember { mutableStateOf("") }

    // BottomSheet controls
    var showSupplierBottomSheet by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showProductPickerBottomSheet by remember { mutableStateOf(false) }
    var productForItem by remember { mutableStateOf<Product?>(null) }
    var showPaymentFor by remember { mutableStateOf<Purchase?>(null) }
    var showQuoteFor by remember { mutableStateOf<Purchase?>(null) }
    var showReceiveFor by remember { mutableStateOf<Purchase?>(null) }
    var showDetailModalFor by remember { mutableStateOf<Purchase?>(null) }
    var showDeleteConfirmFor by remember { mutableStateOf<Purchase?>(null) }
    var showCostReviewFor by remember { mutableStateOf<Pair<Purchase, Long>?>(null) }

    var draftId by remember { mutableStateOf("") }
    var paidAmount by remember { mutableStateOf("0") }
    var paymentType by remember { mutableStateOf(PaymentType.CASH) }

    LaunchedEffect(Unit) { viewModel.loadPurchases() }

    LaunchedEffect(state.message) {
        if (state.message == "Compra confirmada y stock actualizado." || state.message == "Borrador de compra guardado.") {
            purchaseItems.clear()
            draftId = ""
            paidAmount = "0"
            if (viewMode == PurchasesViewMode.PURCHASE_NEW) {
                viewMode = PurchasesViewMode.PURCHASE_HISTORY
            }
        }
    }

    val rotationRepo = remember(context) { RotationSettingsRepository(context) }
    val rotationSettings = remember(rotationRepo) { rotationRepo.getSettings() }
    val now = System.currentTimeMillis()

    val filteredSuppliers = remember(state.suppliers, supplierSearchQuery) {
        if (supplierSearchQuery.isBlank()) state.suppliers
        else state.suppliers.filter { supplier ->
            supplier.name.contains(supplierSearchQuery, ignoreCase = true) ||
                    supplier.contact.contains(supplierSearchQuery, ignoreCase = true)
        }
    }

    val selectedSupplier = state.selectedSupplier

    val supplierProducts = remember(state.products, selectedSupplier?.id) {
        val suppId = selectedSupplier?.id.orEmpty()
        if (suppId.isBlank()) {
            state.products.filter(Product::active)
        } else {
            val linked = state.products.filter { it.active && it.lastSupplierId == suppId }
            if (linked.isNotEmpty()) linked else state.products.filter(Product::active)
        }
    }

    val cartTotal = purchaseItems.sumOf(PurchaseItem::subtotal)

    FinancePage("Compras y Proveedores", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinanceFeedback(state)
            }

            // =========================================================================
            // VISTA 1: LISTA INICIAL DE PROVEEDORES (SUPPLIER_LIST)
            // =========================================================================
            if (viewMode == PurchasesViewMode.SUPPLIER_LIST) {
                item {
                    // Buscador de proveedores a ancho completo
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
                    // Botón de Navegación Contextual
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
                if (draftId.isNotBlank()) {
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
                                        "✏️ Editando Pedido: $draftId",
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
                                    onClick = {
                                        draftId = ""
                                        purchaseItems.clear()
                                        paidAmount = "0"
                                    }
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
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showProductPickerBottomSheet = true },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Icon(
                                Icons.Default.ShoppingCart,
                                contentDescription = "Agregar",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Agregar producto")
                        }

                        Button(
                            onClick = {
                                val candidates = supplierProducts
                                    .filter { p -> p.active && p.stockLevel() != StockLevel.OK }
                                    .sortedWith(
                                        compareBy<Product> {
                                            it.urgencyLevel(
                                                now,
                                                rotationSettings
                                            )
                                        }
                                            .thenByDescending {
                                                it.salesPerDay(
                                                    now,
                                                    rotationSettings
                                                )
                                            }
                                            .thenByDescending {
                                                it.dailyProfitImpact(
                                                    now,
                                                    rotationSettings
                                                )
                                            }
                                            .thenBy { it.stockLevel() }
                                    )

                                candidates.forEach { product ->
                                    val exists = purchaseItems.any { it.productId == product.id }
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
                                            purchaseItems.add(
                                                PurchaseItem(
                                                    productId = product.id,
                                                    article = product.article,
                                                    branch = product.branch,
                                                    quantity = needed,
                                                    saleWeight = product.saleWeight,
                                                    unitCost = product.cost.toDouble(),
                                                    subtotal = needed * product.cost.toDouble()
                                                )
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text("Cargar sugeridos")
                        }
                    }
                }

                items(
                    purchaseItems,
                    key = { "cart-${it.productId}-${purchaseItems.indexOf(it)}" }
                ) { item ->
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
                            Column(Modifier.weight(1f)) {
                                val itemTitle =
                                    if (item.branch.isNotBlank()) "${item.article} · ${item.branch}" else item.article
                                Text(
                                    itemTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Cantidad: ${formatQuantity(item.quantity)} ${if (item.saleWeight) "kg" else "uds"} · Costo u: ${
                                        money(
                                            item.unitCost
                                        )
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Subtotal: ${money(item.subtotal)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            TextButton(onClick = { purchaseItems.remove(item) }) {
                                Text("Quitar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                if (purchaseItems.isNotEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = 0.4f
                                )
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Total de la Compra: ${money(cartTotal)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedTextField(
                                    value = paidAmount,
                                    onValueChange = { paidAmount = it },
                                    label = { Text("Pago inicial abonado (0 para crédito)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = paymentType == PaymentType.CASH,
                                        onClick = { paymentType = PaymentType.CASH },
                                        label = { Text("Efectivo") }
                                    )
                                    FilterChip(
                                        selected = paymentType == PaymentType.TRANSFER,
                                        onClick = { paymentType = PaymentType.TRANSFER },
                                        label = { Text("Transferencia") }
                                    )
                                }
                                Button(
                                    onClick = {
                                        val activePurchase = buildPurchase(
                                            draftId.ifBlank { "PUR-${System.currentTimeMillis()}" },
                                            selectedSupplier.id,
                                            purchaseItems.toList(),
                                            cartTotal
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
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        enabled = !state.isActionInProgress,
                                        onClick = {
                                            viewModel.savePurchaseDraft(
                                                buildPurchase(
                                                    draftId.ifBlank { "PUR-${System.currentTimeMillis()}" },
                                                    selectedSupplier.id,
                                                    purchaseItems.toList(),
                                                    cartTotal
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.large
                                    ) { Text("Guardar Borrador") }

                                    Button(
                                        enabled = !state.isActionInProgress,
                                        onClick = {
                                            val paid = paidAmount.toDoubleOrNull() ?: 0.0
                                            val methods = if (paid > 0.0) listOf(
                                                PaymentMethod(
                                                    paymentType,
                                                    paid
                                                )
                                            ) else null
                                            val purchaseToConfirm = buildPurchase(
                                                draftId.ifBlank { "PUR-${System.currentTimeMillis()}" },
                                                selectedSupplier.id,
                                                purchaseItems.toList(),
                                                cartTotal
                                            ).copy(
                                                payed = paid,
                                                debt = cartTotal - paid,
                                                paymentMethod = methods
                                            )
                                            val hasCostChanges = purchaseItems.any { item ->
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
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.large
                                    ) { Text("Confirmar") }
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
                            "Historial de Pedidos de ${selectedSupplier.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = {
                                purchaseItems.clear()
                                draftId = ""
                                paidAmount = "0"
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
                                        purchaseItems.clear()
                                        draftId = ""
                                        paidAmount = "0"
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
                        isBeingEdited = draftId == purchase.docId,
                        busy = state.isActionInProgress,
                        onViewDetail = {
                            if (purchase.status == PurchaseStatus.DRAFT) {
                                showQuoteFor = purchase
                            } else {
                                showDetailModalFor = purchase
                            }
                        },
                        onResume = {
                            draftId = purchase.docId
                            purchaseItems.clear()
                            purchaseItems.addAll(purchase.items)
                            paidAmount = "0"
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
        }
    }

    // =========================================================================
    // BOTTOM SHEETS DE LA PANTALLA (Material 3 ModalBottomSheet)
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

    if (showProductPickerBottomSheet) {
        ProductPickerBottomSheet(
            products = supplierProducts,
            onDismiss = { showProductPickerBottomSheet = false },
            onSelect = { product ->
                productForItem = product
                showProductPickerBottomSheet = false
            }
        )
    }

    productForItem?.let { product ->
        PurchaseItemBottomSheet(
            product = product,
            onDismiss = { productForItem = null },
            onAdd = { item ->
                purchaseItems.add(item)
                productForItem = null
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
                    viewModel.selectSupplier(supp)
                    draftId = purchase.docId
                    purchaseItems.clear()
                    purchaseItems.addAll(purchase.items)
                    paidAmount = "0"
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
            onConfirmReceive = { initialPaid, type, selectedDate ->
                val methods =
                    if (initialPaid > 0.0) listOf(PaymentMethod(type, initialPaid)) else null
                val purchaseToConfirm = purchase.copy(
                    status = PurchaseStatus.RECEIVED,
                    payed = initialPaid,
                    debt = purchase.total - initialPaid,
                    paymentMethod = methods,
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
                viewModel.selectSupplier(supp)
                draftId = purchase.docId
                purchaseItems.clear()
                purchaseItems.addAll(purchase.items)
                paidAmount = "0"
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
            onRegisterPayment = { amount, type, selectedDate ->
                viewModel.registerPurchasePayment(
                    purchase.docId,
                    purchase.supplierId,
                    amount,
                    listOf(PaymentMethod(type, amount)),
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
            onPay = { amount, type ->
                viewModel.registerPurchasePayment(
                    purchase.docId,
                    purchase.supplierId,
                    amount,
                    listOf(PaymentMethod(type, amount))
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
                if (draftId == purchase.docId) {
                    draftId = ""
                    purchaseItems.clear()
                }
                showDeleteConfirmFor = null
            }
        )
    }
}

// =========================================================================
// TARJETA DE LISTADO DE PROVEEDORES CON ACCIONES DIRECTAS
// =========================================================================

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
                        text = if (isDebtor) "Deuda Pendiente" else "Saldo",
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

                Surface(
                    shape = CircleShape,
                    color = if (isDebtor) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isDebtor) "DEUDOR" else "AL DÍA",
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

// =========================================================================
// TARJETA DE RESUMEN DE PROVEEDOR SELECCIONADO
// =========================================================================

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
                    Surface(
                        shape = CircleShape,
                        color = if (isDebtor) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = if (isDebtor) "DEUDOR" else "AL DÍA",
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
                    text = if (isDebtor) "Saldo pendiente con proveedor" else "Saldo al día con proveedor",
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

private fun getSupplierInitials(name: String): String {
    val parts = name.split(" ").filter(String::isNotBlank)
    return when {
        parts.size >= 2 -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "P"
    }
}

// =========================================================================
// TARJETA DE ITEM DEL HISTORIAL DE COMPRAS
// =========================================================================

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
// MODALES BOTTOM SHEET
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
private fun ProductPickerBottomSheet(
    products: List<Product>,
    onDismiss: () -> Unit,
    onSelect: (Product) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredProducts = remember(products, query) {
        if (query.isBlank()) products
        else products.filter {
            it.article.contains(query, ignoreCase = true) || it.branch.contains(
                query,
                ignoreCase = true
            )
        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Seleccionar Producto para Compra",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Buscar producto") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.large
            )

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredProducts, key = Product::id) { product ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(product) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            val titleText =
                                if (product.branch.isNotBlank()) "${product.article} · ${product.branch}" else product.article
                            Text(
                                titleText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Costo base: ${money(product.cost.toDouble())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseItemBottomSheet(
    product: Product,
    onDismiss: () -> Unit,
    onAdd: (PurchaseItem) -> Unit
) {
    var bulk by remember(product) { mutableStateOf(false) }
    var quantity by remember(product) { mutableStateOf("1") }
    var unitCost by remember(product) { mutableStateOf(product.cost.toString()) }
    var unitsPerBulk by remember(product) { mutableStateOf((product.unitsPerBulk ?: 1).toString()) }
    var bulkCost by remember(product) {
        mutableStateOf(
            (product.bulkCost ?: (product.cost * (product.unitsPerBulk ?: 1))).toString()
        )
    }
    val parsedQuantity = quantity.toDoubleOrNull() ?: 0.0
    val units = unitsPerBulk.toIntOrNull() ?: 0
    val parsedCost = unitCost.toDoubleOrNull() ?: 0.0
    val parsedBulkCost = bulkCost.toDoubleOrNull() ?: 0.0
    val quantityIsValid =
        parsedQuantity > 0.0 && (product.saleWeight || parsedQuantity == parsedQuantity.toLong()
            .toDouble())
    val valid = quantityIsValid && if (bulk) units > 0 && parsedBulkCost > 0.0 else parsedCost > 0.0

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
                product.article + if (product.branch.isNotBlank()) " · ${product.branch}" else "",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider()

            if (!product.saleWeight) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !bulk,
                        onClick = { bulk = false },
                        label = { Text("Por Unidad") }
                    )
                    FilterChip(
                        selected = bulk,
                        onClick = { bulk = true },
                        label = { Text("Por Bulto") }
                    )
                }
            }
            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it },
                label = { Text(if (bulk) "Cantidad de bultos" else "Cantidad${if (product.saleWeight) " (kg)" else ""}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            if (bulk) {
                OutlinedTextField(
                    value = unitsPerBulk,
                    onValueChange = { unitsPerBulk = it },
                    label = { Text("Unidades por bulto") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                )
                OutlinedTextField(
                    value = bulkCost,
                    onValueChange = { bulkCost = it },
                    label = { Text("Costo por bulto") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                )
            } else {
                OutlinedTextField(
                    value = unitCost,
                    onValueChange = { unitCost = it },
                    label = { Text("Costo unitario") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                )
            }
            Text(
                "Subtotal: ${money(if (bulk) parsedQuantity * parsedBulkCost else parsedQuantity * parsedCost)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = valid,
                    onClick = {
                        val actualQuantity = if (bulk) parsedQuantity * units else parsedQuantity
                        val itemCost = if (bulk) parsedBulkCost / units else parsedCost
                        val subtotal =
                            if (bulk) parsedQuantity * parsedBulkCost else parsedQuantity * parsedCost
                        onAdd(
                            PurchaseItem(
                                productId = product.id,
                                article = product.article,
                                branch = product.branch,
                                quantity = actualQuantity,
                                saleWeight = product.saleWeight,
                                bulks = if (bulk) parsedQuantity else 0.0,
                                unitsPerBulk = if (bulk) units else product.unitsPerBulk,
                                purchaseType = if (bulk) PurchaseType.BULK else PurchaseType.UNIT,
                                unitCost = itemCost,
                                bulkCost = if (bulk) parsedBulkCost else null,
                                subtotal = subtotal
                            )
                        )
                    },
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("Agregar al Carrito")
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

            // Opciones Inteligentes de Compartir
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseDetailBottomSheet(
    purchase: Purchase,
    supplierName: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReceive: ((Double, PaymentType, Long) -> Unit)?,
    onRegisterPayment: ((Double, PaymentType, Long) -> Unit)?,
    onEditInScreen: (() -> Unit)? = null
) {
    val isDraft = purchase.status == PurchaseStatus.DRAFT
    val hasPendingDebt = purchase.debt > 0.0

    var paidAmountText by remember(purchase.docId) {
        mutableStateOf(if (isDraft) "0" else if (hasPendingDebt) purchase.debt.toString() else "0")
    }
    var selectedType by remember(purchase.docId) { mutableStateOf(PaymentType.CASH) }
    var paymentDate by remember(purchase.docId) { mutableStateOf(System.currentTimeMillis()) }
    val parsedAmount = paidAmountText.toDoubleOrNull() ?: 0.0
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

            // Lista de Artículos comprados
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

            Text(
                "Fecha de pago / recepción: ${dateOnly(paymentDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )

            val saldoText = when {
                isDraft -> ""
                else -> " · Saldo: ${money(purchase.debt)}"
            }

            Text(
                "Total Compra: ${money(purchase.total)}$saldoText",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )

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
                OutlinedTextField(
                    value = paidAmountText,
                    onValueChange = { paidAmountText = it },
                    label = { Text(if (isDraft) "Pago abonado en este acto (0 para crédito)" else "Monto a abonar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == PaymentType.CASH,
                        onClick = { selectedType = PaymentType.CASH },
                        label = { Text("Efectivo") }
                    )
                    FilterChip(
                        selected = selectedType == PaymentType.TRANSFER,
                        onClick = { selectedType = PaymentType.TRANSFER },
                        label = { Text("Transferencia") }
                    )
                }

                if (isDraft) {
                    val remainingDebt = purchase.total - parsedAmount
                    Text(
                        "Saldo que quedará: ${money(remainingDebt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (remainingDebt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !busy && if (isDraft) parsedAmount >= 0.0 && parsedAmount <= purchase.total else parsedAmount > 0.0 && parsedAmount <= purchase.debt,
                        onClick = {
                            if (isDraft) {
                                onConfirmReceive?.invoke(parsedAmount, selectedType, paymentDate)
                            } else {
                                onRegisterPayment?.invoke(parsedAmount, selectedType, paymentDate)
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
    onPay: (Double, PaymentType) -> Unit
) {
    var amount by remember(purchase.docId) { mutableStateOf(maxOf(0.0, purchase.debt).toString()) }
    var type by remember(purchase.docId) { mutableStateOf(PaymentType.CASH) }
    val value = amount.toDoubleOrNull() ?: 0.0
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
                "Saldo con proveedor: ${money(purchase.debt)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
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
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Importe a abonar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == PaymentType.CASH,
                        onClick = { type = PaymentType.CASH },
                        label = { Text("Efectivo") }
                    )
                    FilterChip(
                        selected = type == PaymentType.TRANSFER,
                        onClick = { type = PaymentType.TRANSFER },
                        label = { Text("Transferencia") }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !busy && value > 0.0 && value <= purchase.debt,
                        onClick = { onPay(value, type) },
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
// HELPER FUNCTIONS
// =========================================================================

private fun buildPurchase(
    id: String,
    supplierId: String,
    items: List<PurchaseItem>,
    total: Double
) = Purchase(
    docId = id,
    supplierId = supplierId,
    status = PurchaseStatus.DRAFT,
    items = items,
    total = total,
    debt = total
)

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
        sb.append("   • Subtotal: ${money(item.subtotal)}\n\n")
    }

    sb.append("----------------------------------------\n")
    sb.append("💰 *TOTAL ESTIMADO: ${money(purchase.total)}*")
    return sb.toString()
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
