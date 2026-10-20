package com.feliapp.ui.screens.finance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseItem
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.PurchaseType
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.model.product.Product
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

    val supplier = state.suppliers.firstOrNull { it.id == selectedSupplierId }
    val total = purchaseItems.sumOf(PurchaseItem::subtotal)
    val selectedSupplierName = supplier?.name ?: "Seleccionar proveedor"

    FinancePage("Compras y proveedores", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FinanceFeedback(state)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { supplierMenu = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(selectedSupplierName)
                    }
                    Button(onClick = {
                        editingSupplier = null
                        showSupplierDialog = true
                    }) { Text("Nuevo proveedor") }
                }
                DropdownMenu(expanded = supplierMenu, onDismissRequest = { supplierMenu = false }) {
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
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(supplier.name, style = MaterialTheme.typography.titleMedium)
                            Text("Contacto: ${supplier.contact.ifBlank { "Sin contacto" }}")
                            Text("Saldo pendiente con proveedor: ${money(supplier.currentBalance)}")
                            TextButton(onClick = {
                                editingSupplier = supplier
                                showSupplierDialog = true
                            }) { Text("Editar proveedor") }
                        }
                    }
                }
                item {
                    Text("Nueva compra", style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(
                        onClick = { showProductPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Agregar producto")
                    }
                }
                items(
                    purchaseItems,
                    key = { "cart-${it.productId}-${purchaseItems.indexOf(it)}" }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.article, style = MaterialTheme.typography.titleSmall)
                                Text("Cantidad: ${item.quantity} ? Costo unitario: ${money(item.unitCost)}")
                                Text("Subtotal: ${money(item.subtotal)}")
                            }
                            TextButton(onClick = { purchaseItems.remove(item) }) { Text("Quitar") }
                        }
                    }
                }
                if (purchaseItems.isNotEmpty()) {
                    item {
                        OutlinedTextField(
                            value = paidAmount,
                            onValueChange = { paidAmount = it },
                            label = { Text("Pago inicial (0 para cuenta corriente)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = paymentType == PaymentType.CASH,
                                onClick = { paymentType = PaymentType.CASH },
                                label = { Text("Efectivo") })
                            FilterChip(
                                selected = paymentType == PaymentType.TRANSFER,
                                onClick = { paymentType = PaymentType.TRANSFER },
                                label = { Text("Transferencia") })
                        }
                        Text("Total: ${money(total)}", style = MaterialTheme.typography.titleMedium)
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
                            ) { Text("Guardar borrador") }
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
                            ) { Text("Confirmar compra") }
                        }
                    }
                }
                item {
                    Text(
                        "Historial del proveedor",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                val supplierPurchases = state.purchases.filter { it.supplierId == supplier.id }
                if (supplierPurchases.isEmpty()) item { Text("Todav?a no hay compras para este proveedor.") }
                items(supplierPurchases, key = { "purchase-${it.docId}" }) { purchase ->
                    PurchaseHistoryCard(
                        purchase = purchase,
                        busy = state.isActionInProgress,
                        onResume = {
                            selectedSupplierId = purchase.supplierId
                            draftId = purchase.docId
                            purchaseItems.clear()
                            purchaseItems.addAll(purchase.items)
                            paidAmount = "0"
                        },
                        onDelete = { viewModel.deletePurchaseDraft(purchase.docId) },
                        onPay = { showPaymentFor = purchase }
                    )
                }
            } else if (!state.isLoading) {
                item { Text("Crea un proveedor para comenzar.") }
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
            products = state.products.filter(Product::active),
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
        title = { Text(if (supplier == null) "Nuevo proveedor" else "Editar proveedor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name,
                    { name = it },
                    label = { Text("Nombre") },
                    singleLine = true
                )
                OutlinedTextField(
                    contact,
                    { contact = it },
                    label = { Text("Contacto") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name.trim(), contact.trim()) }) { Text("Guardar") }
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
        title = { Text("Seleccionar producto") },
        text = {
            LazyColumn {
                items(products, key = Product::id) { product ->
                    Text(
                        "${product.article} ? ${product.branch} ? Costo ${money(product.cost.toDouble())}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(product) }
                            .padding(vertical = 12.dp)
                    )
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
                    FilterChip(
                        selected = !bulk,
                        onClick = { bulk = false },
                        label = { Text("Por unidad") })
                    FilterChip(
                        selected = bulk,
                        onClick = { bulk = true },
                        label = { Text("Por bulto") })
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
                Text("Subtotal: ${money(if (bulk) parsedQuantity * parsedBulkCost else parsedQuantity * parsedCost)}")
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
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
            }) { Text("Agregar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun PurchaseHistoryCard(
    purchase: Purchase,
    busy: Boolean,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    onPay: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${purchase.status.label()} ? ${dateOnly(purchase.createdAt)}",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                "Total ${money(purchase.total)} ? Pagado ${money(purchase.payed)} ? Deuda ${
                    money(
                        purchase.debt
                    )
                }"
            )
            Text("${purchase.items.size} art?culos")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (purchase.status == PurchaseStatus.DRAFT) {
                    TextButton(enabled = !busy, onClick = onResume) { Text("Cargar") }
                    TextButton(enabled = !busy, onClick = onDelete) { Text("Eliminar") }
                } else if (purchase.debt > 0.0) {
                    TextButton(enabled = !busy, onClick = onPay) { Text("Registrar pago") }
                }
            }
        }
    }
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
        title = { Text("Pagar compra") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saldo pendiente: ${money(purchase.debt)}")
                OutlinedTextField(
                    amount,
                    { amount = it },
                    label = { Text("Importe") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == PaymentType.CASH,
                        onClick = { type = PaymentType.CASH },
                        label = { Text("Efectivo") })
                    FilterChip(
                        selected = type == PaymentType.TRANSFER,
                        onClick = { type = PaymentType.TRANSFER },
                        label = { Text("Transferencia") })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && value > 0.0 && value <= purchase.debt,
                onClick = { onPay(value, type) }) { Text("Registrar") }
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

private fun PurchaseStatus.label(): String = when (this) {
    PurchaseStatus.DRAFT -> "Borrador"
    PurchaseStatus.RECEIVED -> "Recibida"
    PurchaseStatus.CANCELLED -> "Cancelada"
}
