package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.customers.isAnonymousCustomerId
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.OrderCreditNoteItem
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.model.order.calculateOrderDeliveryProgress
import com.feliapp.domain.model.order.toFormattedDate
import com.feliapp.ui.screens.finance.TreasuryAccountChipRow
import com.feliapp.ui.screens.finance.defaultAccountIdForType
import com.feliapp.ui.screens.finance.formatQuantity
import com.feliapp.ui.screens.finance.money

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderDetailBottomSheet(
    order: OrderModel,
    treasuryAccounts: List<TreasuryAccountOption> = emptyList(),
    busy: Boolean = false,
    onUpdateDelivery: ((List<Double>) -> Unit)? = null,
    onCancelOrder: ((reason: String, returnStock: Boolean, depositDisposition: String?) -> Unit)? = null,
    onEditInPos: ((depositDisposition: String?) -> Unit)? = null,
    onCreateCreditNote: ((
        amount: Double,
        reason: String,
        returnStock: Boolean,
        returnedItems: List<OrderCreditNoteItem>,
        refundDisposition: String,
        refundAccountId: String?,
        reopenPayment: Boolean
    ) -> Unit)? = null,
    onReopenCreditNotePayment: ((creditNoteId: String) -> Unit)? = null
) {
    val isCancelled = order.status == OrderStatus.CANCELLED
    val isPaid = order.payStatus == OrderPayStatus.PAID ||
            (order.total > 0.0 && (order.total - order.payed) <= 0.005)
    val hasRegisteredCustomer = !isAnonymousCustomerId(order.client)
    val deliveryProgress = remember(order.items, order.deliveryStatus) {
        calculateOrderDeliveryProgress(order.items, order.deliveryStatus)
    }
    val showDeliveryDetails = !isCancelled &&
            (deliveryProgress.nextDeliveryStatus == "PENDING" || deliveryProgress.isPartiallyDelivered)

    var showDeliveryDialog by remember(order.docId) { mutableStateOf(false) }
    var showCancelDialog by remember(order.docId) { mutableStateOf(false) }
    var showEditPosDialog by remember(order.docId) { mutableStateOf(false) }
    var showCreditNoteDialog by remember(order.docId) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Orden ${order.id}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = order.createdAt.toFormattedDate(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AssistChip(
                onClick = {},
                label = { Text("${order.items.size} artículos") },
                leadingIcon = {
                    Icon(
                        Icons.Default.Receipt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isCancelled) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ORDEN ANULADA",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            if (!order.cancelReason.isNullOrBlank()) {
                                Text(
                                    text = "Motivo: ${order.cancelReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            val stockText =
                                if (order.stockReturned == true) "Stock devuelto" else "Sin devolución de stock"
                            val depositText = when (order.depositDisposition) {
                                "CREDIT" -> " · Seña a favor en CC"
                                "REFUNDED" -> " · Seña devuelta"
                                else -> ""
                            }
                            Text(
                                text = "$stockText$depositText",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            if (showDeliveryDetails) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pendiente de retiro",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Retirado: ${formatQuantity(deliveryProgress.totalDelivered)} / ${
                                        formatQuantity(
                                            deliveryProgress.totalOrdered
                                        )
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            if (onUpdateDelivery != null) {
                                TextButton(
                                    enabled = !busy,
                                    onClick = { showDeliveryDialog = true }
                                ) {
                                    Text("Gestionar retiro")
                                }
                            }
                        }
                    }
                }
            }

            if (order.items.isEmpty()) {
                item {
                    Text(
                        "Sin productos cargados en esta orden.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                itemsIndexed(order.items) { _, item ->
                    OrderItemRow(
                        item = item,
                        showDeliveryQty = showDeliveryDetails,
                        deliveryStatus = order.deliveryStatus
                    )
                }
            }

            order.comments?.let { comment ->
                if (comment.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    "Comentarios u Observaciones",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            val isInternalOrder =
                order.pricingMode == "INTERNAL_COST" || order.pricing?.pricingMode == "INTERNAL_COST"
            if (isInternalOrder) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Consumo interno · Facturado al costo exacto (excluido de ventas)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            val grossSubtotal = order.pricing?.grossSubtotal ?: order.items.sumOf { it.subtotal }
            val volumeDiscount = order.pricing?.volumeDiscount ?: 0.0
            val promoDiscount =
                order.pricing?.promotionDiscount ?: (order.promotionDiscount ?: 0.0)
            val customerDiscount =
                order.pricing?.customerDiscount ?: (order.customerDiscount ?: 0.0)
            val customerDiscountPercent =
                order.pricing?.customerDiscountPercent ?: (order.customerDiscountPercent ?: 0.0)
            val manualDiscount = order.pricing?.manualDiscount ?: (order.discount)
            val hasDiscounts =
                volumeDiscount > 0 || promoDiscount > 0 || customerDiscount > 0 || manualDiscount > 0 || !order.appliedPromotions.isNullOrEmpty()

            if (hasDiscounts) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.LocalOffer,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Descuentos y Ofertas Aplicadas",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            ResumenDetailRow("Subtotal bruto:", money(grossSubtotal))

                            if (volumeDiscount > 0.0) {
                                ResumenDetailRow(
                                    "Descuento por volumen:",
                                    "-${money(volumeDiscount)}",
                                    highlight = true
                                )
                            }
                            if (promoDiscount > 0.0) {
                                ResumenDetailRow(
                                    "Descuento por promociones:",
                                    "-${money(promoDiscount)}",
                                    highlight = true
                                )
                            }
                            if (customerDiscount > 0.0) {
                                val pctLabel =
                                    if (customerDiscountPercent > 0.0) " (${customerDiscountPercent}%)" else ""
                                ResumenDetailRow(
                                    "Descuento cliente$pctLabel:",
                                    "-${money(customerDiscount)}",
                                    highlight = true
                                )
                            }
                            if (manualDiscount > 0.0) {
                                ResumenDetailRow(
                                    "Descuento manual:",
                                    "-${money(manualDiscount)}",
                                    highlight = true
                                )
                            }
                            order.appliedPromotions.orEmpty().forEach { promo ->
                                ResumenDetailRow(
                                    "Promo '${promo.name}':",
                                    "-${money(promo.discount)}",
                                    highlight = true
                                )
                            }
                        }
                    }
                }
            }

            val notes = order.creditNotes.orEmpty()
            if (notes.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Notas de Crédito / Cambios (${notes.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            notes.forEach { note ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = note.reason.ifBlank { "Nota de crédito" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = money(note.amount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    val dispLabel = if (note.refundDisposition == "CASH_REFUND") {
                                        "Reintegro en caja"
                                    } else {
                                        "Crédito en cuenta"
                                    }
                                    val stockLabel =
                                        if (note.stockReturned) " · Stock devuelto" else ""
                                    val reopenLabel =
                                        if (note.reopenedPayment) " · Saldo reabierto (${money(note.reopenedAmount)})" else ""
                                    Text(
                                        text = "$dispLabel$stockLabel$reopenLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (
                                        onReopenCreditNotePayment != null &&
                                        !isCancelled &&
                                        note.refundDisposition == "CASH_REFUND" &&
                                        !note.stockReturned &&
                                        !note.reopenedPayment &&
                                        note.amount > 0.0 &&
                                        order.payed > 0.0
                                    ) {
                                        TextButton(
                                            enabled = !busy,
                                            onClick = { onReopenCreditNotePayment(note.id) }
                                        ) {
                                            Text("Reabrir cobro de esta nota")
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = 0.4f
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Total Final",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    money(order.total),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Monto cobrado: ${money(order.payed)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val rest = if (isCancelled) 0.0 else (order.total - order.payed).coerceAtLeast(0.0)
                if (rest > 0) {
                    Text(
                        "Saldo pendiente: ${money(rest)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        if (isCancelled) "Anulada" else "Saldado",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCancelled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (!isCancelled) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isPaid && onEditInPos != null) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = { showEditPosDialog = true }
                    ) {
                        Text("Editar en POS")
                    }
                }
                if (!isPaid && onCancelOrder != null) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = { showCancelDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Anular orden")
                    }
                }
                if (isPaid && onCreateCreditNote != null) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = { showCreditNoteDialog = true }
                    ) {
                        Text("Nota de Crédito / Cambio")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    if (showDeliveryDialog && onUpdateDelivery != null) {
        DeliveryUpdateDialog(
            order = order,
            onDismiss = { showDeliveryDialog = false },
            onConfirm = { quantities ->
                showDeliveryDialog = false
                onUpdateDelivery(quantities)
            }
        )
    }

    if (showCancelDialog && onCancelOrder != null) {
        CancelOrderDialog(
            order = order,
            hasRegisteredCustomer = hasRegisteredCustomer,
            onDismiss = { showCancelDialog = false },
            onConfirm = { reason, returnStock, depositDisposition ->
                showCancelDialog = false
                onCancelOrder(reason, returnStock, depositDisposition)
            }
        )
    }

    if (showEditPosDialog && onEditInPos != null) {
        EditInPosDialog(
            order = order,
            hasRegisteredCustomer = hasRegisteredCustomer,
            onDismiss = { showEditPosDialog = false },
            onConfirm = { depositDisposition ->
                showEditPosDialog = false
                onEditInPos(depositDisposition)
            }
        )
    }

    if (showCreditNoteDialog && onCreateCreditNote != null) {
        CreditNoteDialog(
            order = order,
            hasRegisteredCustomer = hasRegisteredCustomer,
            treasuryAccounts = treasuryAccounts,
            onDismiss = { showCreditNoteDialog = false },
            onConfirm = { amount, reason, returnStock, returnedItems, disposition, accountId, reopenPayment ->
                showCreditNoteDialog = false
                onCreateCreditNote(
                    amount,
                    reason,
                    returnStock,
                    returnedItems,
                    disposition,
                    accountId,
                    reopenPayment
                )
            }
        )
    }
}

@Composable
private fun DeliveryUpdateDialog(
    order: OrderModel,
    onDismiss: () -> Unit,
    onConfirm: (List<Double>) -> Unit
) {
    val qtyInputs = remember(order.docId) {
        mutableStateListOf<String>().apply {
            order.items.forEach { item ->
                val defaultDeliv =
                    if (order.deliveryStatus == "PENDING") 0.0 else item.quantity.toDouble()
                val current = (item.deliveredQuantity?.toDouble() ?: defaultDeliv).coerceIn(
                    0.0,
                    item.quantity.toDouble()
                )
                add(if (current % 1.0 == 0.0) current.toLong().toString() else current.toString())
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gestionar retiro") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = {
                        order.items.forEachIndexed { idx, item ->
                            qtyInputs[idx] = if (item.quantity % 1f == 0f) {
                                item.quantity.toInt().toString()
                            } else {
                                item.quantity.toString()
                            }
                        }
                    }
                ) {
                    Text("Marcar todo entregado")
                }
                order.items.forEachIndexed { idx, item ->
                    OutlinedTextField(
                        value = qtyInputs.getOrElse(idx) { "0" },
                        onValueChange = { qtyInputs[idx] = it.replace(',', '.') },
                        label = { Text("${item.article} (máx ${formatQuantity(item.quantity.toDouble())})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val values = order.items.mapIndexed { idx, item ->
                        (qtyInputs.getOrNull(idx)?.toDoubleOrNull() ?: 0.0)
                            .coerceIn(0.0, item.quantity.toDouble())
                    }
                    onConfirm(values)
                }
            ) {
                Text("Guardar retiro")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CancelOrderDialog(
    order: OrderModel,
    hasRegisteredCustomer: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, returnStock: Boolean, depositDisposition: String?) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var returnStock by remember { mutableStateOf(true) }
    var depositDisposition by remember {
        mutableStateOf(if (hasRegisteredCustomer) "CREDIT" else "REFUNDED")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Anular Orden ${order.id}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Motivo de anulación *") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Devolver stock al inventario",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = returnStock, onCheckedChange = { returnStock = it })
                }
                if (order.payed > 0.0) {
                    Text(
                        "Seña abonada (${money(order.payed)}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasRegisteredCustomer) {
                            FilterChip(
                                selected = depositDisposition == "CREDIT",
                                onClick = { depositDisposition = "CREDIT" },
                                label = { Text("A favor en CC") }
                            )
                        }
                        FilterChip(
                            selected = depositDisposition == "REFUNDED",
                            onClick = { depositDisposition = "REFUNDED" },
                            label = { Text("Devuelta") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = reason.isNotBlank(),
                onClick = {
                    onConfirm(
                        reason.trim(),
                        returnStock,
                        if (order.payed > 0.0) depositDisposition else null
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Anular orden")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Volver") }
        }
    )
}

@Composable
private fun EditInPosDialog(
    order: OrderModel,
    hasRegisteredCustomer: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (depositDisposition: String?) -> Unit
) {
    var depositDisposition by remember {
        mutableStateOf(if (hasRegisteredCustomer) "CREDIT" else "REFUNDED")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar en POS") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Se anulará la orden pendiente devolviendo su stock y se cargarán sus productos en el carrito para editarla.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (order.payed > 0.0) {
                    Text(
                        "Seña registrada (${money(order.payed)}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasRegisteredCustomer) {
                            FilterChip(
                                selected = depositDisposition == "CREDIT",
                                onClick = { depositDisposition = "CREDIT" },
                                label = { Text("A favor en CC") }
                            )
                        }
                        FilterChip(
                            selected = depositDisposition == "REFUNDED",
                            onClick = { depositDisposition = "REFUNDED" },
                            label = { Text("Devuelta") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(if (order.payed > 0.0) depositDisposition else null)
                }
            ) {
                Text("Continuar en POS")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CreditNoteDialog(
    order: OrderModel,
    hasRegisteredCustomer: Boolean,
    treasuryAccounts: List<TreasuryAccountOption>,
    onDismiss: () -> Unit,
    onConfirm: (
        amount: Double,
        reason: String,
        returnStock: Boolean,
        returnedItems: List<OrderCreditNoteItem>,
        refundDisposition: String,
        refundAccountId: String?,
        reopenPayment: Boolean
    ) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var returnStock by remember { mutableStateOf(false) }
    var refundDisposition by remember {
        mutableStateOf(if (hasRegisteredCustomer) "CREDIT" else "CASH_REFUND")
    }
    var refundAccountId by remember(treasuryAccounts) {
        mutableStateOf(defaultAccountIdForType(treasuryAccounts, PaymentType.CASH))
    }
    var reopenPayment by remember { mutableStateOf(false) }

    val selectedFlags = remember(order.docId) {
        mutableStateListOf<Boolean>().apply { repeat(order.items.size) { add(false) } }
    }
    val itemQtys = remember(order.docId) {
        mutableStateListOf<String>().apply {
            order.items.forEach {
                add(
                    if (it.quantity % 1f == 0f) it.quantity.toInt()
                        .toString() else it.quantity.toString()
                )
            }
        }
    }

    val amount = amountInput.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val needsAccount = refundDisposition == "CASH_REFUND" && amount > 0.0
    val canReopen =
        refundDisposition == "CASH_REFUND" && !returnStock && amount > 0.0 && hasRegisteredCustomer

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nota de Crédito / Cambio") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Motivo *") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.replace(',', '.') },
                    label = { Text("Monto ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Devolver mercadería al stock",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = returnStock, onCheckedChange = { returnStock = it })
                }

                if (returnStock) {
                    order.items.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Checkbox(
                                checked = selectedFlags[idx],
                                onCheckedChange = { selectedFlags[idx] = it }
                            )
                            Text(
                                text = item.article,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (selectedFlags[idx]) {
                                OutlinedTextField(
                                    value = itemQtys[idx],
                                    onValueChange = { itemQtys[idx] = it.replace(',', '.') },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.width(76.dp)
                                )
                            }
                        }
                    }
                }

                if (amount > 0.0) {
                    Text(
                        "Destino del reintegro:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasRegisteredCustomer) {
                            FilterChip(
                                selected = refundDisposition == "CREDIT",
                                onClick = { refundDisposition = "CREDIT" },
                                label = { Text("Crédito en CC") }
                            )
                        }
                        FilterChip(
                            selected = refundDisposition == "CASH_REFUND",
                            onClick = { refundDisposition = "CASH_REFUND" },
                            label = { Text("Reintegro caja") }
                        )
                    }
                    if (needsAccount) {
                        TreasuryAccountChipRow(
                            label = "Cuenta de egreso",
                            accounts = treasuryAccounts,
                            selectedAccountId = refundAccountId,
                            onSelect = { refundAccountId = it }
                        )
                    }
                    if (canReopen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Reabrir saldo pendiente",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = reopenPayment,
                                onCheckedChange = { reopenPayment = it })
                        }
                    }
                }
            }
        },
        confirmButton = {
            val validAccount = !needsAccount || !refundAccountId.isNullOrBlank()
            Button(
                enabled = reason.isNotBlank() && validAccount,
                onClick = {
                    val returned = if (returnStock) {
                        order.items.mapIndexedNotNull { idx, item ->
                            if (!selectedFlags[idx]) return@mapIndexedNotNull null
                            val qty = (itemQtys[idx].toDoubleOrNull() ?: 0.0)
                                .coerceIn(0.0, item.quantity.toDouble())
                            if (qty <= 0.0) return@mapIndexedNotNull null
                            OrderCreditNoteItem(
                                productId = item.productId,
                                article = item.article,
                                quantity = qty
                            )
                        }
                    } else emptyList()
                    onConfirm(
                        amount,
                        reason.trim(),
                        returnStock,
                        returned,
                        refundDisposition,
                        if (needsAccount) refundAccountId else null,
                        canReopen && reopenPayment
                    )
                }
            ) {
                Text("Emitir NC")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun OrderItemRow(
    item: OrderItem,
    showDeliveryQty: Boolean = false,
    deliveryStatus: String? = null
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    item.article,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    money(item.subtotal),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "${item.branch} · ${item.quantity} x ${money(item.unitPrice)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (showDeliveryQty) {
                val defaultDeliv =
                    if (deliveryStatus == "PENDING") 0.0 else item.quantity.toDouble()
                val delivered = item.deliveredQuantity?.toDouble() ?: defaultDeliv
                Text(
                    text = "Retirado: ${formatQuantity(delivered)} / ${formatQuantity(item.quantity.toDouble())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (item.originalPrice != null && item.originalPrice != item.unitPrice) {
                Text(
                    "Precio lista: ${money(item.originalPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item.promotionName?.let { promoName ->
                Text(
                    "Promoción aplicada: $promoName",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ResumenDetailRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
