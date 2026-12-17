package com.feliapp.ui.screens.promotions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class PromoFlyerAspect(val displayName: String, val widthPx: Int, val heightPx: Int) {
    STORY_9_16("Historia / Estado (9:16)", 1080, 1920),
    SQUARE_1_1("Post Feed (1:1)", 1080, 1080)
}

enum class PromoFlyerStyle(val displayName: String, val description: String) {
    MODERN_EDITORIAL(
        "Editorial Poster",
        "Diseño de cartel moderno con tipografía gigante, héroe central y composición de revista"
    ),
    NEON_FLASH("Flash Neón", "Alto contraste con acentos neón para máximo impacto"),
    STANDARD_BURGUNDY("Marca Borgoña", "Diseño borgoña y dorado clásico de la marca"),
    SAVINGS_GREEN("Verde Ahorro", "Enfocado en descuentos y propuesta de ahorro económico"),
    HERO_BRUTAL("Hero Impacto", "Tipografía gigante de fondo con producto estrella superpuesto"),
    CATALOG_OFERTAS(
        "Catálogo / Menú",
        "Tarjetas horizontales con productos desbordantes y precios destacados"
    ),
    AESTHETIC_GOURMET(
        "Aesthetic Gourmet",
        "Diseño minimalista con texto de fondo y elementos flotantes"
    )
}

data class PromoGroupDisplayItem(
    val groupName: String,
    val requiredQuantity: Int,
    val representativeProduct: Product?,
    val optionsCount: Int
)

data class PromoCalculationResult(
    val itemsWithQty: List<Pair<Product, Int>>,
    val groupItems: List<PromoGroupDisplayItem>,
    val isGroupCombo: Boolean,
    val originalTotal: Double,
    val promoPrice: Double,
    val savingsAmount: Double,
    val discountPercent: Int
)

fun calculatePromotionDetails(
    promotion: Promotion,
    allProducts: List<Product>
): PromoCalculationResult {
    val productMap = allProducts.associateBy { it.id }

    if (promotion.comboGroups.isNotEmpty()) {
        val groupItems = promotion.comboGroups.map { group ->
            val groupProducts = group.productIds.mapNotNull { productMap[it] }
            val representative = groupProducts.firstOrNull { !it.imageUrl.isNullOrBlank() }
                ?: groupProducts.firstOrNull()
            val reqQty = group.quantity.roundToInt().coerceAtLeast(1)
            PromoGroupDisplayItem(
                groupName = group.name.ifBlank { "Categoría" },
                requiredQuantity = reqQty,
                representativeProduct = representative,
                optionsCount = groupProducts.size
            )
        }

        val itemsWithQty = groupItems.mapNotNull { groupDisplay ->
            val product = groupDisplay.representativeProduct ?: return@mapNotNull null
            product to groupDisplay.requiredQuantity
        }

        val originalTotal = groupItems.sumOf { groupDisplay ->
            val rep = groupDisplay.representativeProduct
            val repPrice = rep?.price ?: 0f
            val multiplier = if (rep?.saleWeight == true) 10 else 1
            (repPrice * groupDisplay.requiredQuantity * multiplier).toDouble()
        }

        val promoPrice = when (promotion.discountType) {
            "FIXED_PRICE" -> promotion.discountValue
            "PERCENT" -> {
                if (originalTotal > 0) originalTotal * (1.0 - (promotion.discountValue / 100.0))
                else 0.0
            }

            "AMOUNT" -> maxOf(0.0, originalTotal - promotion.discountValue)
            else -> promotion.discountValue
        }

        val savingsAmount = maxOf(0.0, originalTotal - promoPrice)
        val discountPercent = if (originalTotal > 0) {
            ((savingsAmount / originalTotal) * 100).roundToInt()
        } else 0

        return PromoCalculationResult(
            itemsWithQty = itemsWithQty,
            groupItems = groupItems,
            isGroupCombo = true,
            originalTotal = originalTotal,
            promoPrice = promoPrice,
            savingsAmount = savingsAmount,
            discountPercent = discountPercent
        )
    }

    val itemsWithQtyDouble = if (promotion.comboItems.isNotEmpty()) {
        promotion.comboItems.mapNotNull { comboItem ->
            val product = productMap[comboItem.productId] ?: return@mapNotNull null
            product to comboItem.quantity.coerceAtLeast(0.001)
        }
    } else {
        promotion.productIds.mapNotNull { id ->
            val product = productMap[id] ?: return@mapNotNull null
            product to promotion.minQuantity.coerceAtLeast(1).toDouble()
        }
    }

    val itemsWithQty = itemsWithQtyDouble.map { (product, qty) ->
        product to qty.roundToInt().coerceAtLeast(1)
    }

    val originalTotal = itemsWithQtyDouble.sumOf { (product, qty) ->
        product.price.toDouble() * qty * (if (product.saleWeight) 10 else 1)
    }

    val promoPrice = when (promotion.discountType) {
        "FIXED_PRICE" -> promotion.discountValue
        "PERCENT" -> {
            if (originalTotal > 0) originalTotal * (1.0 - (promotion.discountValue / 100.0))
            else 0.0
        }

        "AMOUNT" -> maxOf(0.0, originalTotal - promotion.discountValue)
        else -> promotion.discountValue
    }

    val savingsAmount = maxOf(0.0, originalTotal - promoPrice)
    val discountPercent = if (originalTotal > 0) {
        ((savingsAmount / originalTotal) * 100).roundToInt()
    } else 0

    return PromoCalculationResult(
        itemsWithQty = itemsWithQty,
        groupItems = emptyList(),
        isGroupCombo = false,
        originalTotal = originalTotal,
        promoPrice = promoPrice,
        savingsAmount = savingsAmount,
        discountPercent = discountPercent
    )
}

