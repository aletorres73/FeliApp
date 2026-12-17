package com.feliapp.ui.screens.finance.purchases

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.ui.screens.finance.FinanceFeedback
import com.feliapp.ui.screens.finance.FinancePage
import com.feliapp.ui.screens.finance.dateOnly
import com.feliapp.ui.screens.finance.formatQuantity
import com.feliapp.ui.screens.finance.money
import com.feliapp.ui.viewmodel.FinanceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierListScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onSupplierSelected: () -> Unit,
    onNewPurchase: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var supplierSearchQuery by remember { mutableStateOf("") }
    var showSupplierBottomSheet by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }

    var showDeleteDraftDialog by remember { mutableStateOf<Purchase?>(null) }
    var receiveDraftTarget by remember { mutableStateOf<Purchase?>(null) }
    val tabIndex = state.supplierTabIndex

    LaunchedEffect(Unit) { viewModel.loadPurchases() }

    val filteredSuppliers = remember(state.suppliers, supplierSearchQuery) {
        if (supplierSearchQuery.isBlank()) state.suppliers
        else state.suppliers.filter { supplier ->
            supplier.name.contains(supplierSearchQuery, ignoreCase = true) ||
                    supplier.contact.contains(supplierSearchQuery, ignoreCase = true)
        }
    }

    val pendingDrafts = remember(state.purchases) {
        state.purchases.filter { it.status == PurchaseStatus.DRAFT }
    }

    FinancePage("Compras y Proveedores", onBack) { modifier ->
        Box(modifier = modifier) {
            Column(modifier = Modifier.fillMaxSize()) {
                SecondaryTabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = {
                        SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabIndex),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                ) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { viewModel.setSupplierTabIndex(0) },
                        text = { Text("Proveedores", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { viewModel.setSupplierTabIndex(1) },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Pendientes", fontWeight = FontWeight.Bold)
                                if (pendingDrafts.isNotEmpty()) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Text(
                                            text = pendingDrafts.size.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(
                                                horizontal = 6.dp,
                                                vertical = 2.dp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    )
                }

                if (tabIndex == 0) {
                    LazyColumn(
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
                            item { FinanceFeedback(state) }
                        }

                        item {
                            OutlinedTextField(
                                value = supplierSearchQuery,
                                onValueChange = { supplierSearchQuery = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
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
                                            Icon(
                                                Icons.Default.Clear,
                                                contentDescription = "Limpiar"
                                            )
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

                        if (filteredSuppliers.isEmpty() && !state.isLoading) {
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
                                    onSupplierSelected()
                                },
                                onEdit = {
                                    editingSupplier = supplier
                                    showSupplierBottomSheet = true
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 100.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pendingDrafts.isEmpty() && !state.isLoading) {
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
                                            "No hay pedidos pendientes.",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Todos los pedidos a tus proveedores se han completado y recibido en el stock.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        items(pendingDrafts, key = { "draft-${it.docId}" }) { draft ->
                            val supplier = state.suppliers.find { it.id == draft.supplierId }
                            PendingPurchaseCard(
                                purchase = draft,
                                supplier = supplier,
                                busy = state.isActionInProgress,
                                onResume = {
                                    viewModel.loadPurchaseForEditing(draft)
                                    onNewPurchase()
                                },
                                onReceive = {
                                    receiveDraftTarget = draft
                                },
                                onDelete = {
                                    showDeleteDraftDialog = draft
                                }
                            )
                        }
                    }
                }
            }
        }
    }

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

    showDeleteDraftDialog?.let { draft ->
        AlertDialog(
            onDismissRequest = { showDeleteDraftDialog = null },
            title = { Text("Eliminar Pedido Pendiente", fontWeight = FontWeight.Bold) },
            text = { Text("¿Estás seguro de que deseas eliminar este pedido pendiente? Se perderán todos los datos.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePurchaseDraft(draft.docId)
                        showDeleteDraftDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDraftDialog = null }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }

    receiveDraftTarget?.let { draft ->
        val supplier = state.suppliers.find { it.id == draft.supplierId }
        PurchaseReceptionBottomSheet(
            purchase = draft,
            supplier = supplier,
            products = state.products,
            accounts = state.treasuryAccounts,
            busy = state.isActionInProgress,
            onDismiss = { receiveDraftTarget = null },
            onEditInScreen = {
                receiveDraftTarget = null
                viewModel.loadPurchaseForEditing(draft)
                onNewPurchase()
            },
            onConfirmReceive = { amountPaid, methods, paymentDate ->
                val safeDebt = kotlin.math.round((draft.total - amountPaid) * 100.0) / 100.0
                val received = draft.copy(
                    status = PurchaseStatus.RECEIVED,
                    payed = amountPaid,
                    debt = safeDebt,
                    payStatus = if (safeDebt <= 0.0) {
                        com.feliapp.domain.model.finance.PurchasePayStatus.PAID
                    } else {
                        com.feliapp.domain.model.finance.PurchasePayStatus.PENDING
                    },
                    paymentMethod = methods.ifEmpty { null },
                    receivedAt = paymentDate
                )
                receiveDraftTarget = null
                viewModel.confirmPurchase(received)
            }
        )
    }
}

@Composable
private fun PendingPurchaseCard(
    purchase: Purchase,
    supplier: Supplier?,
    busy: Boolean,
    onResume: () -> Unit,
    onReceive: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (supplier != null) {
                        Text(
                            text = supplier.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text("Proveedor Desconocido", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "ID: ${purchase.docId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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

            val itemCount = purchase.items.size
            val totalUnits = purchase.items.sumOf { it.quantity }
            val hasWeight = purchase.items.any { it.saleWeight }
            val unitLabel = if (hasWeight) "kg" else "uds"

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${dateOnly(purchase.createdAt)} · $itemCount art. (${
                        formatQuantity(
                            totalUnits
                        )
                    } $unitLabel)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    money(purchase.total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = !busy,
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                TextButton(
                    enabled = !busy,
                    onClick = onResume
                ) {
                    Text("Editar", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    enabled = !busy,
                    onClick = onReceive,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        "Recepcionar",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierBottomSheet(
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
