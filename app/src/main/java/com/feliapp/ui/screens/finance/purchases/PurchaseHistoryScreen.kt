package com.feliapp.ui.screens.finance.purchases

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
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

    var showDetailModalFor by remember { mutableStateOf<Purchase?>(null) }
    var showPaymentFor by remember { mutableStateOf<Purchase?>(null) }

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

                items(supplierPurchases, key = { "purchase-${it.docId}" }) { purchase ->
                    PurchaseHistoryCard(
                        purchase = purchase,
                        isBeingEdited = state.editingPurchaseId == purchase.docId,
                        busy = state.isActionInProgress,
                        onViewDetail = {
                            showDetailModalFor = purchase
                        },
                        onResume = {
                            viewModel.loadPurchaseForEditing(purchase)
                            onNewPurchase()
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

    showDetailModalFor?.let { purchase ->
        // Si el estado es DRAFT, delegamos la vista al flujo de NewPurchaseScreen para que vea la cotización allí,
        // o abrimos un modal de solo lectura
        if (purchase.status == PurchaseStatus.DRAFT) {
            viewModel.loadPurchaseForEditing(purchase)
            onNewPurchase()
            showDetailModalFor = null
        } else {
            PurchaseDetailBottomSheet(
                purchase = purchase,
                supplierName = selectedSupplier.name,
                busy = state.isActionInProgress,
                onDismiss = { showDetailModalFor = null },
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseDetailBottomSheet(
    purchase: Purchase,
    supplierName: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRegisterPayment: ((Double, List<PaymentMethod>, Long) -> Unit)?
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
                            Text(
                                "Cantidad: ${formatQuantity(item.quantity)} ${if (item.saleWeight) "kg" else "uds"} · Costo unitario: ${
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
            } else if (!isDraft) {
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
                        enabled = !busy && totalPaymentCalculated > 0.0,
                        onClick = {
                            onRegisterPayment?.invoke(
                                totalPaymentCalculated,
                                paymentMethods,
                                paymentDate
                            )
                        },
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