@Composable
fun PromoFlyerTemplate(
    promotion: Promotion,
    allProducts: List<Product>,
    headerTagline: String = "¡SUPER COMBO!",
    title: String = "",
    subtitle: String = "",
    storeName: String = "LO DE FELI",
    footerContactText: String = "¡Hacé tu pedido por WhatsApp! • Consultá envíos",
    aspectRatio: PromoFlyerAspect = PromoFlyerAspect.STORY_9_16,
    flyerStyle: PromoFlyerStyle = PromoFlyerStyle.MODERN_EDITORIAL,
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val appIconBitmap = rememberAppIconBitmap()
    val calc = remember(promotion, allProducts) {
        calculatePromotionDetails(promotion, allProducts)
    }

    val effectiveTitle = title.ifBlank { promotion.name.ifBlank { "PROMOCIÓN ESPECIAL" } }
    val effectiveSubtitle = subtitle.ifBlank { promotion.description }

    when (flyerStyle) {
        PromoFlyerStyle.MODERN_EDITORIAL -> {
            ModernEditorialPosterFlyerLayout(
                calc = calc,
                effectiveTitle = effectiveTitle,
                effectiveSubtitle = effectiveSubtitle,
                headerTagline = headerTagline,
                storeName = storeName,
                footerContactText = footerContactText,
                aspectRatio = aspectRatio,
                loadedImages = loadedImages,
                appIconBitmap = appIconBitmap,
                modifier = modifier
            )
        }

        PromoFlyerStyle.HERO_BRUTAL -> {
            HeroBrutalFlyerLayout(
                calc = calc,
                effectiveTitle = effectiveTitle,
                effectiveSubtitle = effectiveSubtitle,
                headerTagline = headerTagline,
                storeName = storeName,
                footerContactText = footerContactText,
                aspectRatio = aspectRatio,
                loadedImages = loadedImages,
                appIconBitmap = appIconBitmap,
                modifier = modifier
            )
        }

        PromoFlyerStyle.CATALOG_OFERTAS -> {
            CatalogOfertasFlyerLayout(
                calc = calc,
                effectiveTitle = effectiveTitle,
                effectiveSubtitle = effectiveSubtitle,
                headerTagline = headerTagline,
                storeName = storeName,
                footerContactText = footerContactText,
                aspectRatio = aspectRatio,
                loadedImages = loadedImages,
                appIconBitmap = appIconBitmap,
                modifier = modifier
            )
        }

        PromoFlyerStyle.AESTHETIC_GOURMET -> {
            AestheticGourmetFlyerLayout(
                calc = calc,
                effectiveTitle = effectiveTitle,
                effectiveSubtitle = effectiveSubtitle,
                headerTagline = headerTagline,
                storeName = storeName,
                footerContactText = footerContactText,
                aspectRatio = aspectRatio,
                loadedImages = loadedImages,
                appIconBitmap = appIconBitmap,
                modifier = modifier
            )
        }

        else -> {
            StandardVerticalFlyerLayout(
                promotion = promotion,
                calc = calc,
                effectiveTitle = effectiveTitle,
                effectiveSubtitle = effectiveSubtitle,
                headerTagline = headerTagline,
                storeName = storeName,
                footerContactText = footerContactText,
                aspectRatio = aspectRatio,
                flyerStyle = flyerStyle,
                loadedImages = loadedImages,
                appIconBitmap = appIconBitmap,
                modifier = modifier
            )
        }
    }
}

