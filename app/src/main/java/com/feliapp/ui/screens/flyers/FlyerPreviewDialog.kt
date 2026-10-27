package com.feliapp.ui.screens.flyers

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import com.feliapp.domain.model.product.Product
import kotlinx.coroutines.launch

private const val PREFS_NAME = "feli_app_prefs"
private const val KEY_STORE_NAME = "flyer_store_name"
private const val KEY_HEADER_TAGLINE = "flyer_header_tagline"
private const val KEY_TITLE = "flyer_title"
private const val KEY_SUBTITLE = "flyer_subtitle"
private const val KEY_FOOTER_CONTACT = "flyer_footer_contact"
private const val KEY_LAYOUT_MODE = "flyer_layout_mode"
private const val KEY_FLYER_STYLE = "flyer_style"
private const val KEY_SHOW_VOLUME_PRICES = "flyer_show_volume_prices"
private const val KEY_SHOW_PROMO_BADGES = "flyer_show_promo_badges"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlyerPreviewDialog(
    selectedProducts: List<Product>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    val coroutineScope = rememberCoroutineScope()

    var storeNameInput by remember {
        mutableStateOf(prefs.getString(KEY_STORE_NAME, "LO DE FELI") ?: "LO DE FELI")
    }
    var headerTaglineInput by remember {
        mutableStateOf(
            prefs.getString(KEY_HEADER_TAGLINE, "¡OFERTAS DEL DÍA!") ?: "¡OFERTAS DEL DÍA!"
        )
    }
    var titleInput by remember {
        mutableStateOf(
            prefs.getString(KEY_TITLE, "¡SÚPER OFERTAS DEL DÍA!") ?: "¡SÚPER OFERTAS DEL DÍA!"
        )
    }
    var subtitleInput by remember {
        mutableStateOf(
            prefs.getString(KEY_SUBTITLE, "¡Hasta agotar stock! Válido en efectivo")
                ?: "¡Hasta agotar stock! Válido en efectivo"
        )
    }
    var footerContactInput by remember {
        mutableStateOf(
            prefs.getString(
                KEY_FOOTER_CONTACT,
                "¡Hacé tu pedido por WhatsApp! • Consultá envíos"
            ) ?: "¡Hacé tu pedido por WhatsApp! • Consultá envíos"
        )
    }

    var layoutMode by remember {
        val savedModeName = prefs.getString(KEY_LAYOUT_MODE, FlyerLayoutMode.GRID.name)
        val mode = try {
            FlyerLayoutMode.valueOf(savedModeName ?: FlyerLayoutMode.GRID.name)
        } catch (e: Exception) {
            FlyerLayoutMode.GRID
        }
        mutableStateOf(mode)
    }

    var flyerStyle by remember {
        val savedStyleName = prefs.getString(KEY_FLYER_STYLE, FlyerStyle.STANDARD.name)
        val style = try {
            FlyerStyle.valueOf(savedStyleName ?: FlyerStyle.STANDARD.name)
        } catch (e: Exception) {
            FlyerStyle.STANDARD
        }
        mutableStateOf(style)
    }

    var showVolumePrices by remember {
        mutableStateOf(prefs.getBoolean(KEY_SHOW_VOLUME_PRICES, true))
    }

    var showPromoBadges by remember {
        mutableStateOf(prefs.getBoolean(KEY_SHOW_PROMO_BADGES, true))
    }

    var removedProductIds by remember { mutableStateOf(setOf<String>()) }
    var selectedBranches by remember { mutableStateOf<Set<String>>(emptySet()) }
    var branchSearchQuery by remember { mutableStateOf("") }
    var isTextSectionExpanded by remember { mutableStateOf(false) }

    val activeProducts = remember(selectedProducts, removedProductIds) {
        selectedProducts.filter { it.id !in removedProductIds }
    }

    val availableBranches = remember(activeProducts) {
        activeProducts.map { it.branch.ifBlank { "Sin Marca" } }.distinct().sorted()
    }

    val filteredByBranchProducts = remember(activeProducts, selectedBranches) {
        if (selectedBranches.isEmpty()) {
            activeProducts
        } else {
            activeProducts.filter { (it.branch.ifBlank { "Sin Marca" }) in selectedBranches }
        }
    }

    var orderedProducts by remember(filteredByBranchProducts) {
        mutableStateOf(
            filteredByBranchProducts
        )
    }
    var pageBreaks by remember(filteredByBranchProducts) { mutableStateOf(setOf<Int>()) }
    var pageSubtitles by remember(filteredByBranchProducts) { mutableStateOf(mapOf<Int, String>()) }
    var isOrganizeExpanded by remember { mutableStateOf(false) }

    var currentPageIndex by remember { mutableIntStateOf(0) }

    // 4 items per page in LIST (Filas) mode, 9 items per page in GRID (3x3) mode
    val itemsPerPage = if (layoutMode == FlyerLayoutMode.LIST) 4 else 9
    val pages = remember(orderedProducts, itemsPerPage, pageBreaks) {
        if (orderedProducts.isEmpty()) listOf(emptyList())
        else {
            val result = mutableListOf<List<Product>>()
            var currentChunk = mutableListOf<Product>()
            orderedProducts.forEachIndexed { index, product ->
                if (index > 0 && (index in pageBreaks || currentChunk.size >= itemsPerPage)) {
                    if (currentChunk.isNotEmpty()) {
                        result.add(currentChunk)
                        currentChunk = mutableListOf()
                    }
                }
                currentChunk.add(product)
            }
            if (currentChunk.isNotEmpty()) {
                result.add(currentChunk)
            }
            result
        }
    }
    val totalPages = pages.size
    val safePageIndex = currentPageIndex.coerceIn(0, maxOf(0, totalPages - 1))
    val currentPageProducts = pages.getOrElse(safePageIndex) { emptyList() }

    fun getPageSubtitle(pageIdx: Int, pageProducts: List<Product>): String {
        val manualSub = pageSubtitles[pageIdx]
        if (!manualSub.isNullOrBlank()) return manualSub

        val branchesOnPage = pageProducts.map { it.branch.ifBlank { "Sin Marca" } }.distinct()
        return if (branchesOnPage.size == 1 && branchesOnPage.first() != "Sin Marca") {
            "Marca: ${branchesOnPage.first().uppercase()}"
        } else ""
    }

    val currentPageSubtitle = getPageSubtitle(safePageIndex, currentPageProducts)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Vista Previa de Flyer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                coroutineScope.launch {
                                    try {
                                        val loadedImages = FlyerExporter.preloadProductImages(
                                            context,
                                            orderedProducts
                                        )
                                        var savedCount = 0
                                        pages.forEachIndexed { pageIdx, pageProducts ->
                                            val bitmap = FlyerExporter.generateFlyerBitmap(
                                                context = context,
                                                widthPx = 1080,
                                                heightPx = 1920
                                            ) {
                                                FlyerStoryTemplate(
                                                    title = titleInput,
                                                    subtitle = subtitleInput,
                                                    products = pageProducts,
                                                    layoutMode = layoutMode,
                                                    flyerStyle = flyerStyle,
                                                    showVolumePrices = showVolumePrices,
                                                    showPromoBadges = showPromoBadges,
                                                    pageIndex = pageIdx + 1,
                                                    totalPages = totalPages,
                                                    storeName = storeNameInput,
                                                    headerTagline = headerTaglineInput,
                                                    footerContactText = footerContactInput,
                                                    loadedImages = loadedImages,
                                                    pageSubtitle = pageSubtitles[pageIdx]
                                                )
                                            }
                                            val ok = FlyerExporter.saveToGallery(
                                                context = context,
                                                bitmap = bitmap,
                                                pageIndex = pageIdx + 1,
                                                totalPages = totalPages
                                            )
                                            if (ok) savedCount++
                                        }

                                        if (savedCount > 0) {
                                            val msg = if (totalPages > 1) {
                                                "¡$savedCount páginas guardadas en Galería (FeliApp/Flyers)!"
                                            } else {
                                                "¡Guardado en la Galería (FeliApp/Flyers)!"
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Error al guardar flyer",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                        Toast.makeText(
                                            context,
                                            "Error al guardar flyer: ${e.message}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (totalPages > 1) "Guardar ($totalPages)" else "Guardar")
                        }

                        Button(
                            modifier = Modifier.weight(1.2f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            onClick = {
                                coroutineScope.launch {
                                    try {
                                        val loadedImages = FlyerExporter.preloadProductImages(
                                            context,
                                            orderedProducts
                                        )
                                        val generatedBitmaps =
                                            pages.mapIndexed { pageIdx, pageProducts ->
                                                FlyerExporter.generateFlyerBitmap(
                                                    context = context,
                                                    widthPx = 1080,
                                                    heightPx = 1920
                                                ) {
                                                    FlyerStoryTemplate(
                                                        title = titleInput,
                                                        subtitle = subtitleInput,
                                                        products = pageProducts,
                                                        layoutMode = layoutMode,
                                                        flyerStyle = flyerStyle,
                                                        showVolumePrices = showVolumePrices,
                                                        showPromoBadges = showPromoBadges,
                                                        pageIndex = pageIdx + 1,
                                                        totalPages = totalPages,
                                                        storeName = storeNameInput,
                                                        headerTagline = headerTaglineInput,
                                                        footerContactText = footerContactInput,
                                                        loadedImages = loadedImages,
                                                        pageSubtitle = pageSubtitles[pageIdx]
                                                    )
                                                }
                                            }
                                        FlyerExporter.shareFlyers(context, generatedBitmaps)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                        Toast.makeText(
                                            context,
                                            "Error al compartir flyer: ${e.message}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Compartir", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // -------------------------------------------------------------
                // SECTION 1: Flyer Live Preview Container (Featured Top Position)
                // -------------------------------------------------------------
                Surface(
                    shape = MaterialTheme.shapes.large,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(9f / 16f)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    val currentDensity = LocalDensity.current.density
                    CompositionLocalProvider(
                        LocalDensity provides Density(density = currentDensity, fontScale = 1f)
                    ) {
                        FlyerStoryTemplate(
                            title = titleInput,
                            subtitle = subtitleInput,
                            products = currentPageProducts,
                            layoutMode = layoutMode,
                            flyerStyle = flyerStyle,
                            showVolumePrices = showVolumePrices,
                            showPromoBadges = showPromoBadges,
                            pageIndex = safePageIndex + 1,
                            totalPages = totalPages,
                            storeName = storeNameInput,
                            headerTagline = headerTaglineInput,
                            footerContactText = footerContactInput,
                            pageSubtitle = currentPageSubtitle
                        )
                    }
                }

                // Multi-page Navigation Bar if totalPages > 1
                if (totalPages > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = safePageIndex > 0,
                                onClick = { currentPageIndex = safePageIndex - 1 }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                    contentDescription = "Página anterior"
                                )
                            }

                            Text(
                                text = "Página ${safePageIndex + 1} de $totalPages (${orderedProducts.size} productos)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                enabled = safePageIndex < totalPages - 1,
                                onClick = { currentPageIndex = safePageIndex + 1 }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                    contentDescription = "Página siguiente"
                                )
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // SECTION 2: Style & Layout Quick Controls
                // -------------------------------------------------------------
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Flyer Style Selection
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Estilo de Flyer:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FlyerStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = flyerStyle == style,
                                        onClick = {
                                            flyerStyle = style
                                            prefs.edit { putString(KEY_FLYER_STYLE, style.name) }
                                        },
                                        label = {
                                            Text(
                                                text = when (style) {
                                                    FlyerStyle.STANDARD -> "Estándar"
                                                    FlyerStyle.VOLUME_SPECIAL -> "Volumen (+3)"
                                                    FlyerStyle.PROMO_FLASH -> "Promos Flash"
                                                },
                                                fontWeight = if (flyerStyle == style) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // Layout Mode & Badges Display Toggles
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Disposición y Detalles:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = layoutMode == FlyerLayoutMode.LIST,
                                    onClick = {
                                        layoutMode = FlyerLayoutMode.LIST
                                        prefs.edit {
                                            putString(
                                                KEY_LAYOUT_MODE,
                                                FlyerLayoutMode.LIST.name
                                            )
                                        }
                                        currentPageIndex = 0
                                    },
                                    label = { Text("Filas") }
                                )
                                FilterChip(
                                    selected = layoutMode == FlyerLayoutMode.GRID,
                                    onClick = {
                                        layoutMode = FlyerLayoutMode.GRID
                                        prefs.edit {
                                            putString(
                                                KEY_LAYOUT_MODE,
                                                FlyerLayoutMode.GRID.name
                                            )
                                        }
                                        currentPageIndex = 0
                                    },
                                    label = { Text("Grilla 3x3") }
                                )
                                FilterChip(
                                    selected = showVolumePrices,
                                    onClick = {
                                        showVolumePrices = !showVolumePrices
                                        prefs.edit {
                                            putBoolean(
                                                KEY_SHOW_VOLUME_PRICES,
                                                showVolumePrices
                                            )
                                        }
                                    },
                                    label = { Text("Ver Escalas") }
                                )
                                FilterChip(
                                    selected = showPromoBadges,
                                    onClick = {
                                        showPromoBadges = !showPromoBadges
                                        prefs.edit {
                                            putBoolean(
                                                KEY_SHOW_PROMO_BADGES,
                                                showPromoBadges
                                            )
                                        }
                                    },
                                    label = { Text("Ver Badges") }
                                )
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // SECTION 3: Detailed Configuration Cards
                // -------------------------------------------------------------
                // CARD 1: Multiselect Branch Filter with Search
                if (availableBranches.size > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 2.dp,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FilterList,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Filtrar Marcas a Publicar",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val selCountText = if (selectedBranches.isEmpty()) {
                                    "Todas (${activeProducts.size})"
                                } else {
                                    "${selectedBranches.size} marcas (${filteredByBranchProducts.size} prod.)"
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = selCountText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 4.dp
                                        )
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Search bar for branches
                            OutlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = branchSearchQuery,
                                onValueChange = { branchSearchQuery = it },
                                placeholder = { Text("Buscar marca o producto...") },
                                shape = RoundedCornerShape(12.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (branchSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { branchSearchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Limpiar búsqueda",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                singleLine = true
                            )

                            Spacer(Modifier.height(10.dp))

                            // Action buttons: Todos / Desmarcar
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = selectedBranches.isEmpty(),
                                    onClick = {
                                        selectedBranches = emptySet()
                                        currentPageIndex = 0
                                    },
                                    label = { Text("Todas (${activeProducts.size})") }
                                )

                                if (selectedBranches.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedBranches = emptySet()
                                            currentPageIndex = 0
                                        },
                                        contentPadding = PaddingValues(
                                            horizontal = 10.dp,
                                            vertical = 2.dp
                                        )
                                    ) {
                                        Text(
                                            "Desmarcar todas",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            // Filtered branch chips
                            val displayedBranches = remember(availableBranches, branchSearchQuery) {
                                if (branchSearchQuery.isBlank()) availableBranches
                                else availableBranches.filter {
                                    it.contains(
                                        branchSearchQuery,
                                        ignoreCase = true
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                displayedBranches.forEach { branchName ->
                                    val count =
                                        activeProducts.count { (it.branch.ifBlank { "Sin Marca" }) == branchName }
                                    val isSelected = branchName in selectedBranches
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedBranches = if (isSelected) {
                                                selectedBranches - branchName
                                            } else {
                                                selectedBranches + branchName
                                            }
                                            currentPageIndex = 0
                                        },
                                        label = { Text("$branchName ($count)") }
                                    )
                                }
                            }
                        }
                    }
                }

                // CARD 2: Expandable Section: Text Configuration Fields
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isTextSectionExpanded = !isTextSectionExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = "Configuración de Textos",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!isTextSectionExpanded) {
                                        val summaryText =
                                            "${storeNameInput.ifBlank { "LO DE FELI" }} • ${titleInput.ifBlank { "¡SÚPER OFERTAS!" }}"
                                        Text(
                                            text = summaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = {
                                isTextSectionExpanded = !isTextSectionExpanded
                            }) {
                                Icon(
                                    imageVector = if (isTextSectionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isTextSectionExpanded) "Colapsar textos" else "Expandir textos"
                                )
                            }
                        }

                        if (isTextSectionExpanded) {
                            Column(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                // Inputs: Store Name & Header Tagline
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        modifier = Modifier.weight(1f),
                                        value = storeNameInput,
                                        onValueChange = {
                                            storeNameInput = it
                                            prefs.edit { putString(KEY_STORE_NAME, it) }
                                        },
                                        label = { Text("Insignia / Tienda") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                    )

                                    OutlinedTextField(
                                        modifier = Modifier.weight(1f),
                                        value = headerTaglineInput,
                                        onValueChange = {
                                            headerTaglineInput = it
                                            prefs.edit { putString(KEY_HEADER_TAGLINE, it) }
                                        },
                                        label = { Text("Etiqueta Superior") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                    )
                                }

                                Spacer(Modifier.height(12.dp))

                                // Input: Title
                                OutlinedTextField(
                                    modifier = Modifier.fillMaxWidth(),
                                    value = titleInput,
                                    onValueChange = {
                                        titleInput = it
                                        prefs.edit { putString(KEY_TITLE, it) }
                                    },
                                    label = { Text("Título Principal") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )

                                Spacer(Modifier.height(12.dp))

                                // Input: Subtitle
                                OutlinedTextField(
                                    modifier = Modifier.fillMaxWidth(),
                                    value = subtitleInput,
                                    onValueChange = {
                                        subtitleInput = it
                                        prefs.edit { putString(KEY_SUBTITLE, it) }
                                    },
                                    label = { Text("Subtítulo General") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )

                                Spacer(Modifier.height(12.dp))

                                // Input: Optional Subtitle for the Current Page
                                OutlinedTextField(
                                    modifier = Modifier.fillMaxWidth(),
                                    value = currentPageSubtitle,
                                    onValueChange = { newSub ->
                                        pageSubtitles = pageSubtitles + (safePageIndex to newSub)
                                    },
                                    label = { Text("Subtítulo Opcional (Pág. ${safePageIndex + 1})") },
                                    placeholder = { Text("Ej: Cervezas en Botella / Latas / Snacks") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )

                                Spacer(Modifier.height(12.dp))

                                // Input: Footer Contact
                                OutlinedTextField(
                                    modifier = Modifier.fillMaxWidth(),
                                    value = footerContactInput,
                                    onValueChange = {
                                        footerContactInput = it
                                        prefs.edit { putString(KEY_FOOTER_CONTACT, it) }
                                    },
                                    label = { Text("Texto de Contacto / Pie de Página") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                                )
                            }
                        }
                    }
                }

                // CARD 3: Expandable Section: Auto-Organizer & Compact Page Blocks
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isOrganizeExpanded = !isOrganizeExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Layers,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Organizar Páginas y Productos",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "${orderedProducts.size} prod. (${totalPages} pág.)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        )
                                    )
                                }
                                IconButton(onClick = { isOrganizeExpanded = !isOrganizeExpanded }) {
                                    Icon(
                                        imageVector = if (isOrganizeExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (isOrganizeExpanded) "Colapsar" else "Expandir"
                                    )
                                }
                            }
                        }

                        if (isOrganizeExpanded) {
                            Column(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                // Two Auto Grouping Options
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Option 1: Smart Fill Pages by Brand
                                    Button(
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        contentPadding = PaddingValues(
                                            vertical = 10.dp,
                                            horizontal = 10.dp
                                        ),
                                        onClick = {
                                            val sorted = orderedProducts.sortedWith(
                                                compareBy<Product> { it.branch.ifBlank { "ZZZ" } }
                                                    .thenBy { it.article }
                                            )
                                            orderedProducts = sorted
                                            pageBreaks = emptySet()
                                            pageSubtitles = emptyMap()
                                            currentPageIndex = 0
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "Llenar Páginas por Marca",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    // Option 2: Strict 1 Page per Brand
                                    OutlinedButton(
                                        contentPadding = PaddingValues(
                                            vertical = 10.dp,
                                            horizontal = 10.dp
                                        ),
                                        onClick = {
                                            val sorted = orderedProducts.sortedWith(
                                                compareBy<Product> { it.branch.ifBlank { "ZZZ" } }
                                                    .thenBy { it.article }
                                            )
                                            orderedProducts = sorted

                                            val newBreaks = mutableSetOf<Int>()
                                            val newSubtitles = mutableMapOf<Int, String>()
                                            var currentPageIdx = 0
                                            var currentBranch: String? = null
                                            var itemsInCurrentPage = 0

                                            sorted.forEachIndexed { index, product ->
                                                val pBranch = product.branch.ifBlank { "Sin Marca" }
                                                val isBranchChanged =
                                                    (currentBranch != null && pBranch != currentBranch)
                                                val isPageFull = itemsInCurrentPage >= itemsPerPage

                                                if (index > 0 && (isBranchChanged || isPageFull)) {
                                                    newBreaks.add(index)
                                                    currentPageIdx++
                                                    itemsInCurrentPage = 0
                                                }

                                                if (itemsInCurrentPage == 0 || isBranchChanged) {
                                                    currentBranch = pBranch
                                                    newSubtitles[currentPageIdx] =
                                                        "Marca: ${pBranch.uppercase()}"
                                                }

                                                itemsInCurrentPage++
                                            }

                                            pageBreaks = newBreaks
                                            pageSubtitles = newSubtitles
                                            currentPageIndex = 0
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            "1 Pág por Marca",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                // Sort options chips
                                Text(
                                    text = "Ordenar productos por:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            orderedProducts =
                                                orderedProducts.sortedBy { it.branch.ifBlank { "ZZZ" } }
                                        },
                                        label = { Text("Por Marca") }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            orderedProducts =
                                                orderedProducts.sortedBy { it.article }
                                        },
                                        label = { Text("Por Nombre") }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            orderedProducts = orderedProducts.sortedBy { it.price }
                                        },
                                        label = { Text("Precio $ -> $$") }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            orderedProducts = orderedProducts.sortedByDescending {
                                                it.volumePrices.isNotEmpty() || (it.suggestedPrice != null && it.suggestedPrice > it.price)
                                            }
                                        },
                                        label = { Text("Promos Primero") }
                                    )
                                }

                                Spacer(Modifier.height(14.dp))

                                // Display Pages as Compact Block Cards
                                pages.forEachIndexed { pageIdx, pageProds ->
                                    val firstProdOfPage = pageProds.firstOrNull()
                                    val firstIdxInOrdered = if (firstProdOfPage != null) {
                                        orderedProducts.indexOfFirst { it.id == firstProdOfPage.id }
                                    } else -1

                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(12.dp),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Página ${pageIdx + 1} (${pageProds.size} prod.)",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )

                                                    val currentSub =
                                                        getPageSubtitle(pageIdx, pageProds)
                                                    if (currentSub.isNotBlank()) {
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.primaryContainer,
                                                            shape = RoundedCornerShape(12.dp)
                                                        ) {
                                                            Text(
                                                                text = currentSub,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.padding(
                                                                    horizontal = 8.dp,
                                                                    vertical = 2.dp
                                                                )
                                                            )
                                                        }
                                                    }
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    // Merge button for pageIdx > 0
                                                    if (pageIdx > 0 && firstIdxInOrdered in pageBreaks) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                pageBreaks =
                                                                    pageBreaks - firstIdxInOrdered
                                                            },
                                                            contentPadding = PaddingValues(
                                                                horizontal = 8.dp,
                                                                vertical = 2.dp
                                                            )
                                                        ) {
                                                            Text(
                                                                "Fusionar",
                                                                style = MaterialTheme.typography.labelSmall
                                                            )
                                                        }
                                                    }

                                                    // Delete Page Button
                                                    IconButton(
                                                        onClick = {
                                                            removedProductIds =
                                                                removedProductIds + pageProds.map { it.id }
                                                        },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "Eliminar página completa",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(Modifier.height(8.dp))

                                            // Inline product chips/pills inside this page block with removal button
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                pageProds.forEachIndexed { pIdx, p ->
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shape = RoundedCornerShape(6.dp),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.outlineVariant.copy(
                                                                alpha = 0.4f
                                                            )
                                                        )
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(
                                                                start = 8.dp,
                                                                end = 2.dp,
                                                                top = 2.dp,
                                                                bottom = 2.dp
                                                            )
                                                        ) {
                                                            Text(
                                                                text = "${pIdx + 1}. ${p.article}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                            IconButton(
                                                                onClick = {
                                                                    removedProductIds =
                                                                        removedProductIds + p.id
                                                                },
                                                                modifier = Modifier.size(20.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Close,
                                                                    contentDescription = "Quitar producto",
                                                                    tint = MaterialTheme.colorScheme.error,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
