package com.feliapp.ui.screens.stock.edit

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feliapp.domain.entities.toFloatSafe
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.services.ProductPriceSummary
import com.feliapp.ui.screens.common.ProductForm
import com.feliapp.ui.screens.finance.purchases.ProductPriceHistorySheet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun reviewMargin(cost: Float, price: Float, fallback: Float): Float {
    if (cost <= 0f) return fallback
    return String.format(Locale.US, "%.2f", ((price - cost) / cost) * 100f).toFloat()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProductScreen(
    item: Product,
    availableProducts: List<Product>,
    suppliers: List<Supplier> = emptyList(),
    priceSummary: ProductPriceSummary? = null,
    onEnsurePriceHistory: () -> Unit = {},
    onBackPressed: () -> Unit,
    onUploadImage: ((android.graphics.Bitmap, (String?) -> Unit) -> Unit)? = null,
    onSubmit: (info: Product) -> Unit
) {
    var editedProduct by remember(item.id) { mutableStateOf(item) }
    var isFormValid by remember { mutableStateOf(true) }
    var manualReviewPrice by remember(item.id) { mutableStateOf("") }
    var showPriceHistory by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val lazyListState = rememberLazyListState()

    LaunchedEffect(lazyListState.isScrollInProgress) {
        if (lazyListState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    val formattedDate = remember(editedProduct.updatedAt) {
        if (editedProduct.updatedAt == 0L) "-"
        else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            .format(Date(editedProduct.updatedAt))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Editar producto") },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            // ---------- Fixed Header ----------
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = editedProduct.article.ifBlank { "Producto sin nombre" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cod: ${editedProduct.id.ifBlank { "Sin código" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AssistChip(
                            onClick = {
                                onEnsurePriceHistory()
                                showPriceHistory = true
                            },
                            label = { Text("Historial costos") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null
                                )
                            }
                        )
                    }
                }
            }

            // ---------- Scrollable Content ----------
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                        })
                    }
                    .pointerInput(Unit) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Move) {
                                    val hasDragged = event.changes.any { change ->
                                        change.pressed && change.positionChange()
                                            .getDistance() > touchSlop / 2f
                                    }
                                    if (hasDragged) {
                                        focusManager.clearFocus()
                                    }
                                }
                            }
                        }
                    },
            ) {
                // ---------- form ----------
                item {
                    ProductForm(
                        product = editedProduct,
                        availableProducts = availableProducts,
                        suppliers = suppliers,
                        onValidityChange = { isFormValid = it },
                        onChange = { editedProduct = it },
                        onUploadImage = onUploadImage,
                        showScanner = false,
                    )
                }

                if (editedProduct.pricingReviewPending) {
                    item {
                        Spacer(Modifier.height(12.dp))
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    "Costo actualizado · revisar precio",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Costo anterior: $${
                                        "%.2f".format(
                                            Locale.US,
                                            editedProduct.previousCost ?: 0.0
                                        )
                                    }"
                                )
                                Text(
                                    "Costo actual: $${
                                        "%.2f".format(
                                            Locale.US,
                                            editedProduct.cost
                                        )
                                    }"
                                )
                                Text(
                                    "Precio actual: $${
                                        "%.2f".format(
                                            Locale.US,
                                            editedProduct.price
                                        )
                                    }"
                                )
                                Text(
                                    "Precio sugerido: $${
                                        "%.2f".format(
                                            Locale.US,
                                            editedProduct.suggestedPrice ?: 0.0
                                        )
                                    }"
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    modifier = Modifier.fillMaxWidth(),
                                    value = manualReviewPrice,
                                    onValueChange = { manualReviewPrice = it },
                                    label = { Text("Precio manual") },
                                    prefix = { Text("$") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    singleLine = true
                                )
                                val suggestedPrice = editedProduct.suggestedPrice
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val updated = editedProduct.copy(
                                                gains = reviewMargin(
                                                    editedProduct.cost,
                                                    editedProduct.price,
                                                    editedProduct.gains
                                                ),
                                                pricingReviewPending = false
                                            )
                                            onSubmit(updated)
                                            onBackPressed()
                                        }
                                    ) { Text("Mantener") }
                                    TextButton(
                                        modifier = Modifier.weight(1f),
                                        enabled = suggestedPrice != null && suggestedPrice >= 0.0,
                                        onClick = {
                                            val price = requireNotNull(suggestedPrice).toFloat()
                                            val updated = editedProduct.copy(
                                                price = price,
                                                gains = reviewMargin(
                                                    editedProduct.cost,
                                                    price,
                                                    editedProduct.gains
                                                ),
                                                pricingReviewPending = false
                                            )
                                            onSubmit(updated)
                                            onBackPressed()
                                        }
                                    ) { Text("Aplicar sugerido") }
                                }
                                val customPrice = manualReviewPrice.toFloatSafe()
                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = customPrice != null && customPrice >= 0f,
                                    onClick = {
                                        val price = requireNotNull(customPrice)
                                        val updated = editedProduct.copy(
                                            price = price,
                                            gains = reviewMargin(
                                                editedProduct.cost,
                                                price,
                                                editedProduct.gains
                                            ),
                                            pricingReviewPending = false
                                        )
                                        onSubmit(updated)
                                        onBackPressed()
                                    }
                                ) { Text("Guardar precio manual") }
                            }
                        }
                    }
                }

                // ---------- timestamp ----------
                item {
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Actualizado: $formattedDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // ---------- actions ----------
                item {
                    Spacer(Modifier.height(16.dp))

                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isFormValid,
                        onClick = {
                            val now = System.currentTimeMillis()
                            val updated = editedProduct.copy(updatedAt = now)
                            onSubmit(updated)
                            onBackPressed()
                        }
                    ) {
                        Text("Guardar cambios")
                    }

                    TextButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp),
                        onClick = onBackPressed
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }

    if (showPriceHistory) {
        ModalBottomSheet(
            onDismissRequest = { showPriceHistory = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ProductPriceHistorySheet(
                product = editedProduct,
                summary = priceSummary,
                onDismiss = { showPriceHistory = false }
            )
        }
    }
}
