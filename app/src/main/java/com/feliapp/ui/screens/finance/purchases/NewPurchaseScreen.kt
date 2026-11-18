package com.feliapp.ui.screens.finance.purchases

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.DiscountType
import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseItem
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.PurchaseType
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.dailyProfitImpact
import com.feliapp.domain.model.product.salesMarginPercent
import com.feliapp.domain.model.product.salesPerDay
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.model.product.urgencyLevel
import com.feliapp.ui.screens.finance.FinancePage
import com.feliapp.ui.screens.finance.dateOnly
import com.feliapp.ui.screens.finance.formatQuantity
import com.feliapp.ui.screens.finance.money
import com.feliapp.ui.viewmodel.FinanceViewModel
import kotlin.math.round

@Composable
fun NewPurchaseScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onGoToHistory: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val selectedSupplier = state.selectedSupplier

    LaunchedEffect(Unit) {
        if (selectedSupplier == null) {
            onBack()
        }
    }

    if (selectedSupplier == null) return
    
    var productSearchQuery by remember { mutableStateOf("") }

    var showQuoteFor by remember { mutableStateOf<Purchase?>(null) }
    var showReceiveFor by remember { mutableStateOf<Purchase?>(null) }
    var showDeleteConfirmFor by remember { mutableStateOf<Purchase?>(null) }
    var showCostReviewFor by remember { mutableStateOf<Pair<Purchase, Long>?>(null) }

    LaunchedEffect(state.message) {
        if (state.message == "Compra confirmada y stock actualizado." || state.message == "Borrador de compra guardado.") {
            onGoToHistory()
        }
    }

    val rotationSettings = state.rotationSettings
    val now = System.currentTimeMillis()

    val allActiveProducts = remember(state.products) { state.products.filter(Product::active) }
    val supplierProducts = remember(allActiveProducts, selectedSupplier.id) {
        val linked = allActiveProducts.filter { it.lastSupplierId == selectedSupplier.id }
        if (linked.isNotEmpty()) linked else allActiveProducts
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

    val listState = rememberLazyListState()
    val isSummaryVisible = remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == "order-summary" }
        }
    }

    FinancePage("Nuevo Pedido/Ingreso", onBack) { modifier ->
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
                                    onClick = {
                                        viewModel.clearDraft()
                                        onGoToHistory()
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
                            onClick = onGoToHistory
                        ) {
                            Text("Ver Historial")
                        }
                    }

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
                                        product.lastSupplierId == selectedSupplier.id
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
                                textAlign = TextAlign.Center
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

            AnimatedVisibility(
                visible = cartItems.isNotEmpty() && !isSummaryVisible.value,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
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
        }
    }

    showQuoteFor?.let { purchase ->
        val supp = selectedSupplier
        PurchaseQuoteBottomSheet(
            purchase = purchase,
            supplierName = supp.name,
            supplierContact = supp.contact,
            busy = state.isActionInProgress,
            onDismiss = { showQuoteFor = null },
            onEditInScreen = if (purchase.status == PurchaseStatus.DRAFT) {
                {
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
        val supp = selectedSupplier
        PurchaseDetailBottomSheet(
            purchase = purchase,
            supplierName = supp.name,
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
            onEditInScreen = {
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

    showDeleteConfirmFor?.let { purchase ->
        DeleteDraftConfirmBottomSheet(
            purchase = purchase,
            onDismiss = { showDeleteConfirmFor = null },
            onConfirmDelete = {
                viewModel.deletePurchaseDraft(purchase.docId)
                showDeleteConfirmFor = null
                onGoToHistory()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseDetailBottomSheet(
    purchase: Purchase,
    supplierName: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReceive: ((Double, List<PaymentMethod>, Long) -> Unit)?,
    onEditInScreen: (() -> Unit)? = null
) {
    val isDraft = purchase.status == PurchaseStatus.DRAFT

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
    val targetTotal = purchase.total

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
                "Recepcionar Pedido a Stock",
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
                        onConfirmReceive?.invoke(
                            totalPaymentCalculated,
                            paymentMethods,
                            paymentDate
                        )
                    },
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("Confirmar Recepción e Ingresar")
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