// -----------------------------------------------------------------------------
// LAYOUT 0: MODERN EDITORIAL POSTER (Inspirado en la referencia Morning Brew Bistro)
// -----------------------------------------------------------------------------
@Composable
private fun ModernEditorialPosterFlyerLayout(
    calc: PromoCalculationResult,
    effectiveTitle: String,
    effectiveSubtitle: String,
    headerTagline: String,
    storeName: String,
    footerContactText: String,
    aspectRatio: PromoFlyerAspect,
    loadedImages: Map<String, ImageBitmap>,
    appIconBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val isSquare = aspectRatio == PromoFlyerAspect.SQUARE_1_1

    // Warm roasted cream / taupe background gradient
    val bgGradient = listOf(
        Color(0xFFDECFC0),
        Color(0xFFD2C1AF),
        Color(0xFFC3B09E)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgGradient))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP HEADER GRID (Store Brand Top-Left + Tagline Top-Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isSquare) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Top-Left: Store Name in Heavy Display Sans Typography (Stacked)
                val storeLines = remember(storeName) {
                    val name = storeName.ifBlank { "LO DE FELI" }.trim()
                    val parts = name.split("\\s+".toRegex())
                    if (parts.size >= 2) {
                        listOf(
                            parts.first().uppercase(),
                            parts.drop(1).joinToString(" ").uppercase()
                        )
                    } else {
                        listOf(name.uppercase(), "")
                    }
                }

                Column {
                    Text(
                        text = storeLines[0],
                        color = Color(0xFF1D120C),
                        fontSize = if (isSquare) 22.sp else 28.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        lineHeight = if (isSquare) 20.sp else 25.sp,
                        letterSpacing = (-0.5).sp
                    )
                    if (storeLines[1].isNotBlank()) {
                        Text(
                            text = storeLines[1],
                            color = Color(0xFF1D120C),
                            fontSize = if (isSquare) 22.sp else 28.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.SansSerif,
                            lineHeight = if (isSquare) 20.sp else 25.sp,
                            letterSpacing = (-0.5).sp
                        )
                    }
                }

                // Top-Right: Slogan / Tagline
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = headerTagline.ifBlank { "Rico • Casero .\nlisto para vos." },
                        color = Color(0xFF2E1E16),
                        fontSize = if (isSquare) 11.sp else 12.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        textAlign = TextAlign.End,
                        lineHeight = 15.sp
                    )
                }
            }

            // 2. CENTER HERO SHOWCASE (Giant White Condensed Backdrop Text + Floating Cutout Hero)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                // Layer 1: Giant Crisp White Condensed Backdrop Typography
                val backdropWord = remember(effectiveTitle) {
                    extractKeyBackdropWord(effectiveTitle)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "COMBO",
                        color = Color.White.copy(alpha = 0.98f),
                        fontSize = if (isSquare) 68.sp else 95.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = (-3).sp,
                        lineHeight = if (isSquare) 60.sp else 82.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = backdropWord,
                        color = Color.White.copy(alpha = 0.98f),
                        fontSize = if (isSquare) 68.sp else 95.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = (-3).sp,
                        lineHeight = if (isSquare) 60.sp else 82.sp,
                        textAlign = TextAlign.Center
                    )
                }

                // Main Combo Showcase Cluster (Floating Cutout Hero with Ambient Glow & Ground Shadow)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ComboProductsShowcase(
                        itemsWithQty = calc.itemsWithQty,
                        loadedImages = loadedImages,
                        isSquare = isSquare,
                        primaryAccent = Color(0xFF1D120C),
                        isGourmetStyle = true
                    )
                }
            }

            // 3. BOTTOM CONTENT GRID (Slogan Bottom-Left + Price Proposition Bottom-Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isSquare) 6.dp else 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Bottom-Left: Catchy Multi-line Slogan or Custom Subtitle (Full Text Without Truncation)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = effectiveSubtitle.ifBlank { "Super Sabroso.\n100% Casero.\nPedilo hoy." },
                        color = Color(0xFF1D120C),
                        fontSize = if (isSquare) 10.5.sp else 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.SansSerif,
                        lineHeight = if (isSquare) 13.5.sp else 15.sp,
                        softWrap = true
                    )
                }

                Spacer(Modifier.width(12.dp))

                // Bottom-Right: Value Callout Card with Special Price
                Surface(
                    color = Color(0xFF1D120C),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier.width(if (isSquare) 170.dp else 190.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "PRECIO ESPECIAL",
                            color = Color(0xFFFFD54F),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "$${calc.promoPrice.roundToInt()}",
                                color = Color.White,
                                fontSize = if (isSquare) 20.sp else 24.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.SansSerif
                            )
                            if (calc.savingsAmount > 0) {
                                Surface(
                                    color = Color(0xFFD32F2F),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "-$${calc.savingsAmount.roundToInt()}",
                                        color = Color.White,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(
                                            horizontal = 6.dp,
                                            vertical = 2.dp
                                        )
                                    )
                                }
                            } else if (calc.discountPercent > 0) {
                                Surface(
                                    color = Color(0xFFD32F2F),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${calc.discountPercent}% OFF",
                                        color = Color.White,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(
                                            horizontal = 6.dp,
                                            vertical = 2.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. FOOTER SOCIAL HANDLE & WATERMARK BAR
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Contact / Slogan Banner
                if (footerContactText.isNotBlank()) {
                    Text(
                        text = footerContactText,
                        color = Color(0xFF2E1E16),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.SansSerif,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                // Social Handle line
                Row(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    val handle = remember(storeName) {
                        val cleanName = storeName.lowercase().replace("\\s+".toRegex(), "")
                        if (cleanName.isNotBlank()) "@$cleanName" else "@lodefeli"
                    }
                    Text(
                        text = handle,
                        color = Color(0xFF1D120C),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif
                    )
                }

                FooterWatermark(appIconBitmap = appIconBitmap, isDark = false)
            }
        }
    }
}

// -----------------------------------------------------------------------------
// LAYOUT 1: HERO BRUTAL (Basado en Estilos Fast Food / Combo Impacto)
// -----------------------------------------------------------------------------
@Composable
private fun HeroBrutalFlyerLayout(
    calc: PromoCalculationResult,
    effectiveTitle: String,
    effectiveSubtitle: String,
    headerTagline: String,
    storeName: String,
    footerContactText: String,
    aspectRatio: PromoFlyerAspect,
    loadedImages: Map<String, ImageBitmap>,
    appIconBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val isSquare = aspectRatio == PromoFlyerAspect.SQUARE_1_1

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF880E4F),
                        Color(0xFFB71C1C),
                        Color(0xFFD32F2F),
                        Color(0xFF4A0000)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = if (isSquare) 8.dp else 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFFFFD600),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = storeName.ifBlank { "LO DE FELI" }.uppercase(),
                            color = Color.Black,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }

                Text(
                    text = headerTagline.ifBlank { "¡COMBO BRUTAL!" },
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = if (isSquare) 11.sp else 13.sp,
                    fontFamily = FontFamily.SansSerif
                )
            }

            // Giant Background Text & Main Combo Showcase Cluster
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background Layer: Giant Impact Typography
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "COMBO",
                        color = Color.White.copy(alpha = 0.22f),
                        fontSize = if (isSquare) 52.sp else 68.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = (-1).sp,
                        lineHeight = if (isSquare) 48.sp else 60.sp,
                        textAlign = TextAlign.Center
                    )
                    val backdropWord = remember(effectiveTitle) {
                        extractKeyBackdropWord(effectiveTitle)
                    }
                    Text(
                        text = backdropWord,
                        color = Color(0xFFFFD600).copy(alpha = 0.35f),
                        fontSize = if (isSquare) 42.sp else 54.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = (-1).sp,
                        lineHeight = if (isSquare) 40.sp else 50.sp,
                        textAlign = TextAlign.Center
                    )
                }

                // Foreground Layer: Multi-Product Showcase Cluster (Floating Cutouts)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.BottomEnd,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        ComboProductsShowcase(
                            itemsWithQty = calc.itemsWithQty,
                            loadedImages = loadedImages,
                            isSquare = isSquare,
                            primaryAccent = Color(0xFFFFD600)
                        )

                        // Floating Starburst / High Impact Price Badge
                        Surface(
                            color = Color(0xFFFFD600),
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .offset(x = 12.dp, y = 12.dp)
                                .border(2.dp, Color.Black, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = 12.dp,
                                    vertical = 6.dp
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (calc.discountPercent > 0) "¡${calc.discountPercent}% OFF!" else "POR APENAS",
                                    color = Color.Black,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.SansSerif
                                )
                                Text(
                                    text = "$${calc.promoPrice.roundToInt()}",
                                    color = Color(0xFFD32F2F),
                                    fontSize = if (isSquare) 22.sp else 26.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.SansSerif
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Title & Subtitle
                    Text(
                        text = effectiveTitle.uppercase(),
                        color = Color.White,
                        fontSize = if (isSquare) 16.sp else 20.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        textAlign = TextAlign.Center
                    )

                    if (effectiveSubtitle.isNotBlank()) {
                        Text(
                            text = effectiveSubtitle,
                            color = Color(0xFFFFE082),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Included Products or Groups Chips Row
                    if (calc.isGroupCombo && calc.groupItems.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(
                                6.dp,
                                Alignment.CenterHorizontally
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            calc.groupItems.take(3).forEach { group ->
                                Surface(
                                    color = Color.Black.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.border(
                                        1.dp,
                                        Color(0xFFFFD600),
                                        RoundedCornerShape(12.dp)
                                    )
                                ) {
                                    Text(
                                        text = "${group.requiredQuantity}x ${group.groupName} (a elección)",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.SansSerif,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else if (calc.itemsWithQty.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(
                                6.dp,
                                Alignment.CenterHorizontally
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            calc.itemsWithQty.take(3).forEach { (product, qty) ->
                                Surface(
                                    color = Color.Black.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.border(
                                        1.dp,
                                        Color(0xFFFFD600),
                                        RoundedCornerShape(12.dp)
                                    )
                                ) {
                                    Text(
                                        text = "${qty}x ${product.article}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.SansSerif,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom CTA Callout Strip & Watermark
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = Color(0xFFFFD600),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = footerContactText.ifBlank { "¡HACÉ TU PEDIDO YA POR WHATSAPP!" },
                        color = Color.Black,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = if (isSquare) 6.dp else 8.dp)
                    )
                }

                FooterWatermark(
                    appIconBitmap = appIconBitmap,
                    isDark = true
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// LAYOUT 2: CATALOG / MENÚ DE OFERTAS (Basado en Fotos 1 y 4)
// -----------------------------------------------------------------------------
@Composable
private fun CatalogOfertasFlyerLayout(
    calc: PromoCalculationResult,
    effectiveTitle: String,
    effectiveSubtitle: String,
    headerTagline: String,
    storeName: String,
    footerContactText: String,
    aspectRatio: PromoFlyerAspect,
    loadedImages: Map<String, ImageBitmap>,
    appIconBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val isSquare = aspectRatio == PromoFlyerAspect.SQUARE_1_1

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFC62828),
                        Color(0xFFB71C1C),
                        Color(0xFF880E4F)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Top Title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isSquare) 8.dp else 12.dp, bottom = 4.dp)
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = (headerTagline.ifBlank { storeName.ifBlank { "LO DE FELI" } }).uppercase(),
                        color = Color(0xFFC62828),
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = effectiveTitle.uppercase(),
                    color = Color.White,
                    fontSize = if (isSquare) 18.sp else 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                if (effectiveSubtitle.isNotBlank()) {
                    Text(
                        text = effectiveSubtitle,
                        color = Color(0xFFFFCDD2),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Cards Showcase List with Pop-Out product images
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(
                    if (isSquare) 6.dp else 10.dp,
                    Alignment.CenterVertically
                )
            ) {
                val maxDisplay = if (isSquare) 3 else 4

                if (calc.isGroupCombo && calc.groupItems.isNotEmpty()) {
                    calc.groupItems.take(maxDisplay).forEach { group ->
                        CatalogGroupCardItem(
                            group = group,
                            loadedImages = loadedImages,
                            isSquare = isSquare
                        )
                    }
                } else {
                    val displayList = calc.itemsWithQty.take(maxDisplay)
                    if (displayList.isEmpty()) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "OFERTA ESPECIAL",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp,
                                    color = Color(0xFFC62828)
                                )
                                Text(
                                    text = "$${calc.promoPrice.roundToInt()}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 28.sp,
                                    color = Color.Black
                                )
                            }
                        }
                    } else {
                        displayList.forEach { (product, qty) ->
                            CatalogCardItem(
                                product = product,
                                quantity = qty,
                                loadedImages = loadedImages,
                                isSquare = isSquare
                            )
                        }
                    }
                }
            }

            // Footer Contact Strip & Total Summary
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = Color(0xFFFFD600),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = if (isSquare) 6.dp else 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "LLEVÁ EL COMBO POR:",
                                color = Color.Black,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$${calc.promoPrice.roundToInt()}",
                                    color = Color(0xFFC62828),
                                    fontSize = if (isSquare) 20.sp else 24.sp,
                                    fontWeight = FontWeight.Black
                                )
                                if (calc.originalTotal > calc.promoPrice) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "$${calc.originalTotal.roundToInt()}",
                                        color = Color.DarkGray,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.LineThrough,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = footerContactText.ifBlank { "¡Hacé tu pedido por WhatsApp!" },
                            color = Color.Black,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(160.dp)
                        )
                    }
                }

                FooterWatermark(appIconBitmap = appIconBitmap, isDark = true)
            }
        }
    }
}

