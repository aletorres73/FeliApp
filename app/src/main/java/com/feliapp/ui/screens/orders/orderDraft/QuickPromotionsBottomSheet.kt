package com.feliapp.ui.screens.orders.orderDraft

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.model.promotion.PromotionComboGroup
import com.feliapp.domain.model.promotion.PromotionComboItem
import com.feliapp.domain.services.PromotionFinancialsCalculator
import com.feliapp.ui.screens.promotions.PromotionFinancialSummaryCard
import com.feliapp.ui.screens.promotions.WEIGHT_GRAM_PRESETS
import com.feliapp.ui.screens.promotions.gramPresetLabel
import com.feliapp.ui.screens.promotions.toGramsInt
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPromotionsBottomSheet(
    promotions: List<Promotion>,
    products: List<Product>,
    cartItems: List<OrderItem>,
    onDismiss: () -> Unit,
    onApplyPromotion: (Promotion, Map<String, List<String>>) -> Unit,
    onSaveQuickPromotion: (Promotion, Boolean, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeProducts = remember(products) { products.filter(Product::active) }
    val productMap = remember(activeProducts) { activeProducts.associateBy(Product::id) }

    val now = remember { System.currentTimeMillis() }
    val activePosPromotions = remember(promotions, now) {
        promotions.filter { promo ->
            promo.active &&
                    now >= promo.startAt &&
                    now <= promo.endAt &&
                    (promo.maxUses == null || promo.usedCount < promo.maxUses) &&
                    (promo.channels.isEmpty() || "POS" in promo.channels)
        }
    }

    var selectedTab by remember {
        mutableIntStateOf(if (activePosPromotions.isNotEmpty()) 0 else 1)
    }
    var promoSearch by remember { mutableStateOf("") }
    val groupSlotSelections = remember { mutableStateMapOf<String, Map<String, List<String>>>() }

    var draft by remember {
        val ts = System.currentTimeMillis()
        mutableStateOf(
            Promotion(
                type = "COMBO",
                comboMode = "ALL_PRODUCTS",
                discountType = "FIXED_PRICE",
                discountValue = 0.0,
                startAt = ts,
                endAt = ts + 7 * 24 * 60 * 60 * 1000L,
                channels = listOf("POS", "WHATSAPP")
            )
        )
    }
    var productSearch by remember { mutableStateOf("") }
    var quickComboKind by remember { mutableStateOf("ALL_PRODUCTS") }
    var mixQuantity by remember { mutableIntStateOf(2) }
    var importedFromCart by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocalOffer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Promociones Rápidas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Aplicar (${activePosPromotions.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("+ Promo rápida") }
                )
            }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = promoSearch,
                    onValueChange = { promoSearch = it },
                    label = { Text("Buscar combo o producto...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                val term = promoSearch.trim().lowercase()
                val filteredPromos = remember(activePosPromotions, term, productMap) {
                    if (term.isBlank()) activePosPromotions
                    else activePosPromotions.filter { promo ->
                        promo.name.contains(term, ignoreCase = true) ||
                                promo.description.contains(term, ignoreCase = true) ||
                                promo.productIds.any { pid ->
                                    val p = productMap[pid]
                                    pid.contains(term, ignoreCase = true) ||
                                            (p?.article?.contains(
                                                term,
                                                ignoreCase = true
                                            ) == true) ||
                                            (p?.branch?.contains(term, ignoreCase = true) == true)
                                }
                    }
                }

                if (filteredPromos.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No hay promociones activas que coincidan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { selectedTab = 1 }) {
                                Text("Crear promo rápida")
                            }
                        }
                    }
                } else {
                    filteredPromos.forEach { promo ->
                        val isGroupCombo = promo.type == "COMBO" &&
                                promo.comboMode == "ONE_PER_GROUP" &&
                                promo.comboGroups.isNotEmpty()
                        val benefitText = when (promo.discountType) {
                            "PERCENT" -> "${promo.discountValue.toInt()}% OFF"
                            "AMOUNT" -> "$ ${promo.discountValue} OFF"
                            else -> "Precio Fijo $ ${promo.discountValue}"
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = promo.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = benefitText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (!isGroupCombo) {
                                        Button(
                                            onClick = { onApplyPromotion(promo, emptyMap()) }
                                        ) {
                                            Icon(
                                                Icons.Default.AddShoppingCart,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Agregar")
                                        }
                                    }
                                }

                                if (isGroupCombo) {
                                    val selectedForPromo = groupSlotSelections[promo.id].orEmpty()
                                    promo.comboGroups.forEach { group ->
                                        val options = if (group.acceptAnyProduct) {
                                            (group.productIds.mapNotNull { productMap[it] } + activeProducts).distinctBy(
                                                Product::id
                                            )
                                        } else {
                                            group.productIds.mapNotNull { productMap[it] }
                                        }
                                        val slotsCount =
                                            if (group.quantity >= 1.0 && group.quantity <= 6.0 && group.quantity % 1.0 == 0.0) {
                                                group.quantity.toInt()
                                            } else {
                                                1
                                            }
                                        val currentSlots = selectedForPromo[group.id].orEmpty()
                                        val defaultId = options.firstOrNull()?.id.orEmpty()

                                        Text(
                                            text = "${group.name} (${
                                                group.quantity.toInt().coerceAtLeast(1)
                                            } u.)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )

                                        for (slotIdx in 0 until slotsCount) {
                                            val currentId =
                                                currentSlots.getOrNull(slotIdx) ?: defaultId
                                            val currentProd = productMap[currentId]
                                            var expanded by remember(
                                                promo.id,
                                                group.id,
                                                slotIdx
                                            ) { mutableStateOf(false) }

                                            Column {
                                                OutlinedButton(
                                                    onClick = { expanded = true },
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = (if (slotsCount > 1) "Opción ${slotIdx + 1}: " else "") +
                                                                (currentProd?.article ?: "Elegir"),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = expanded,
                                                    onDismissRequest = { expanded = false }
                                                ) {
                                                    options.forEach { opt ->
                                                        DropdownMenuItem(
                                                            text = { Text("${opt.branch} - ${opt.article} ($${opt.price})") },
                                                            onClick = {
                                                                val updatedList =
                                                                    MutableList(slotsCount) { idx ->
                                                                        currentSlots.getOrNull(idx)
                                                                            ?: defaultId
                                                                    }
                                                                updatedList[slotIdx] = opt.id
                                                                groupSlotSelections[promo.id] =
                                                                    selectedForPromo + (group.id to updatedList)
                                                                expanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            onApplyPromotion(
                                                promo,
                                                groupSlotSelections[promo.id].orEmpty()
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            Icons.Default.AddShoppingCart,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Agregar combo al pedido")
                                    }
                                } else {
                                    val itemsText = promo.productIds.joinToString(" · ") { pid ->
                                        val p = productMap[pid]
                                        val qty =
                                            PromotionFinancialsCalculator.getPromotionQuantity(
                                                promo,
                                                pid
                                            )
                                        val qtyStr =
                                            PromotionFinancialsCalculator.formatPromotionQuantity(
                                                qty,
                                                p?.saleWeight == true
                                            )
                                        "${p?.article ?: pid} ($qtyStr)"
                                    }
                                    Text(
                                        text = itemsText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (cartItems.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "¿Usar los ítems del pedido actual?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val qtyMap = linkedMapOf<String, Double>()
                                    cartItems.forEach { item ->
                                        if (item.productId in productMap) {
                                            qtyMap[item.productId] = (qtyMap[item.productId]
                                                ?: 0.0) + item.quantity.toDouble()
                                        }
                                    }
                                    val ids = qtyMap.keys.toList()
                                    if (ids.isEmpty()) {
                                        formError = "No hay ítems del catálogo en el pedido."
                                    } else {
                                        quickComboKind = "ALL_PRODUCTS"
                                        draft = draft.copy(
                                            type = if (ids.size >= 2) "COMBO" else "ROTATION",
                                            comboMode = "ALL_PRODUCTS",
                                            comboGroups = emptyList(),
                                            discountType = "FIXED_PRICE",
                                            productIds = ids,
                                            comboItems = ids.map {
                                                PromotionComboItem(
                                                    it,
                                                    qtyMap[it] ?: 1.0
                                                )
                                            }
                                        )
                                        importedFromCart = true
                                        formError = null
                                    }
                                }
                            ) {
                                Text("Traer (${cartItems.size})")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { value -> draft = draft.copy(name = value) },
                    label = { Text("Nombre de la promo rápida") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draft.type == "COMBO" && quickComboKind == "ALL_PRODUCTS",
                        onClick = {
                            quickComboKind = "ALL_PRODUCTS"
                            draft = draft.copy(
                                type = "COMBO",
                                comboMode = "ALL_PRODUCTS",
                                comboGroups = emptyList()
                            )
                        },
                        label = { Text("Pack fijo") }
                    )
                    FilterChip(
                        selected = draft.type == "COMBO" && quickComboKind == "MIX_AND_MATCH",
                        onClick = {
                            quickComboKind = "MIX_AND_MATCH"
                            draft = draft.copy(
                                type = "COMBO",
                                comboMode = "ONE_PER_GROUP",
                                comboGroups = listOf(
                                    PromotionComboGroup(
                                        id = "quick-mix",
                                        name = "Productos combinables",
                                        productIds = draft.productIds,
                                        quantity = mixQuantity.coerceAtLeast(2).toDouble(),
                                        acceptAnyProduct = false
                                    )
                                )
                            )
                        },
                        label = { Text("Combinables") }
                    )
                    FilterChip(
                        selected = draft.type != "COMBO",
                        onClick = {
                            draft = draft.copy(
                                type = "ROTATION",
                                comboMode = "ALL_PRODUCTS",
                                comboGroups = emptyList()
                            )
                        },
                        label = { Text("Oferta") }
                    )
                }

                if (draft.type == "COMBO" && quickComboKind == "MIX_AND_MATCH") {
                    OutlinedTextField(
                        value = mixQuantity.toString(),
                        onValueChange = { v ->
                            val nextQty = (v.toIntOrNull() ?: 2).coerceAtLeast(2)
                            mixQuantity = nextQty
                            draft = draft.copy(
                                comboMode = "ONE_PER_GROUP",
                                comboGroups = listOf(
                                    PromotionComboGroup(
                                        id = "quick-mix",
                                        name = "Productos combinables",
                                        productIds = draft.productIds,
                                        quantity = nextQty.toDouble(),
                                        acceptAnyProduct = false
                                    )
                                )
                            )
                        },
                        label = { Text("Cantidad a llevar (combinables)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = productSearch,
                    onValueChange = { productSearch = it },
                    label = { Text("Buscar producto para sumar...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                val selectedProducts = draft.productIds.mapNotNull { productMap[it] }
                selectedProducts.forEach { product ->
                    val qty = PromotionFinancialsCalculator.getPromotionQuantity(draft, product.id)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${product.branch} - ${product.article}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    val nextIds = draft.productIds - product.id
                                    val nextComboItems =
                                        draft.comboItems.filterNot { it.productId == product.id }
                                    draft = draft.copy(
                                        productIds = nextIds,
                                        comboItems = nextComboItems,
                                        type = if (nextIds.size >= 2 || quickComboKind == "MIX_AND_MATCH") "COMBO" else "ROTATION",
                                        comboGroups = if (quickComboKind == "MIX_AND_MATCH") {
                                            listOf(
                                                PromotionComboGroup(
                                                    id = "quick-mix",
                                                    name = "Productos combinables",
                                                    productIds = nextIds,
                                                    quantity = mixQuantity.coerceAtLeast(2)
                                                        .toDouble(),
                                                    acceptAnyProduct = false
                                                )
                                            )
                                        } else {
                                            draft.comboGroups
                                        }
                                    )
                                    importedFromCart = false
                                }) {
                                    Text("Quitar", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (product.saleWeight) {
                                val grams = qty.toGramsInt()
                                OutlinedTextField(
                                    value = grams.toString(),
                                    onValueChange = { v ->
                                        val nextQty =
                                            (v.toIntOrNull()?.coerceAtLeast(1) ?: 100) / 1000.0
                                        draft = draft.copy(
                                            comboItems = draft.comboItems.map {
                                                if (it.productId == product.id) it.copy(quantity = nextQty) else it
                                            }
                                        )
                                    },
                                    label = { Text("Gramos") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WEIGHT_GRAM_PRESETS.forEach { preset ->
                                        FilterChip(
                                            selected = grams == preset,
                                            onClick = {
                                                draft = draft.copy(
                                                    comboItems = draft.comboItems.map {
                                                        if (it.productId == product.id) it.copy(
                                                            quantity = preset / 1000.0
                                                        ) else it
                                                    }
                                                )
                                            },
                                            label = { Text(gramPresetLabel(preset)) }
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = qty.toInt().coerceAtLeast(1).toString(),
                                    onValueChange = { v ->
                                        val nextQty =
                                            (v.toIntOrNull() ?: 1).coerceAtLeast(1).toDouble()
                                        draft = draft.copy(
                                            comboItems = draft.comboItems.map {
                                                if (it.productId == product.id) it.copy(quantity = nextQty) else it
                                            }
                                        )
                                    },
                                    label = { Text("Cantidad") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }

                val pTerm = productSearch.trim().lowercase()
                if (pTerm.isNotBlank()) {
                    activeProducts.asSequence()
                        .filter { it.id !in draft.productIds }
                        .filter {
                            it.id.contains(pTerm, ignoreCase = true) ||
                                    it.article.contains(pTerm, ignoreCase = true) ||
                                    it.branch.contains(pTerm, ignoreCase = true)
                        }
                        .take(5)
                        .forEach { product ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${product.branch} - ${product.article} ($${product.price})",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    val defaultQty = if (product.saleWeight) 0.2 else 1.0
                                    val nextIds = draft.productIds + product.id
                                    draft = draft.copy(
                                        productIds = nextIds,
                                        comboItems = draft.comboItems + PromotionComboItem(
                                            product.id,
                                            defaultQty
                                        ),
                                        type = if (nextIds.size >= 2 || quickComboKind == "MIX_AND_MATCH") "COMBO" else draft.type,
                                        comboGroups = if (quickComboKind == "MIX_AND_MATCH") {
                                            listOf(
                                                PromotionComboGroup(
                                                    id = "quick-mix",
                                                    name = "Productos combinables",
                                                    productIds = nextIds,
                                                    quantity = mixQuantity.coerceAtLeast(2)
                                                        .toDouble(),
                                                    acceptAnyProduct = false
                                                )
                                            )
                                        } else {
                                            draft.comboGroups
                                        }
                                    )
                                    productSearch = ""
                                    importedFromCart = false
                                }) {
                                    Text("Agregar")
                                }
                            }
                        }
                }

                HorizontalDivider()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "FIXED_PRICE" to "Precio Fijo",
                        "PERCENT" to "% OFF",
                        "AMOUNT" to "$ OFF"
                    ).forEach { (dtype, label) ->
                        FilterChip(
                            selected = draft.discountType == dtype,
                            onClick = { draft = draft.copy(discountType = dtype) },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = draft.discountValue.toString(),
                    onValueChange = { v ->
                        draft =
                            draft.copy(discountValue = v.replace(',', '.').toDoubleOrNull() ?: 0.0)
                    },
                    label = { Text("Precio final / descuento") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                PromotionFinancialSummaryCard(
                    promotion = draft,
                    products = activeProducts,
                    onAdjustMinMargin = { nextMin ->
                        draft = draft.copy(minMarginPercent = nextMin)
                    }
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vigencia:", style = MaterialTheme.typography.labelMedium)
                    listOf(
                        "TODAY" to "Hoy",
                        "7D" to "7 días",
                        "30D" to "30 días"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val ts = System.currentTimeMillis()
                                val end = if (key == "TODAY") {
                                    Calendar.getInstance().apply {
                                        timeInMillis = ts
                                        set(Calendar.HOUR_OF_DAY, 23)
                                        set(Calendar.MINUTE, 59)
                                        set(Calendar.SECOND, 59)
                                        set(Calendar.MILLISECOND, 999)
                                    }.timeInMillis
                                } else {
                                    ts + (if (key == "7D") 7L else 30L) * 24 * 60 * 60 * 1000L
                                }
                                draft = draft.copy(startAt = ts, endAt = end)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                formError?.let { err ->
                    Text(
                        err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val err = validateQuickPromo(draft)
                            if (err != null) {
                                formError = err
                            } else {
                                onSaveQuickPromotion(draft, false, importedFromCart)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Solo guardar")
                    }
                    Button(
                        onClick = {
                            val err = validateQuickPromo(draft)
                            if (err != null) {
                                formError = err
                            } else {
                                onSaveQuickPromotion(draft, true, importedFromCart)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar y aplicar")
                    }
                }
            }
        }
    }
}

private fun validateQuickPromo(draft: Promotion): String? = when {
    draft.name.isBlank() -> "Ingresá un nombre para la promoción."
    draft.type == "COMBO" && draft.comboMode == "ONE_PER_GROUP" -> {
        val g = draft.comboGroups.firstOrNull()
        if (g == null || g.quantity < 2.0 || g.productIds.isEmpty()) {
            "Para combinables elegí al menos 1 producto y cantidad >= 2."
        } else null
    }

    draft.type == "COMBO" && draft.productIds.distinct().size < 2 ->
        "Un combo requiere al menos 2 productos distintos."

    draft.type != "COMBO" && draft.productIds.isEmpty() ->
        "Agregá al menos 1 producto."

    draft.discountValue < 0.0 -> "El valor de beneficio no puede ser negativo."
    else -> null
}
