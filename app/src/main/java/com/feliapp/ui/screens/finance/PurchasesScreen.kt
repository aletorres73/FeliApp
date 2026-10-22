package com.feliapp.ui.screens.finance

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

@Composable
fun PurchasesScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val purchaseItems = remember { mutableStateListOf<PurchaseItem>() }
    var selectedSupplierId by remember { mutableStateOf("") }
    var supplierMenu by remember { mutableStateOf(false) }
    var showSupplierDialog by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showProductPicker by remember { mutableStateOf(false) }
    var productForItem by remember { mutableStateOf<Product?>(null) }
    var showPaymentFor by remember { mutableStateOf<Purchase?>(null) }
    var showQuoteFor by remember { mutableStateOf<Purchase?>(null) }
    var showReceiveFor by remember { mutableStateOf<Purchase?>(null) }
    var showDetailModalFor by remember { mutableStateOf<Purchase?>(null) }
    var showDeleteConfirmFor by remember { mutableStateOf<Purchase?>(null) }
    var draftId by remember { mutableStateOf("") }
    var paidAmount by remember { mutableStateOf("0") }
    var paymentType by remember { mutableStateOf(PaymentType.CASH) }

    LaunchedEffect(Unit) { viewModel.loadPurchases() }
    LaunchedEffect(state.suppliers) {
        if (selectedSupplierId.isBlank() && state.suppliers.isNotEmpty()) {
            selectedSupplierId = state.suppliers.first().id
        }
    }
    LaunchedEffect(state.message) {
        if (state.message == "Compra confirmada y stock actualizado." || state.message == "Borrador de compra guardado.") {
            purchaseItems.clear()
            draftId = ""
            paidAmount = "0"
        }
    }

    val context = LocalContext.current.applicationContext
    val rotationRepo = remember(context) { RotationSettingsRepository(context) }
    val rotationSettings = remember(rotationRepo) { rotationRepo.getSettings() }
    val now = System.currentTimeMillis()

    val supplierProducts = remember(state.products, selectedSupplierId) {
        if (selectedSupplierId.isBlank()) {
            state.products.filter(Product::active)
        } else {
            val linked =
                state.products.filter { it.active && it.lastSupplierId == selectedSupplierId }
            if (linked.isNotEmpty()) linked else state.products.filter(Product::active)
        }
    }

    val supplier = state.suppliers.firstOrNull { it.id == selectedSupplierId }
    val total = purchaseItems.sumOf(PurchaseItem::subtotal)
    val selectedSupplierName = supplier?.name ?: "Seleccionar proveedor"

    FinancePage("Compras y Proveedores", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinanceFeedback(state)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { supplierMenu = true },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                selectedSupplierName,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Desplegar")
                        }
                    }
                    Button(
                        onClick = {
                            editingSupplier = null
                            showSupplierDialog = true
                        },
                        shape = MaterialTheme.shapes.medium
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
                DropdownMenu(
                    expanded = supplierMenu,
                    onDismissRequest = { supplierMenu = false }
                ) {
                    state.suppliers.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.name) },
                            onClick = {
                                selectedSupplierId = option.id
                                supplierMenu = false
                                purchaseItems.clear()
                                draftId = ""
                            }
                        )
                    }
                }
            }

            if (supplier != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    supplier.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = {
                                        editingSupplier = supplier
                                        showSupplierDialog = true
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Editar",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                "Contacto: ${supplier.contact.ifBlank { "Sin contacto registrado" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Saldo pendiente con proveedor: ${money(supplier.currentBalance)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (supplier.currentBalance > 0) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (draftId.isNotBlank()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(
                                    alpha = 0.25f
                                )
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                            shape = MaterialTheme.shapes.medium,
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
                    Text(
                        "Nueva Compra / Ingreso de Stock",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showProductPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium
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
                            shape = MaterialTheme.shapes.medium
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
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        shape = MaterialTheme.shapes.small,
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
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Total de la Compra: ${money(total)}",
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
                                OutlinedButton(
                                    onClick = {
                                        val activePurchase = buildPurchase(
                                            draftId.ifBlank { "PEDIDO-${System.currentTimeMillis()}" },
                                            supplier.id,
                                            purchaseItems.toList(),
                                            total
                                        )
                                        showQuoteFor = activePurchase
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("📋 Vista Previa / Compartir con Proveedor")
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
                                                    draftId,
                                                    supplier.id,
                                                    purchaseItems.toList(),
                                                    total
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Guardar Borrador") }

                                    Button(
                                        enabled = !state.isActionInProgress,
                                        onClick = {
                                            val paid = paidAmount.toDoubleOrNull() ?: 0.0
                                            val methods = if (paid > 0.0) listOf(
                                                PaymentMethod(paymentType, paid)
                                            ) else null
                                            viewModel.confirmPurchase(
                                                buildPurchase(
                                                    draftId,
                                                    supplier.id,
                                                    purchaseItems.toList(),
                                                    total
                                                ).copy(
                                                    payed = paid,
                                                    debt = total - paid,
                                                    paymentMethod = methods
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Confirmar") }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Historial de compras",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val supplierPurchases = state.purchases.filter { it.supplierId == supplier.id }
                if (supplierPurchases.isEmpty()) {
                    item {
                        Text(
                            "Todavía no hay compras registradas para este proveedor.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(
                    supplierPurchases,
                    key = { "purchase-${it.docId}" }
                ) { purchase ->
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
                            selectedSupplierId = purchase.supplierId
                            draftId = purchase.docId
                            purchaseItems.clear()
                            purchaseItems.addAll(purchase.items)
                            paidAmount = "0"
                        },
                        onReceive = {
                            showReceiveFor = purchase
                        },
                        onPay = { showPaymentFor = purchase }
                    )
                }
            } else if (!state.isLoading) {
                item {
                    Text(
                        "Crea o selecciona un proveedor para gestionar sus compras e ingreso de stock.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }
    }

    if (showSupplierDialog) {
        SupplierDialog(
            supplier = editingSupplier,
            onDismiss = { showSupplierDialog = false },
            onSave = { name, contact ->
                viewModel.saveSupplier(
                    Supplier(
                        id = editingSupplier?.id.orEmpty(),
                        name = name,
                        contact = contact,
                        currentBalance = editingSupplier?.currentBalance ?: 0.0
                    )
                )
                showSupplierDialog = false
            }
        )
    }

    if (showProductPicker) {
        ProductPickerDialog(
            products = supplierProducts,
            onDismiss = { showProductPicker = false },
            onSelect = { product ->
                productForItem = product
                showProductPicker = false
            }
        )
    }

    productForItem?.let { product ->
        PurchaseItemDialog(
            product = product,
            onDismiss = { productForItem = null },
            onAdd = { item ->
                purchaseItems.add(item)
                productForItem = null
            }
        )
    }

    showQuoteFor?.let { purchase ->
        PurchaseQuoteDialog(
            purchase = purchase,
            supplierName = supplier?.name.orEmpty(),
            busy = state.isActionInProgress,
            onDismiss = { showQuoteFor = null },
            onEditInScreen = if (purchase.status == PurchaseStatus.DRAFT) {
                {
                    selectedSupplierId = purchase.supplierId
                    draftId = purchase.docId
                    purchaseItems.clear()
                    purchaseItems.addAll(purchase.items)
                    paidAmount = "0"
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
        PurchaseDetailDialog(
            purchase = purchase,
            supplierName = supplier?.name.orEmpty(),
            busy = state.isActionInProgress,
            onDismiss = { showReceiveFor = null },
            onConfirmReceive = { initialPaid, type ->
                val methods =
                    if (initialPaid > 0.0) listOf(PaymentMethod(type, initialPaid)) else null
                viewModel.confirmPurchase(
                    purchase.copy(
                        status = PurchaseStatus.RECEIVED,
                        payed = initialPaid,
                        debt = purchase.total - initialPaid,
                        paymentMethod = methods
                    )
                )
                showReceiveFor = null
            },
            onRegisterPayment = null,
            onEditInScreen = {
                selectedSupplierId = purchase.supplierId
                draftId = purchase.docId
                purchaseItems.clear()
                purchaseItems.addAll(purchase.items)
                paidAmount = "0"
                showReceiveFor = null
            }
        )
    }

    showDetailModalFor?.let { purchase ->
        PurchaseDetailDialog(
            purchase = purchase,
            supplierName = supplier?.name.orEmpty(),
            busy = state.isActionInProgress,
            onDismiss = { showDetailModalFor = null },
            onConfirmReceive = null,
            onRegisterPayment = { amount, type ->
                viewModel.registerPurchasePayment(
                    purchase.docId,
                    purchase.supplierId,
                    amount,
                    listOf(PaymentMethod(type, amount))
                )
                showDetailModalFor = null
            }
        )
    }

    showPaymentFor?.let { purchase ->
        PurchasePaymentDialog(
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
        AlertDialog(
            onDismissRequest = { showDeleteConfirmFor = null },
            title = { Text("Eliminar Pedido Borrador") },
            text = { Text("¿Estás seguro de eliminar el pedido borrador ${purchase.docId}? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePurchaseDraft(purchase.docId)
                        if (draftId == purchase.docId) {
                            draftId = ""
                            purchaseItems.clear()
                        }
                        showDeleteConfirmFor = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmFor = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SupplierDialog(
    supplier: Supplier?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(supplier) { mutableStateOf(supplier?.name.orEmpty()) }
    var contact by remember(supplier) { mutableStateOf(supplier?.contact.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (supplier == null) "Nuevo Proveedor" else "Editar Proveedor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name,
                    { name = it },
                    label = { Text("Nombre de la empresa / proveedor") },
                    singleLine = true
                )
                OutlinedTextField(
                    contact,
                    { contact = it },
                    label = { Text("Teléfono / Contacto") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name.trim(), contact.trim()) }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun ProductPickerDialog(
    products: List<Product>,
    onDismiss: () -> Unit,
    onSelect: (Product) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar Producto") },
        text = {
            LazyColumn {
                items(products, key = Product::id) { product ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(product) }
                            .padding(vertical = 4.dp)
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
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
private fun PurchaseItemDialog(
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(product.article) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    quantity,
                    { quantity = it },
                    label = { Text(if (bulk) "Cantidad de bultos" else "Cantidad${if (product.saleWeight) " (kg)" else ""}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                if (bulk) {
                    OutlinedTextField(
                        unitsPerBulk,
                        { unitsPerBulk = it },
                        label = { Text("Unidades por bulto") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        bulkCost,
                        { bulkCost = it },
                        label = { Text("Costo por bulto") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                } else {
                    OutlinedTextField(
                        unitCost,
                        { unitCost = it },
                        label = { Text("Costo unitario") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
                Text(
                    "Subtotal: ${money(if (bulk) parsedQuantity * parsedBulkCost else parsedQuantity * parsedCost)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(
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
                }
            ) { Text("Agregar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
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
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isBeingEdited) MaterialTheme.colorScheme.tertiaryContainer.copy(
                alpha = 0.25f
            )
            else MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = if (isBeingEdited) BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.tertiary
        ) else null,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            dateOnly(purchase.createdAt),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val itemCount = purchase.items.size
                        val totalUnits = purchase.items.sumOf { it.quantity }
                        val hasWeight = purchase.items.any { it.saleWeight }
                        Text(
                            "$itemCount art. (${formatQuantity(totalUnits)} ${if (hasWeight) "kg/u" else "uds"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (purchase.docId.isNotBlank()) {
                        Text(
                            purchase.docId,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        money(purchase.total),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (purchase.status == PurchaseStatus.DRAFT) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    if (isBeingEdited) {
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    "✏️ Editando",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                labelColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        )
                    } else when (purchase.status) {
                        PurchaseStatus.DRAFT -> {
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        "📝 Pedido Borrador",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(
                                        alpha = 0.5f
                                    ),
                                    labelColor = MaterialTheme.colorScheme.tertiary
                                )
                            )
                        }

                        PurchaseStatus.RECEIVED -> {
                            if (purchase.debt > 0.0) {
                                AssistChip(
                                    onClick = {},
                                    label = {
                                        Text(
                                            "Deuda ${money(purchase.debt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(
                                            alpha = 0.6f
                                        ),
                                        labelColor = MaterialTheme.colorScheme.error
                                    )
                                )
                            } else {
                                AssistChip(
                                    onClick = {},
                                    label = {
                                        Text(
                                            "✓ Pagada",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                                            alpha = 0.5f
                                        ),
                                        labelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        PurchaseStatus.CANCELLED -> {
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        "Cancelada",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                modifier = Modifier.padding(vertical = 2.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (purchase.status == PurchaseStatus.DRAFT) {
                    TextButton(enabled = !busy, onClick = onViewDetail) {
                        Text("👁️ Ver Pedido", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.width(4.dp))
                    OutlinedButton(
                        enabled = !busy,
                        onClick = onResume,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("✏️ Editar", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        enabled = !busy,
                        onClick = onReceive,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("📥 Recepcionar", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    TextButton(enabled = !busy, onClick = onViewDetail) {
                        Text("👁️ Ver Detalle", style = MaterialTheme.typography.labelMedium)
                    }
                    if (purchase.debt > 0.0) {
                        Spacer(Modifier.width(6.dp))
                        Button(
                            enabled = !busy,
                            onClick = onPay,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("💳 Abonar", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchaseQuoteDialog(
    purchase: Purchase,
    supplierName: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onEditInScreen: (() -> Unit)?,
    onOpenReceive: (() -> Unit)?,
    onDeleteDraft: (() -> Unit)?
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isDraft = purchase.status == PurchaseStatus.DRAFT

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isDraft) "Pedido / Cotización" else "Detalle de Compra",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                if (isDraft) "BORRADOR" else "RECIBIDO",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (isDraft) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                            labelColor = if (isDraft) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                    )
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
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(purchase.items, key = { "item-${it.productId}" }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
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
                                Spacer(Modifier.height(2.dp))
                                if (item.purchaseType == PurchaseType.BULK) {
                                    val unitsPerBulk = item.unitsPerBulk ?: 1
                                    val bulkCost = item.bulkCost ?: (item.unitCost * unitsPerBulk)
                                    Text(
                                        "Tipo: Por Bulto · ${formatQuantity(item.bulks)} bulto(s) ($unitsPerBulk u/bulto = ${
                                            formatQuantity(
                                                item.quantity
                                            )
                                        } ${if (item.saleWeight) "kg" else "uds"})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Precio x bulto: ${money(bulkCost)} (Unit: ${money(item.unitCost)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        "Cantidad: ${formatQuantity(item.quantity)} ${if (item.saleWeight) "kg" else "unidades"} · Precio unitario: ${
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val text = generateWhatsAppText(purchase, supplierName)
                        clipboardManager.setText(AnnotatedString(text))
                        Toast.makeText(context, "¡Texto copiado para WhatsApp!", Toast.LENGTH_SHORT)
                            .show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📋 Copiar Texto / WhatsApp")
                }

                if (isDraft) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        onEditInScreen?.let {
                            OutlinedButton(
                                onClick = it,
                                modifier = Modifier.weight(1f)
                            ) { Text("✏️ Editar") }
                        }
                        onOpenReceive?.let {
                            Button(
                                onClick = it,
                                modifier = Modifier.weight(1f)
                            ) { Text("📥 Recepcionar") }
                        }
                    }
                    onDeleteDraft?.let {
                        TextButton(
                            onClick = it,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("🗑️ Eliminar Pedido", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun PurchaseDetailDialog(
    purchase: Purchase,
    supplierName: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReceive: ((Double, PaymentType) -> Unit)?,
    onRegisterPayment: ((Double, PaymentType) -> Unit)?,
    onEditInScreen: (() -> Unit)? = null
) {
    val isDraft = purchase.status == PurchaseStatus.DRAFT
    var paidAmountText by remember(purchase.docId) {
        mutableStateOf(if (isDraft) "0" else purchase.debt.toString())
    }
    var selectedType by remember(purchase.docId) { mutableStateOf(PaymentType.CASH) }
    val parsedAmount = paidAmountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    if (isDraft) "Recepcionar Pedido a Stock" else "Abonar Deuda de Compra",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${if (supplierName.isNotBlank()) "Proveedor: $supplierName · " else ""}ID: ${purchase.docId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isDraft && onEditInScreen != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(10.dp)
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
                    "Total Compra: ${money(purchase.total)}${
                        if (!isDraft) " · Saldo Deuda: ${
                            money(
                                purchase.debt
                            )
                        }" else ""
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = paidAmountText,
                    onValueChange = { paidAmountText = it },
                    label = { Text(if (isDraft) "Pago abonado en este acto (0 para crédito)" else "Monto a abonar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                        "Saldo que quedará como deuda: ${money(maxOf(0.0, remainingDebt))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (remainingDebt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && if (isDraft) parsedAmount >= 0.0 && parsedAmount <= purchase.total else parsedAmount > 0.0 && parsedAmount <= purchase.debt,
                onClick = {
                    if (isDraft) {
                        onConfirmReceive?.invoke(parsedAmount, selectedType)
                    } else {
                        onRegisterPayment?.invoke(parsedAmount, selectedType)
                    }
                }
            ) {
                Text(if (isDraft) "Confirmar Recepción e Ingresar" else "Registrar Pago")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PurchasePaymentDialog(
    purchase: Purchase,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPay: (Double, PaymentType) -> Unit
) {
    var amount by remember(purchase.docId) { mutableStateOf(purchase.debt.toString()) }
    var type by remember(purchase.docId) { mutableStateOf(PaymentType.CASH) }
    val value = amount.toDoubleOrNull() ?: 0.0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pagar Compra a Proveedor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Saldo pendiente con proveedor: ${money(purchase.debt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    amount,
                    { amount = it },
                    label = { Text("Importe a abonar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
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
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && value > 0.0 && value <= purchase.debt,
                onClick = { onPay(value, type) }
            ) { Text("Registrar Pago") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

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