@Composable
private fun CatalogGroupCardItem(
    group: PromoGroupDisplayItem,
    loadedImages: Map<String, ImageBitmap>,
    isSquare: Boolean
) {
    val product = group.representativeProduct
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (isSquare) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FreeFloatingCutoutFrame(
                product = product,
                size = if (isSquare) 46.dp else 54.dp,
                loadedImages = loadedImages,
                badgeQuantity = 1,
                glowColor = Color(0xFFFFD600).copy(alpha = 0.3f)
            )

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${group.requiredQuantity}x ${group.groupName.uppercase()} (A ELECCIÓN)",
                    color = Color.Black,
                    fontSize = if (isSquare) 11.sp else 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${group.optionsCount} opciones disponibles",
                    color = Color(0xFFC62828),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                color = Color(0xFFFFECB3),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "INCLUIDO",
                    color = Color(0xFFB71C1C),
                    fontSize = if (isSquare) 10.sp else 11.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CatalogCardItem(
    product: Product,
    quantity: Int,
    loadedImages: Map<String, ImageBitmap>,
    isSquare: Boolean
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (isSquare) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FreeFloatingCutoutFrame(
                product = product,
                size = if (isSquare) 46.dp else 54.dp,
                loadedImages = loadedImages,
                badgeQuantity = quantity,
                glowColor = Color(0xFFFFD600).copy(alpha = 0.3f)
            )

            Spacer(Modifier.width(10.dp))

            // Article info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${quantity}x ${product.article}",
                    color = Color.Black,
                    fontSize = if (isSquare) 12.sp else 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (product.branch.isNotBlank()) {
                    Text(
                        text = product.branch,
                        color = Color.Gray,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Individual Price tag
            Surface(
                color = Color(0xFFFFECB3),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "$${product.price.roundToInt()}",
                    color = Color(0xFFB71C1C),
                    fontSize = if (isSquare) 12.sp else 13.5.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// LAYOUT 3: AESTHETIC GOURMET (Editorial Serif & Minimalista Flotante)
// -----------------------------------------------------------------------------
@Composable
private fun AestheticGourmetFlyerLayout(
    calc: PromoCalculationResult,
    effectiveTitle: String,
    effectiveSubtitle: String,
    headerTagline: String,
    storeName: String,
    footerContactText: String,
    aspectRatio: PromoFlyerAspect,
    loadedImages: Map<String, ImageBitmap>,
    appIconBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val isSquare = aspectRatio == PromoFlyerAspect.SQUARE_1_1

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEFEBE9),
                        Color(0xFFD7CCC8),
                        Color(0xFFBCAAA4)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Bar Top Corners - Editorial Serif Style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isSquare) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = storeName.ifBlank { "MORNING BREW" }.uppercase(),
                        color = Color(0xFF3E2723),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = headerTagline.ifBlank { "Edición Especial" },
                        color = Color(0xFF5D4037),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 0.5.sp
                    )
                }

                Surface(
                    color = Color(0xFF3E2723),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (calc.discountPercent > 0) "${calc.discountPercent}% OFF" else "PROMO",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Center Floating Hero + Giant Cutout Backdrop Text
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Layer 1: Giant Backdrop Serif Typography
                val backdropWord = remember(effectiveTitle) {
                    extractKeyBackdropWord(effectiveTitle)
                }
                Text(
                    text = backdropWord,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = if (isSquare) 52.sp else 64.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center,
                    lineHeight = if (isSquare) 50.sp else 60.sp,
                    letterSpacing = 1.sp
                )

                // Layer 2: Main Combo Showcase Cluster (Floating Cutouts)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    ComboProductsShowcase(
                        itemsWithQty = calc.itemsWithQty,
                        loadedImages = loadedImages,
                        isSquare = isSquare,
                        primaryAccent = Color(0xFF8D6E63),
                        isGourmetStyle = true
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = effectiveTitle,
                        color = Color(0xFF3E2723),
                        fontSize = if (isSquare) 16.sp else 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 0.5.sp,
                        textAlign = TextAlign.Center
                    )

                    if (effectiveSubtitle.isNotBlank()) {
                        Text(
                            text = effectiveSubtitle,
                            color = Color(0xFF5D4037),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = FontFamily.Serif,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                // Decorative Floating Star
                Surface(
                    color = Color(0xFF3E2723),
                    shape = CircleShape,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 24.dp, top = 10.dp)
                        .size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFD600),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Bottom Value Proposition Callout & Footer
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = Color(0xFF3E2723),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = if (isSquare) 8.dp else 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "PRECIO ESPECIAL",
                                color = Color(0xFFD7CCC8),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "$${calc.promoPrice.roundToInt()}",
                                color = Color.White,
                                fontSize = if (isSquare) 22.sp else 26.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif
                            )
                        }

                        if (calc.savingsAmount > 0) {
                            Surface(
                                color = Color(0xFF8D6E63),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "¡Ahorrás $${calc.savingsAmount.roundToInt()}!",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Serif,
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 5.dp
                                    )
                                )
                            }
                        }
                    }
                }

                Text(
                    text = footerContactText.ifBlank { "¡Hacé tu pedido por WhatsApp!" },
                    color = Color(0xFF3E2723),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                FooterWatermark(appIconBitmap = appIconBitmap, isDark = false)
            }
        }
    }
}

