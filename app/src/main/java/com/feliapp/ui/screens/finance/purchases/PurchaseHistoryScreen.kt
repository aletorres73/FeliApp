package com.feliapp.ui.screens.finance.purchases

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchasePayStatus
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.ui.screens.finance.FinancePage
import com.feliapp.ui.screens.finance.dateOnly
import com.feliapp.ui.screens.finance.formatQuantity
import com.feliapp.ui.screens.finance.money
import com.feliapp.ui.viewmodel.FinanceViewModel

@Composable
fun PurchaseHistoryScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onNewPurchase: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val selectedSupplier = state.selectedSupplier

    var showSupplierBottomSheet by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }

    var activePurchaseSheetFor by remember { mutableStateOf<Purchase?>(null) }
    var statusFilter by remember { mutableStateOf<PurchaseStatus?>(null) }
    var payFilter by remember { mutableStateOf<String>("ALL") } // ALL, PAID, PENDING, PARTIAL

    val supplierPurchases = state.supplierPurchases
    val filteredPurchases = remember(supplierPurchases, statusFilter, payFilter) {
        supplierPurchases.filter { purchase ->
            val matchesStatus = statusFilter == null || purchase.status == statusFilter
            val matchesPay = when (payFilter) {
                "PAID" -> purchase.payStatus == PurchasePayStatus.PAID
                "PENDING" -> purchase.payStatus == PurchasePayStatus.PENDING && purchase.payed <= 0.009
                "PARTIAL" -> purchase.payed > 0.009 && purchase.debt > 0.009
                else -> true
            }
            matchesStatus && matchesPay
        }
    }

    LaunchedEffect(Unit) {
        if (selectedSupplier != null) {
            viewModel.loadMoreSupplierPurchases(selectedSupplier.id)
        }
    }

    if (selectedSupplier == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    FinancePage("Historial Proveedor", onBack) { modifier ->
        Box(modifier = modifier) {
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
                item {
                    OutlinedButton(
                        onClick = onBack,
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
                                onNewPurchase()
                            }
                        ) {
                            Text("+ Nuevo Pedido")
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                null to "Todas",
                                PurchaseStatus.DRAFT to "Borrador",
                                PurchaseStatus.RECEIVED to "Recepcionada",
                                PurchaseStatus.CANCELLED to "Cancelada"
                            ).forEach { (status, label) ->
                                FilterChip(
                                    selected = statusFilter == status,
                                    onClick = { statusFilter = status },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to "Pago: Todos",
                                "PAID" to "Pagada",
                                "PENDING" to "Pendiente",
                                "PARTIAL" to "Parcial"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = payFilter == key,
                                    onClick = { payFilter = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                if (filteredPurchases.isEmpty() && !state.isLoading) {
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
                                    if (supplierPurchases.isEmpty()) {
                                        "Todavía no hay compras registradas para este proveedor."
                                    } else {
                                        "Ninguna compra coincide con los filtros seleccionados."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (supplierPurchases.isEmpty()) {
                                    Button(
                                        onClick = {
                                            viewModel.clearDraft()
                                            onNewPurchase()
                                        },
                                        modifier = Modifier.padding(top = 8.dp)
                                    ) {
                                        Text("Crear Primer Pedido")
                                    }
                                }
                            }
                        }
                    }
                }

                items(filteredPurchases, key = { "purchase-${it.docId}" }) { purchase ->
                    PurchaseHistoryCard(
                        purchase = purchase,
                        isBeingEdited = state.editingPurchaseId == purchase.docId,
                        busy = state.isActionInProgress,
                        onViewDetail = {
                            activePurchaseSheetFor = purchase
                        },
                        onResume = {
                            viewModel.loadPurchaseForEditing(purchase)
                            onNewPurchase()
                        },
                        onPayOrReceive = { activePurchaseSheetFor = purchase }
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

    activePurchaseSheetFor?.let { purchase ->
        val supplierForPurchase =
            state.suppliers.find { it.id == purchase.supplierId } ?: selectedSupplier
        PurchaseReceptionBottomSheet(
            purchase = purchase,
            supplier = supplierForPurchase,
            products = state.products,
            accounts = state.treasuryAccounts,
            busy = state.isActionInProgress,
            onDismiss = { activePurchaseSheetFor = null },
            onEditInScreen = if (purchase.status == PurchaseStatus.DRAFT) {
                {
                    activePurchaseSheetFor = null
                    viewModel.loadPurchaseForEditing(purchase)
                    onNewPurchase()
                }
            } else null,
            onConfirmReceive = if (purchase.status == PurchaseStatus.DRAFT) {
                { amountPaid, methods, selectedDate ->
                    val safeDebt = kotlin.math.round((purchase.total - amountPaid) * 100.0) / 100.0
                    val received = purchase.copy(
                        status = PurchaseStatus.RECEIVED,
                        payed = amountPaid,
                        debt = safeDebt,
                        payStatus = if (safeDebt <= 0.0) {
                            com.feliapp.domain.model.finance.PurchasePayStatus.PAID
                        } else {
                            com.feliapp.domain.model.finance.PurchasePayStatus.PENDING
                        },
                        paymentMethod = methods.ifEmpty { null },
                        receivedAt = selectedDate
                    )
                    activePurchaseSheetFor = null
                    viewModel.confirmPurchase(received)
                }
            } else null,
            onRegisterPayment = if (purchase.status == PurchaseStatus.RECEIVED) {
                { amount, methods, selectedDate ->
                    viewModel.registerPurchasePayment(
                        purchase.docId,
                        purchase.supplierId,
                        amount,
                        methods,
                        selectedDate
                    )
                    activePurchaseSheetFor = null
                }
            } else null
        )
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
    onPayOrReceive: () -> Unit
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
                        onClick = onResume,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("✏️ Editar", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        enabled = !busy,
                        onClick = onPayOrReceive,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            "📥 Recepcionar",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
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
                            onClick = onPayOrReceive,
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


