package com.feliapp.ui.screens.flyers

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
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

    var currentPageIndex by remember { mutableIntStateOf(0) }

    // 4 items per page in LIST (Filas) mode, 9 items per page in GRID (3x3) mode
    val itemsPerPage = if (layoutMode == FlyerLayoutMode.LIST) 4 else 9
    val pages = remember(selectedProducts, itemsPerPage) {
        if (selectedProducts.isEmpty()) listOf(emptyList())
        else selectedProducts.chunked(itemsPerPage)
    }
    val totalPages = pages.size
    val safePageIndex = currentPageIndex.coerceIn(0, maxOf(0, totalPages - 1))
    val currentPageProducts = pages.getOrElse(safePageIndex) { emptyList() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Vista Previa de Flyer") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Cerrar"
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
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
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

                // Input: Subtitle
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = subtitleInput,
                    onValueChange = {
                        subtitleInput = it
                        prefs.edit { putString(KEY_SUBTITLE, it) }
                    },
                    label = { Text("Subtítulo / Aclaración") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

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
                                prefs.edit { putString(KEY_LAYOUT_MODE, FlyerLayoutMode.LIST.name) }
                                currentPageIndex = 0
                            },
                            label = { Text("Filas") }
                        )
                        FilterChip(
                            selected = layoutMode == FlyerLayoutMode.GRID,
                            onClick = {
                                layoutMode = FlyerLayoutMode.GRID
                                prefs.edit { putString(KEY_LAYOUT_MODE, FlyerLayoutMode.GRID.name) }
                                currentPageIndex = 0
                            },
                            label = { Text("Grilla 3x3") }
                        )
                        FilterChip(
                            selected = showVolumePrices,
                            onClick = {
                                showVolumePrices = !showVolumePrices
                                prefs.edit { putBoolean(KEY_SHOW_VOLUME_PRICES, showVolumePrices) }
                            },
                            label = { Text("Ver Escalas") }
                        )
                        FilterChip(
                            selected = showPromoBadges,
                            onClick = {
                                showPromoBadges = !showPromoBadges
                                prefs.edit { putBoolean(KEY_SHOW_PROMO_BADGES, showPromoBadges) }
                            },
                            label = { Text("Ver Badges") }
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
                                text = "Página ${safePageIndex + 1} de $totalPages (${selectedProducts.size} productos)",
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

                // Flyer Live Preview Container (Enlarged and exact 9:16 aspect ratio matching 1080x1920 print canvas)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.96f)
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
                            footerContactText = footerContactInput
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Actions: Share & Download
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            coroutineScope.launch {
                                try {
                                    val loadedImages = FlyerExporter.preloadProductImages(
                                        context,
                                        selectedProducts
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
                                                loadedImages = loadedImages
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
                                        selectedProducts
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
                                                    loadedImages = loadedImages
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
    }
}