// -----------------------------------------------------------------------------
// LAYOUT BASE: STANDARD VERTICAL (Neon Flash, Burgundy, Savings Green)
// -----------------------------------------------------------------------------
@Composable
private fun StandardVerticalFlyerLayout(
    promotion: Promotion,
    calc: PromoCalculationResult,
    effectiveTitle: String,
    effectiveSubtitle: String,
    headerTagline: String,
    storeName: String,
    footerContactText: String,
    aspectRatio: PromoFlyerAspect,
    flyerStyle: PromoFlyerStyle,
    loadedImages: Map<String, ImageBitmap>,
    appIconBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val (bgGradient, headerGradient, primaryAccent, badgeBg, badgeText) = when (flyerStyle) {
        PromoFlyerStyle.NEON_FLASH -> Quintuple(
            listOf(Color(0xFF121212), Color(0xFF1E1E24), Color(0xFF0F0F14)),
            listOf(Color(0xFFD32F2F), Color(0xFFFF5722), Color(0xFFE65100)),
            Color(0xFFFFD600), // Vibrant Neon Gold
            Color(0xFFFFD600),
            Color(0xFF000000)
        )

        PromoFlyerStyle.STANDARD_BURGUNDY -> Quintuple(
            listOf(Color(0xFFFAF8F5), Color(0xFFF3EFEA), Color(0xFFE8E0D5)),
            listOf(Color(0xFF8B1515), Color(0xFFA61E1E), Color(0xFF6B0F0F)),
            Color(0xFF8B1515),
            Color(0xFFD4AF37), // Metallic Gold
            Color(0xFF332200)
        )

        PromoFlyerStyle.SAVINGS_GREEN -> Quintuple(
            listOf(Color(0xFFF0FDF4), Color(0xFFDCFCE7), Color(0xFFBBF7D0)),
            listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF064E3B)),
            Color(0xFF047857),
            Color(0xFF10B981),
            Color(0xFFFFFFFF)
        )

        else -> Quintuple(
            listOf(Color(0xFF121212), Color(0xFF1E1E24), Color(0xFF0F0F14)),
            listOf(Color(0xFFD32F2F), Color(0xFFFF5722), Color(0xFFE65100)),
            Color(0xFFFFD600),
            Color(0xFFFFD600),
            Color(0xFF000000)
        )
    }

    val isDarkTheme = flyerStyle == PromoFlyerStyle.NEON_FLASH
    val textColorPrimary = if (isDarkTheme) Color.White else Color(0xFF111827)
    val textColorSecondary = if (isDarkTheme) Color(0xFFD1D5DB) else Color(0xFF4B5563)
    val cardBgColor = if (isDarkTheme) Color(0xFF26262E) else Color.White
    val cardBorderColor = if (isDarkTheme) Color(0xFF3F3F46) else Color(0xFFE5E7EB)

    val isSquare = aspectRatio == PromoFlyerAspect.SQUARE_1_1

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgGradient))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP HEADER BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isSquare) 72.dp else 92.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isSquare) 52.dp else 68.dp)
                        .background(Brush.horizontalGradient(headerGradient))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FlashOn,
                                    contentDescription = null,
                                    tint = badgeText,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = storeName.ifBlank { "LO DE FELI" }.uppercase(),
                                    color = badgeText,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Text(
                            text = headerTagline.ifBlank { "¡OFERTA IMPERDIBLE!" },
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = if (isSquare) 10.5.sp else 12.sp
                        )
                    }
                }

                // Overlapping Logo Emblem
                Surface(
                    shape = CircleShape,
                    color = cardBgColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(if (isSquare) 44.dp else 52.dp)
                        .align(Alignment.BottomCenter)
                        .border(2.dp, primaryAccent, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = "Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = "Logo",
                                tint = primaryAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // 2. PROMO TITLE & SUBTITLE
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp)
            ) {
                Text(
                    text = effectiveTitle.uppercase(),
                    color = primaryAccent,
                    fontSize = if (isSquare) 18.sp else 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    lineHeight = if (isSquare) 20.sp else 24.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (effectiveSubtitle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = effectiveSubtitle,
                        color = textColorSecondary,
                        fontSize = if (isSquare) 10.5.sp else 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3. MAIN VALUE PROPOSITION (PRICE & SAVINGS BADGE)
            Surface(
                color = cardBgColor,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp)
                    .border(1.5.dp, primaryAccent, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = if (isSquare) 8.dp else 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PRECIO PROMO",
                            color = textColorSecondary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$${calc.promoPrice.roundToInt()}",
                                color = primaryAccent,
                                fontSize = if (isSquare) 24.sp else 28.sp,
                                fontWeight = FontWeight.Black
                            )
                            if (calc.originalTotal > calc.promoPrice) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "$${calc.originalTotal.roundToInt()}",
                                    color = textColorSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.LineThrough,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                        }
                    }

                    // Savings Pill Callout
                    if (calc.savingsAmount > 0) {
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "¡AHORRÁS!",
                                    color = badgeText,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "$${calc.savingsAmount.roundToInt()}",
                                    color = badgeText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    } else if (calc.discountPercent > 0) {
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "¡${calc.discountPercent}% OFF!",
                                color = badgeText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 4. ITEMS INCLUDED BREAKDOWN SHOWCASE
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (calc.isGroupCombo && calc.groupItems.isNotEmpty()) {
                    val maxItems = if (isSquare) 3 else 4
                    val displayGroups = calc.groupItems.take(maxItems)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(
                            if (isSquare) 4.dp else 6.dp,
                            Alignment.CenterVertically
                        )
                    ) {
                        Text(
                            text = "INCLUYE:",
                            color = primaryAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(start = 2.dp)
                        )

                        displayGroups.forEach { group ->
                            PromoGroupRow(
                                group = group,
                                isDarkTheme = isDarkTheme,
                                cardBgColor = cardBgColor,
                                cardBorderColor = cardBorderColor,
                                primaryAccent = primaryAccent,
                                loadedImages = loadedImages,
                                isSquare = isSquare
                            )
                        }
                    }
                } else if (calc.itemsWithQty.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = primaryAccent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "¡Aprovechá esta promoción especial!",
                            color = textColorPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    val maxItems = if (isSquare) 3 else 5
                    val displayItems = calc.itemsWithQty.take(maxItems)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(
                            if (isSquare) 4.dp else 6.dp,
                            Alignment.CenterVertically
                        )
                    ) {
                        Text(
                            text = "INCLUYE:",
                            color = primaryAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(start = 2.dp)
                        )

                        displayItems.forEach { (product, qty) ->
                            PromoItemRow(
                                product = product,
                                quantity = qty,
                                isDarkTheme = isDarkTheme,
                                cardBgColor = cardBgColor,
                                cardBorderColor = cardBorderColor,
                                primaryAccent = primaryAccent,
                                loadedImages = loadedImages,
                                isSquare = isSquare
                            )
                        }

                        if (calc.itemsWithQty.size > maxItems) {
                            val extraCount = calc.itemsWithQty.size - maxItems
                            Text(
                                text = "+ $extraCount producto(s) más incluidos",
                                color = textColorSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 5. VALIDITY & FOOTER CTA BAR
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Validity Line
                val validityText = remember(promotion.endAt) {
                    if (promotion.endAt > 0) {
                        val dateStr =
                            SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-AR")).format(
                                Date(promotion.endAt)
                            )
                        "Válido hasta el $dateStr o hasta agotar stock"
                    } else "Válido hasta agotar stock"
                }

                Text(
                    text = validityText,
                    color = textColorSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                // Call-To-Action Contact Bar
                Surface(
                    color = primaryAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val contactText =
                        footerContactText.ifBlank { "¡Hacé tu pedido por WhatsApp! • Consultá envíos" }
                    Text(
                        text = contactText,
                        color = if (isDarkTheme) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(
                            vertical = if (isSquare) 6.dp else 8.dp,
                            horizontal = 12.dp
                        )
                    )
                }

                FooterWatermark(appIconBitmap = appIconBitmap, isDark = isDarkTheme)
            }
        }
    }
}

