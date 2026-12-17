package com.feliapp.ui.screens.finance.purchases

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.PurchaseType
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.model.product.Product
import com.feliapp.ui.screens.finance.TreasuryAccountChipRow
import com.feliapp.ui.screens.finance.dateOnly
import com.feliapp.ui.screens.finance.defaultAccountIdForType
import com.feliapp.ui.screens.finance.formatQuantity
import com.feliapp.ui.screens.finance.money
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

private fun round2(v: Double): Double = round(v * 100.0) / 100.0

private fun formatCleanAmount(value: Double): String {
    val r = round2(value)
    return if (r == r.toLong().toDouble()) r.toLong().toString()
    else String.format(Locale.US, "%.2f", r).trimEnd('0').trimEnd('.')
}

private fun paymentTypeLabel(type: PaymentType): String = when (type) {
    PaymentType.CASH -> "Efectivo"
    PaymentType.TRANSFER -> "Transferencia"
    PaymentType.CARD -> "Tarjeta"
    PaymentType.QR -> "QR"
    PaymentType.MIXED -> "Mixto"
}

private data class SupplierBalanceStatus(
    val label: String,
    val isDebtor: Boolean,
    val isCredit: Boolean
)

private fun supplierBalanceStatus(balance: Double): SupplierBalanceStatus = when {
    balance > 0.001 -> SupplierBalanceStatus("DEUDOR", isDebtor = true, isCredit = false)
    balance < -0.001 -> SupplierBalanceStatus("A FAVOR", isDebtor = false, isCredit = true)
    else -> SupplierBalanceStatus("AL DÍA", isDebtor = false, isCredit = false)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PurchaseReceptionBottomSheet(
    purchase: Purchase,
    supplier: Supplier?,
    products: List<Product> = emptyList(),
    accounts: List<TreasuryAccountOption> = emptyList(),
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReceive: ((amountPaid: Double, methods: List<PaymentMethod>, paymentDate: Long) -> Unit)? = null,
    onRegisterPayment: ((amountPaid: Double, methods: List<PaymentMethod>, paymentDate: Long) -> Unit)? = null,
    onEditInScreen: (() -> Unit)? = null
) {
    val isDraft = purchase.status == PurchaseStatus.DRAFT
    val currentPurchaseDebt = round2(purchase.debt)
    val hasPendingDebt = !isDraft && currentPurchaseDebt > 0.001
    val canPay = isDraft || hasPendingDebt

    var cashText by remember(purchase.docId) { mutableStateOf("") }
    var transferText by remember(purchase.docId) { mutableStateOf("") }
    var cardText by remember(purchase.docId) { mutableStateOf("") }
    var qrText by remember(purchase.docId) { mutableStateOf("") }
    var cashAccountId by remember(purchase.docId, accounts) {
        mutableStateOf(defaultAccountIdForType(accounts, PaymentType.CASH))
    }
    var transferAccountId by remember(purchase.docId, accounts) {
        mutableStateOf(defaultAccountIdForType(accounts, PaymentType.TRANSFER))
    }
    var cardAccountId by remember(purchase.docId, accounts) {
        mutableStateOf(defaultAccountIdForType(accounts, PaymentType.CARD))
    }
    var qrAccountId by remember(purchase.docId, accounts) {
        mutableStateOf(defaultAccountIdForType(accounts, PaymentType.QR))
    }
    var paymentDate by remember(purchase.docId) { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val cash = round2((cashText.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
    val transfer =
        round2((transferText.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
    val card = round2((cardText.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
    val qr = round2((qrText.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))

    val paymentMethods = remember(
        cash,
        transfer,
        card,
        qr,
        cashAccountId,
        transferAccountId,
        cardAccountId,
        qrAccountId
    ) {
        listOf(
            PaymentMethod(PaymentType.CASH, cash, cashAccountId),
            PaymentMethod(PaymentType.TRANSFER, transfer, transferAccountId),
            PaymentMethod(PaymentType.CARD, card, cardAccountId),
            PaymentMethod(PaymentType.QR, qr, qrAccountId)
        ).filter { it.amount > 0.0 }
    }

    val amountPaidNow = round2(paymentMethods.sumOf { it.amount })
    val targetAmount =
        if (isDraft) round2(purchase.total) else currentPurchaseDebt.coerceAtLeast(0.0)
    val pendingAfterOp = round2(targetAmount - amountPaidNow)
    val isOverpaying = amountPaidNow > targetAmount + 0.001 && targetAmount > 0.0

    val changedCosts = remember(purchase.items, products, isDraft) {
        if (!isDraft) emptyList()
        else purchase.items.mapNotNull { item ->
            val prod = products.find { it.id == item.productId } ?: return@mapNotNull null
            val oldCost = prod.cost.toDouble()
            if (abs(oldCost - item.unitCost) > 0.001) Pair(item, oldCost) else null
        }
    }

    val prevSupplierBalance = round2(supplier?.currentBalance ?: 0.0)
    val balanceDelta = if (isDraft) {
        round2(purchase.total - amountPaidNow)
    } else {
        round2(-amountPaidNow)
    }
    val nextSupplierBalance = round2(prevSupplierBalance + balanceDelta)
    val prevStatus = supplierBalanceStatus(prevSupplierBalance)
    val nextStatus = supplierBalanceStatus(nextSupplierBalance)

    val totalUnits = purchase.items.sumOf { it.quantity }
    val hasWeight = purchase.items.any { it.saleWeight }

    fun fillFullMethod(target: PaymentType) {
        val formatted = if (targetAmount > 0.0) formatCleanAmount(targetAmount) else ""
        cashText = if (target == PaymentType.CASH) formatted else ""
        transferText = if (target == PaymentType.TRANSFER) formatted else ""
        cardText = if (target == PaymentType.CARD) formatted else ""
        qrText = if (target == PaymentType.QR) formatted else ""
    }

    fun clearPayments() {
        cashText = ""
        transferText = ""
        cardText = ""
        qrText = ""
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isDraft -> "Recepción de Mercadería"
                            hasPendingDebt -> "Registrar Pago de Compra"
                            else -> "Detalle de Compra"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${purchase.docId} · ${dateOnly(purchase.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isDraft) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isDraft) "RECEPCIÓN" else "RECIBIDO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDraft) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Proveedor y saldo actual
            if (supplier != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = supplier.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SupplierStatusBadge(status = prevStatus, amount = abs(prevSupplierBalance))
                }
            }

            // Banner de edición para borradores
            if (isDraft && onEditInScreen != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "¿Llegaron cantidades o costos distintos?",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onEditInScreen, enabled = !busy) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Editar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // KPIs rápidos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedCard(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "ARTÍCULOS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${purchase.items.size} ítems · ${formatQuantity(totalUnits)} ${if (hasWeight) "kg/u" else "uds"}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                OutlinedCard(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "TOTAL COMPROBANTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            money(purchase.total),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Cambios de costo integrados (reemplaza CostReviewBottomSheet)
            if (isDraft && changedCosts.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Cambios de costo detectados (${changedCosts.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Se actualizará el costo unitario al ingresar. El precio de venta se conserva para ajustarlo desde Stock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        changedCosts.forEach { (item, oldCost) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.article,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${money(oldCost)} → ${money(item.unitCost)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }

            // Lista de artículos compacta
            Text(
                text = "Detalle de mercadería (${purchase.items.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedCard(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    purchase.items.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val title = if (item.branch.isNotBlank()) {
                                    "${item.branch.uppercase()} · ${item.article}"
                                } else item.article
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val detailText = if (item.purchaseType == PurchaseType.BULK) {
                                    "${formatQuantity(item.bulks)} bulto(s) (${formatQuantity(item.quantity)} ${if (item.saleWeight) "kg" else "uds"}) × ${
                                        money(
                                            item.unitCost
                                        )
                                    }"
                                } else {
                                    "${formatQuantity(item.quantity)} ${if (item.saleWeight) "kg" else "uds"} × ${
                                        money(
                                            item.unitCost
                                        )
                                    }"
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = money(item.subtotal),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (index < purchase.items.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }

            // Pagos previos (para compras ya recibidas)
            if (!isDraft && !purchase.paymentMethod.isNullOrEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pagos previos registrados",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        purchase.paymentMethod.forEach { method ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "${paymentTypeLabel(method.type)}: ${money(method.amount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (canPay) {
                HorizontalDivider()

                // Fecha de imputación + chips rápidos
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isDraft) "Pago en este acto (opcional)" else "Registrar nuevo pago",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        enabled = !busy,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = "Fecha",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(dateOnly(paymentDate), style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Acciones rápidas de carga 100% / Cta. Cte.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isDraft) {
                        FilterChip(
                            selected = amountPaidNow == 0.0,
                            onClick = { clearPayments() },
                            enabled = !busy,
                            label = {
                                Text(
                                    "Cta. Cte. ($0)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                    FilterChip(
                        selected = cash > 0.0 && abs(cash - targetAmount) < 0.01 && transfer == 0.0 && card == 0.0 && qr == 0.0,
                        onClick = { fillFullMethod(PaymentType.CASH) },
                        enabled = !busy && targetAmount > 0.0,
                        label = {
                            Text(
                                "100% Efectivo",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = transfer > 0.0 && abs(transfer - targetAmount) < 0.01 && cash == 0.0 && card == 0.0 && qr == 0.0,
                        onClick = { fillFullMethod(PaymentType.TRANSFER) },
                        enabled = !busy && targetAmount > 0.0,
                        label = {
                            Text(
                                "100% Transf.",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = qr > 0.0 && abs(qr - targetAmount) < 0.01 && cash == 0.0 && transfer == 0.0 && card == 0.0,
                        onClick = { fillFullMethod(PaymentType.QR) },
                        enabled = !busy && targetAmount > 0.0,
                        label = { Text("100% QR", style = MaterialTheme.typography.labelSmall) }
                    )
                }

                // Grilla 2x2 de medios de pago
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cashText,
                        onValueChange = { cashText = it },
                        label = { Text("Efectivo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                    OutlinedTextField(
                        value = transferText,
                        onValueChange = { transferText = it },
                        label = { Text("Transferencia") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        enabled = !busy,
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
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                    OutlinedTextField(
                        value = qrText,
                        onValueChange = { qrText = it },
                        label = { Text("QR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                }

                if (cash > 0.0) {
                    TreasuryAccountChipRow(
                        label = "Cuenta para Efectivo",
                        accounts = accounts,
                        selectedAccountId = cashAccountId,
                        onSelect = { cashAccountId = it }
                    )
                }
                if (transfer > 0.0) {
                    TreasuryAccountChipRow(
                        label = "Cuenta para Transferencia",
                        accounts = accounts,
                        selectedAccountId = transferAccountId,
                        onSelect = { transferAccountId = it }
                    )
                }
                if (card > 0.0) {
                    TreasuryAccountChipRow(
                        label = "Cuenta para Tarjeta",
                        accounts = accounts,
                        selectedAccountId = cardAccountId,
                        onSelect = { cardAccountId = it }
                    )
                }
                if (qr > 0.0) {
                    TreasuryAccountChipRow(
                        label = "Cuenta para QR",
                        accounts = accounts,
                        selectedAccountId = qrAccountId,
                        onSelect = { qrAccountId = it }
                    )
                }

                // Resumen de la operación
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!isDraft) {
                        SummaryLine("Pagado anteriormente", money(purchase.payed))
                        SummaryLine("Deuda de esta compra", money(currentPurchaseDebt))
                    }
                    SummaryLine(
                        label = "Monto a abonar ahora",
                        value = money(amountPaidNow),
                        highlight = true
                    )
                    SummaryLine(
                        label = if (pendingAfterOp < 0) "Excedente a favor en cuenta" else "Saldo pendiente de esta compra",
                        value = money(abs(pendingAfterOp)),
                        isError = pendingAfterOp > 0.001
                    )
                }

                if (isOverpaying) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Estás abonando ${money(abs(pendingAfterOp))} por encima de este comprobante. Ese excedente se descontará del saldo acumulado del proveedor (o quedará a favor).",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Impacto en vivo en Cuenta del Proveedor
                if (supplier != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "IMPACTO EN CUENTA DE ${supplier.name.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SummaryLine(
                                label = "Saldo actual",
                                value = "${prevStatus.label} · ${money(abs(prevSupplierBalance))}"
                            )
                            val deltaLabel = when {
                                balanceDelta > 0.001 -> "+${money(balanceDelta)} (aumenta deuda)"
                                balanceDelta < -0.001 -> "-${money(abs(balanceDelta))} (reduce deuda / a favor)"
                                else -> "${money(0.0)} (sin variación)"
                            }
                            SummaryLine(
                                label = "Movimiento de esta acción",
                                value = deltaLabel,
                                isError = balanceDelta > 0.001
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nuevo saldo proyectado",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                SupplierStatusBadge(
                                    status = nextStatus,
                                    amount = abs(nextSupplierBalance)
                                )
                            }
                        }
                    }
                }
            } else {
                // Compra ya pagada (solo lectura)
                SummaryLine("Monto pagado", money(purchase.payed), highlight = true)
                SummaryLine("Saldo pendiente", money(purchase.debt))
            }

            // Botones de acción
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                if (!canPay) {
                    Button(
                        onClick = onDismiss,
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text("Cerrar")
                    }
                } else {
                    TextButton(onClick = onDismiss, enabled = !busy) {
                        Text("Cancelar")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !busy && (isDraft || amountPaidNow > 0.0),
                        onClick = {
                            if (isDraft) {
                                onConfirmReceive?.invoke(amountPaidNow, paymentMethods, paymentDate)
                            } else {
                                onRegisterPayment?.invoke(
                                    amountPaidNow,
                                    paymentMethods,
                                    paymentDate
                                )
                            }
                        },
                        shape = MaterialTheme.shapes.large
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (busy) "Procesando..."
                            else if (isDraft) "Confirmar e Ingresar"
                            else "Registrar Pago",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = paymentDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { paymentDate = it }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    highlight: Boolean = false,
    isError: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight || isError) FontWeight.Bold else FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = when {
                isError -> MaterialTheme.colorScheme.error
                highlight -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

@Composable
private fun SupplierStatusBadge(
    status: SupplierBalanceStatus,
    amount: Double
) {
    val containerColor = when {
        status.isDebtor -> MaterialTheme.colorScheme.errorContainer
        status.isCredit -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = when {
        status.isDebtor -> MaterialTheme.colorScheme.onErrorContainer
        status.isCredit -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(shape = CircleShape, color = containerColor) {
        Text(
            text = "${status.label} · ${money(amount)}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