// -----------------------------------------------------------------------------
// HELPER COMPONENTS FOR FREE-FLOATING TRANSPARENT CUTOUT COMBO SHOWCASES
// -----------------------------------------------------------------------------
@Composable
private fun ComboProductsShowcase(
    itemsWithQty: List<Pair<Product, Int>>,
    loadedImages: Map<String, ImageBitmap>,
    isSquare: Boolean,
    primaryAccent: Color,
    isGourmetStyle: Boolean = false
) {
    if (itemsWithQty.size <= 1) {
        val (heroProduct, qty) = itemsWithQty.firstOrNull() ?: (null to 1)
        val heroSize = if (isGourmetStyle) {
            if (isSquare) 210.dp else 270.dp
        } else {
            if (isSquare) 140.dp else 175.dp
        }
        FreeFloatingCutoutFrame(
            product = heroProduct,
            size = heroSize,
            loadedImages = loadedImages,
            badgeQuantity = qty,
            glowColor = if (isGourmetStyle) Color(0xFF8D6E63).copy(alpha = 0.35f) else primaryAccent.copy(
                alpha = 0.4f
            ),
            rotationDegrees = if (isGourmetStyle) -6f else 0f
        )
    } else {
        // Multi-product Combo Cluster (2 to 3 overlapping floating cutouts in 3D depth)
        val displayItems = itemsWithQty.take(3)
        val containerHeight = if (isGourmetStyle) {
            if (isSquare) 210.dp else 260.dp
        } else {
            if (isSquare) 150.dp else 185.dp
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(containerHeight)
                .fillMaxWidth()
        ) {
            displayItems.forEachIndexed { index, (product, qty) ->
                val size: Dp = if (isGourmetStyle) {
                    when (index) {
                        0 -> if (isSquare) 160.dp else 200.dp
                        1 -> if (isSquare) 130.dp else 160.dp
                        else -> if (isSquare) 110.dp else 135.dp
                    }
                } else {
                    when (index) {
                        0 -> if (isSquare) 110.dp else 135.dp
                        1 -> if (isSquare) 90.dp else 110.dp
                        else -> if (isSquare) 78.dp else 92.dp
                    }
                }
                val offsetX: Dp = when (index) {
                    0 -> (-38).dp
                    1 -> (40).dp
                    else -> (0).dp
                }
                val offsetY: Dp = when (index) {
                    0 -> (-12).dp
                    1 -> (-28).dp
                    else -> (36).dp
                }
                val tiltAngle: Float = if (isGourmetStyle) {
                    when (index) {
                        0 -> -7f
                        1 -> 8f
                        else -> -4f
                    }
                } else 0f

                Box(
                    modifier = Modifier.offset(x = offsetX, y = offsetY)
                ) {
                    FreeFloatingCutoutFrame(
                        product = product,
                        size = size,
                        loadedImages = loadedImages,
                        badgeQuantity = qty,
                        glowColor = if (isGourmetStyle) Color(0xFF8D6E63).copy(alpha = 0.3f) else primaryAccent.copy(
                            alpha = 0.35f
                        ),
                        rotationDegrees = tiltAngle
                    )
                }
            }
        }
    }
}

@Composable
private fun FreeFloatingCutoutFrame(
    product: Product?,
    size: Dp,
    loadedImages: Map<String, ImageBitmap>,
    badgeQuantity: Int = 1,
    glowColor: Color = Color(0xFFFFD600).copy(alpha = 0.35f),
    rotationDegrees: Float = 0f
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .graphicsLayer { rotationZ = rotationDegrees }
    ) {
        // Realistic Dark Cast Ground Shadow under Cutout
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (size.value * 0.12f).dp)
                .width((size.value * 0.82f).dp)
                .height((size.value * 0.16f).dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Black.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Ambient Radial Glow Backdrop behind PNG Cutout
        Box(
            modifier = Modifier
                .size((size.value * 0.88f).dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            glowColor,
                            glowColor.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Floating PNG Cutout
        if (product != null) {
            val preloadedBitmap = product.imageUrl?.let { loadedImages[it] }
            if (preloadedBitmap != null) {
                Image(
                    bitmap = preloadedBitmap,
                    contentDescription = product.article,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(0.92f)
                )
            } else if (!product.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(product.imageUrl)
                        .crossfade(true)
                        .allowHardware(false)
                        .build(),
                    contentDescription = product.article,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(0.92f)
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size((size.value * 0.7f).dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size((size.value * 0.35f).dp)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size((size.value * 0.7f).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size((size.value * 0.35f).dp)
                    )
                }
            }
        }

        // Quantity Badge
        if (badgeQuantity > 1) {
            Surface(
                color = Color(0xFFFFD600),
                shape = CircleShape,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .border(1.5.dp, Color.Black, CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${badgeQuantity}x",
                        color = Color.Black,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun PromoGroupRow(
    group: PromoGroupDisplayItem,
    isDarkTheme: Boolean,
    cardBgColor: Color,
    cardBorderColor: Color,
    primaryAccent: Color,
    loadedImages: Map<String, ImageBitmap>,
    isSquare: Boolean
) {
    val product = group.representativeProduct
    Surface(
        color = cardBgColor,
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cardBorderColor, RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (isSquare) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = primaryAccent,
                shape = CircleShape,
                modifier = Modifier.size(if (isSquare) 24.dp else 28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${group.requiredQuantity}x",
                        color = if (isDarkTheme) Color.Black else Color.White,
                        fontSize = if (isSquare) 10.5.sp else 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            FreeFloatingCutoutFrame(
                product = product,
                size = if (isSquare) 34.dp else 40.dp,
                loadedImages = loadedImages,
                badgeQuantity = 1,
                glowColor = primaryAccent.copy(alpha = 0.25f)
            )

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${group.groupName.uppercase()} (A ELECCIÓN)",
                    color = if (isDarkTheme) Color.White else Color(0xFF1F2937),
                    fontSize = if (isSquare) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${group.optionsCount} opciones disponibles",
                    color = primaryAccent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PromoItemRow(
    product: Product,
    quantity: Int,
    isDarkTheme: Boolean,
    cardBgColor: Color,
    cardBorderColor: Color,
    primaryAccent: Color,
    loadedImages: Map<String, ImageBitmap>,
    isSquare: Boolean
) {
    Surface(
        color = cardBgColor,
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cardBorderColor, RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (isSquare) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quantity Badge
            Surface(
                color = primaryAccent,
                shape = CircleShape,
                modifier = Modifier.size(if (isSquare) 24.dp else 28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${quantity}x",
                        color = if (isDarkTheme) Color.Black else Color.White,
                        fontSize = if (isSquare) 10.5.sp else 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            FreeFloatingCutoutFrame(
                product = product,
                size = if (isSquare) 34.dp else 40.dp,
                loadedImages = loadedImages,
                badgeQuantity = 1,
                glowColor = primaryAccent.copy(alpha = 0.25f)
            )

            Spacer(Modifier.width(10.dp))

            // Article Details
            Column(modifier = Modifier.weight(1f)) {
                if (product.branch.isNotBlank()) {
                    Text(
                        text = product.branch.uppercase(),
                        color = primaryAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = product.article.ifBlank { "Producto" },
                    color = if (isDarkTheme) Color.White else Color(0xFF1F2937),
                    fontSize = if (isSquare) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FooterWatermark(
    appIconBitmap: ImageBitmap?,
    isDark: Boolean
) {
    Surface(
        color = if (isDark) Color(0xFF09090B) else Color(0xFF1E293B),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (appIconBitmap != null) {
                Image(
                    bitmap = appIconBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    tint = Color.LightGray,
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(Modifier.width(5.dp))
            Text(
                text = "Generado por ",
                color = Color.LightGray,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "FeliApp",
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun extractKeyBackdropWord(title: String): String {
    val clean = title.uppercase().trim()
    val words = clean.split("\\s+".toRegex()).filter {
        (it.length >= 3) && it != "COMBO" && it != "PROMO" && it != "OFERTA" && it != "FINDE"
    }
    return if (words.isNotEmpty()) words.first() else if (clean.isNotBlank()) clean.take(8) else "OFERTA"
}

@Composable
private fun rememberAppIconBitmap(): ImageBitmap? {
    val context = LocalContext.current
    return remember(context) {
        try {
            val drawable = context.packageManager.getApplicationIcon(context.packageName)
            val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 128
            val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 128
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
