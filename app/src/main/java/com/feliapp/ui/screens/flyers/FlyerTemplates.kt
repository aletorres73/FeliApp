package com.feliapp.ui.screens.flyers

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.VolumePrice
import com.feliapp.ui.theme.BackgroundLight
import com.feliapp.ui.theme.OnPrimaryLight
import com.feliapp.ui.theme.OnSurfaceLight
import com.feliapp.ui.theme.OnSurfaceVariantLight
import com.feliapp.ui.theme.OutlineVariantLight
import com.feliapp.ui.theme.PrimaryLight
import com.feliapp.ui.theme.SecondaryContainerLight
import com.feliapp.ui.theme.SecondaryLight
import com.feliapp.ui.theme.SurfaceContainerLight
import com.feliapp.ui.theme.SurfaceLight
import kotlin.math.roundToInt

enum class FlyerLayoutMode {
    LIST, // Filas (1 columna)
    GRID  // Cuadrícula (3 columnas - estilo catálogo tradicional)
}

enum class FlyerStyle(val displayName: String, val description: String) {
    STANDARD("Estándar", "Diseño borgoña institucional y equilibrado"),
    VOLUME_SPECIAL("Escala y Volumen", "Destaca precios por mayor y ventas por cantidad (+3, +6)"),
    PROMO_FLASH(
        "Promos Flash & Combos",
        "Tema de alto impacto con badges de % OFF y ofertas especiales"
    )
}

@Composable
fun FlyerStoryTemplate(
    title: String,
    subtitle: String,
    products: List<Product>,
    layoutMode: FlyerLayoutMode = FlyerLayoutMode.GRID,
    flyerStyle: FlyerStyle = FlyerStyle.STANDARD,
    showVolumePrices: Boolean = true,
    showPromoBadges: Boolean = true,
    pageIndex: Int = 1,
    totalPages: Int = 1,
    storeName: String = "LO DE FELI",
    headerTagline: String = "¡OFERTAS DEL DÍA!",
    footerContactText: String = "¡Hacé tu pedido por WhatsApp! • Consultá envíos",
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    pageSubtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val appIconBitmap = rememberAppIconBitmap()

    // Header gradient and theme accent colors according to selected FlyerStyle
    val (headerGradientColors, primaryBadgeColor, taglineBgColor) = when (flyerStyle) {
        FlyerStyle.STANDARD -> Triple(
            listOf(PrimaryLight, Color(0xFF9E1B1B), Color(0xFF7A1414)),
            PrimaryLight,
            SecondaryLight
        )
        FlyerStyle.VOLUME_SPECIAL -> Triple(
            listOf(Color(0xFF0D5C3A), Color(0xFF1B8A5A), Color(0xFF084028)),
            Color(0xFF0D5C3A),
            Color(0xFF1565C0)
        )
        FlyerStyle.PROMO_FLASH -> Triple(
            listOf(Color(0xFFD32F2F), Color(0xFFE65100), Color(0xFFBF360C)),
            Color(0xFFD32F2F),
            Color(0xFFFF8F00)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // HEADER BANNER WITH OVERLAPPING LOGO BADGE
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                // Background Banner in Style Gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                        .background(Brush.verticalGradient(colors = headerGradientColors))
                ) {
                    // Header Accents: Store Badge & Tagline
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            color = taglineBgColor,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = SecondaryContainerLight,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = storeName.ifBlank { "LO DE FELI" }.uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.5.sp
                                )
                            }
                        }

                        Text(
                            text = headerTagline.ifBlank { "¡OFERTAS DEL DÍA!" },
                            color = SecondaryContainerLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }

                // Overlapping Circular Logo Badge
                Surface(
                    shape = CircleShape,
                    color = SurfaceLight,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.BottomCenter)
                        .border(2.5.dp, SurfaceLight, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SurfaceLight)
                            .padding(2.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = "Logo FeliApp",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = "Logo FeliApp",
                                tint = primaryBadgeColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // TITLE AND SUBTITLE SECTION
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
            ) {
                Text(
                    text = title.ifBlank {
                        when (flyerStyle) {
                            FlyerStyle.STANDARD -> "¡SÚPER OFERTAS!"
                            FlyerStyle.VOLUME_SPECIAL -> "¡LLEVANDO MÁS PAGÁS MENOS!"
                            FlyerStyle.PROMO_FLASH -> "¡PROMOCIONES IMPERDIBLES!"
                        }
                    },
                    color = primaryBadgeColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    lineHeight = 23.sp
                )

                val effectiveSubtitle = listOfNotNull(
                    subtitle.takeIf { it.isNotBlank() },
                    pageSubtitle?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")

                if (effectiveSubtitle.isNotBlank()) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = effectiveSubtitle,
                        color = OnSurfaceVariantLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            // PRODUCTS DISPLAY CONTAINER (Grid or List)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (products.size == 1) {
                    // Single Product Hero Layout (Used in both LIST and GRID modes when there's 1 item)
                    FlyerSingleProductHeroItem(
                        product = products.first(),
                        flyerStyle = flyerStyle,
                        showVolumePrices = showVolumePrices,
                        showPromoBadges = showPromoBadges,
                        primaryBadgeColor = primaryBadgeColor,
                        loadedImages = loadedImages
                    )
                } else if (layoutMode == FlyerLayoutMode.GRID) {
                    // 3-COLUMN GRID
                    val rows = products.chunked(3)
                    val circleSize = when (rows.size) {
                        1 -> if (products.size <= 2) 108.dp else 100.dp
                        2 -> 80.dp
                        else -> 50.dp
                    }
                    val rowSpacing = when (rows.size) {
                        1 -> if (products.size <= 2) 22.dp else 18.dp
                        2 -> 10.dp
                        else -> 2.dp
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(
                            rowSpacing,
                            Alignment.CenterVertically
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        rows.forEach { rowProducts ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Top
                            ) {
                                rowProducts.forEach { product ->
                                    FlyerProductGridItem(
                                        product = product,
                                        circleSize = circleSize,
                                        flyerStyle = flyerStyle,
                                        showVolumePrices = showVolumePrices,
                                        showPromoBadges = showPromoBadges,
                                        primaryBadgeColor = primaryBadgeColor,
                                        loadedImages = loadedImages,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowProducts.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    // 1-COLUMN LIST MODE (max 5 products per page)
                    val isFiveItems = products.size >= 5
                    val isFourOrMore = products.size >= 4
                    val itemSpacing =
                        if (products.size == 2) 12.dp else if (isFiveItems) 2.dp else if (isFourOrMore) 3.dp else 6.dp
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(
                            itemSpacing,
                            Alignment.CenterVertically
                        )
                    ) {
                        products.forEach { product ->
                            FlyerProductRowItem(
                                product = product,
                                flyerStyle = flyerStyle,
                                showVolumePrices = showVolumePrices,
                                showPromoBadges = showPromoBadges,
                                primaryBadgeColor = primaryBadgeColor,
                                loadedImages = loadedImages,
                                isCompact = isFourOrMore
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // FOOTER & WATERMARK SECTION WITH SAFE PRINT MARGIN
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Call-To-Action Contact Bar
                Surface(
                    color = primaryBadgeColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val pageText = if (totalPages > 1) "  •  Pág $pageIndex de $totalPages" else ""
                    val contactText =
                        footerContactText.ifBlank { "¡Hacé tu pedido por WhatsApp! • Consultá envíos" }
                    Text(
                        text = "$contactText$pageText",
                        color = OnPrimaryLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                    )
                }

                // Watermark: Generado por FeliApp
                Surface(
                    color = OnSurfaceLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = SecondaryContainerLight,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Generado por ",
                            color = OutlineVariantLight,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "FeliApp",
                            color = SecondaryContainerLight,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlyerSingleProductHeroItem(
    product: Product,
    flyerStyle: FlyerStyle = FlyerStyle.STANDARD,
    showVolumePrices: Boolean = true,
    showPromoBadges: Boolean = true,
    primaryBadgeColor: Color = PrimaryLight,
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val hasVolumePrice = product.volumePrices.isNotEmpty()
    val hasDiscount = (product.suggestedPrice != null && product.suggestedPrice > product.price)

    val ribbonText = remember(product, flyerStyle) {
        when {
            product.isCombo -> "COMBO"
            hasDiscount -> "% OFF"
            hasVolumePrice -> "OFERTA"
            flyerStyle == FlyerStyle.PROMO_FLASH -> "PROMO"
            else -> null
        }
    }

    Surface(
        color = SurfaceLight,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.5.dp, OutlineVariantLight, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Hero Large Circle Image with Price Badge & Ribbon
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = SurfaceLight,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(125.dp)
                            .border(3.dp, OutlineVariantLight, CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(SurfaceContainerLight)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val preloadedBitmap = product.imageUrl?.let { loadedImages[it] }
                            if (preloadedBitmap != null) {
                                Image(
                                    bitmap = preloadedBitmap,
                                    contentDescription = product.article,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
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
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.ShoppingBag,
                                    contentDescription = null,
                                    tint = SecondaryLight,
                                    modifier = Modifier.size(56.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                }

                // Optional Promo Ribbon Badge Top-Right
                if (showPromoBadges && ribbonText != null) {
                    PromoRibbonBadge(
                        text = ribbonText,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-8).dp, y = 0.dp)
                    )
                }

                // Price Badge centered at bottom of circle
                Surface(
                    color = primaryBadgeColor,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 2.dp)
                ) {
                    Text(
                        text = formatPrice(product.price),
                        color = OnPrimaryLight,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            // Branch Tag
            if (product.branch.isNotBlank()) {
                Surface(
                    color = SecondaryContainerLight,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = product.branch.uppercase(),
                        color = SecondaryLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            // Product Article Title
            Text(
                text = product.article.ifBlank { "Producto" },
                color = OnSurfaceLight,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            // Volume Price Scales Callout
            if (showVolumePrices && product.volumePrices.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                VolumePriceBadge(
                    volumePrices = product.volumePrices,
                    saleWeight = product.saleWeight,
                    isGridMode = false
                )
            }
        }
    }
}

@Composable
private fun FlyerProductGridItem(
    product: Product,
    circleSize: Dp = 66.dp,
    flyerStyle: FlyerStyle = FlyerStyle.STANDARD,
    showVolumePrices: Boolean = true,
    showPromoBadges: Boolean = true,
    primaryBadgeColor: Color = PrimaryLight,
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val titleFontSize =
        if (circleSize >= 95.dp) 13.sp else if (circleSize >= 75.dp) 11.5.sp else 9.5.sp
    val priceFontSize = if (circleSize >= 75.dp) 12.sp else 10.5.sp

    val hasVolumePrice = product.volumePrices.isNotEmpty()
    val hasDiscount = (product.suggestedPrice != null && product.suggestedPrice > product.price)

    val ribbonText = remember(product, flyerStyle) {
        when {
            product.isCombo -> "COMBO"
            hasDiscount -> "% OFF"
            hasVolumePrice -> "OFERTA"
            flyerStyle == FlyerStyle.PROMO_FLASH -> "PROMO"
            else -> null
        }
    }

    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. CLEAN CIRCULAR IMAGE (100% UNBLOCKED!)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = CircleShape,
                color = SurfaceLight,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(circleSize)
                    .border(2.dp, OutlineVariantLight, CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SurfaceContainerLight)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val preloadedBitmap = product.imageUrl?.let { loadedImages[it] }
                    if (preloadedBitmap != null) {
                        Image(
                            bitmap = preloadedBitmap,
                            contentDescription = product.article,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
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
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = primaryBadgeColor.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalOffer,
                                    contentDescription = null,
                                    tint = primaryBadgeColor,
                                    modifier = Modifier.size(circleSize / 2.2f)
                                )
                            }
                        }
                    }
                }
            }

            // Optional Promo Ribbon Overlaid Top-Right of Image
            if (showPromoBadges && ribbonText != null) {
                PromoRibbonBadge(
                    text = ribbonText,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                )
            }
        }

        Spacer(Modifier.height(3.dp))

        // 2. COMBINED PRICE & BRAND BADGE (ULTRA-COMPACT ONE-LINE BADGE BELOW IMAGE)
        Surface(
            color = primaryBadgeColor,
            shape = RoundedCornerShape(7.dp),
            shadowElevation = 2.dp
        ) {
            val formattedPrice = formatPrice(product.price)
            val badgeText = if (product.branch.isNotBlank()) {
                "$formattedPrice • ${product.branch.uppercase()}"
            } else {
                formattedPrice
            }
            Text(
                text = badgeText,
                color = OnPrimaryLight,
                fontSize = priceFontSize,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Spacer(Modifier.height(2.dp))

        // 3. PRODUCT TITLE WITH FIXED HEIGHT FOR UNIFORM ALIGNMENT
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (circleSize >= 95.dp) 34.dp else if (circleSize >= 75.dp) 28.dp else 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = product.article.ifBlank { "Producto" },
                color = OnSurfaceLight,
                fontSize = titleFontSize,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                lineHeight = if (circleSize >= 75.dp) 13.sp else 11.sp
            )
        }

        // Volume price callout badges (Calculated Total in Pesos & Multiple Scales Support)
        if (showVolumePrices && product.volumePrices.isNotEmpty()) {
            Spacer(Modifier.height(3.dp))
            VolumePriceBadge(
                volumePrices = product.volumePrices,
                saleWeight = product.saleWeight,
                isGridMode = true
            )
        }
    }
}

@Composable
private fun FlyerProductRowItem(
    product: Product,
    flyerStyle: FlyerStyle = FlyerStyle.STANDARD,
    showVolumePrices: Boolean = true,
    showPromoBadges: Boolean = true,
    primaryBadgeColor: Color = PrimaryLight,
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hasVolumePrice = product.volumePrices.isNotEmpty()
    val hasDiscount = (product.suggestedPrice != null && product.suggestedPrice > product.price)

    val ribbonText = remember(product, flyerStyle) {
        when {
            product.isCombo -> "COMBO"
            hasDiscount -> "% OFF"
            hasVolumePrice -> "OFERTA"
            flyerStyle == FlyerStyle.PROMO_FLASH -> "PROMO"
            else -> null
        }
    }

    val imageSize = if (isCompact) 50.dp else 62.dp
    val titleFontSize = if (isCompact) 12.5.sp else 14.sp
    val priceFontSize = if (isCompact) 12.5.sp else 14.sp
    val cardPaddingVertical = if (isCompact) 4.dp else 8.dp
    val cardPaddingHorizontal = if (isCompact) 8.dp else 10.dp

    Surface(
        color = SurfaceLight,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, OutlineVariantLight, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = cardPaddingHorizontal, vertical = cardPaddingVertical),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle Image without overlapping badge
            Surface(
                shape = CircleShape,
                color = SurfaceContainerLight,
                modifier = Modifier
                    .size(imageSize)
                    .border(1.5.dp, OutlineVariantLight, CircleShape)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                ) {
                    val preloadedBitmap = product.imageUrl?.let { loadedImages[it] }
                    if (preloadedBitmap != null) {
                        Image(
                            bitmap = preloadedBitmap,
                            contentDescription = product.article,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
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
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = primaryBadgeColor.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalOffer,
                                    contentDescription = null,
                                    tint = primaryBadgeColor,
                                    modifier = Modifier.size(if (isCompact) 20.dp else 26.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(if (isCompact) 8.dp else 12.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Header line with Branch Name + Promo Badge clean side-by-side
                val hasHeaderRow =
                    product.branch.isNotBlank() || (showPromoBadges && ribbonText != null)
                if (hasHeaderRow) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (product.branch.isNotBlank()) {
                            Text(
                                text = product.branch.uppercase(),
                                color = SecondaryLight,
                                fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (showPromoBadges && ribbonText != null) {
                            if (product.branch.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                            }
                            PromoRibbonBadge(text = ribbonText)
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                }

                Text(
                    text = product.article.ifBlank { "Producto" },
                    color = OnSurfaceLight,
                    fontSize = titleFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = if (isCompact) 14.sp else 16.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (showVolumePrices && product.volumePrices.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    VolumePriceBadge(
                        volumePrices = product.volumePrices,
                        saleWeight = product.saleWeight,
                        isGridMode = false
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                color = primaryBadgeColor,
                shape = RoundedCornerShape(9.dp),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = formatPrice(product.price),
                    color = OnPrimaryLight,
                    fontSize = priceFontSize,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(
                        horizontal = if (isCompact) 8.dp else 10.dp,
                        vertical = if (isCompact) 3.5.dp else 5.dp
                    )
                )
            }
        }
    }
}

private data class FormattedVolumeScale(
    val qtyNum: Double,
    val qtyLabel: String,
    val unitPriceFormatted: String,
    val totalPriceFormatted: String,
    val compactDisplay: String,
    val detailedDisplay: String
)

private fun formatVolumeScale(scale: VolumePrice, saleWeight: Boolean): FormattedVolumeScale? {
    val cleanQty = scale.fromQuantity.trim().replace(',', '.')
    // Extract numbers from quantity (supports "0.25", "3", "30u", "1 maple", etc.)
    val qtyNum = cleanQty.toDoubleOrNull()
        ?: cleanQty.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
        ?: return null

    val cleanPrice = scale.specialPrice.trim().replace(',', '.')
    val unitPriceNum = cleanPrice.toDoubleOrNull()
        ?: cleanPrice.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
        ?: return null

    if (qtyNum <= 0.0 || unitPriceNum <= 0.0) return null

    // In weighted products (saleWeight == true), qtyNum is in kg (e.g. 0.25 kg = 250g)
    // and unitPriceNum is the cost per 100g (e.g. $1800 per 100g).
    // Since 1 kg = 10 x 100g, total amount in pesos = (qtyNum * 10) * unitPriceNum.
    val totalPriceNum = if (saleWeight) (qtyNum * 10) * unitPriceNum else qtyNum * unitPriceNum
    val roundedTotal = totalPriceNum.roundToInt()
    val pricePerKg = if (saleWeight) (unitPriceNum * 10).roundToInt() else unitPriceNum.roundToInt()

    val formattedUnit = formatPrice(pricePerKg.toFloat())
    val formattedTotal = formatPrice(roundedTotal.toFloat())

    return if (saleWeight) {
        val qtyLabel = if (qtyNum < 1.0) {
            val grams = (qtyNum * 1000).roundToInt()
            "${grams}g"
        } else if (qtyNum % 1.0 == 0.0) {
            "${qtyNum.toInt()}kg"
        } else {
            "${"%.2f".format(qtyNum).replace('.', ',')}kg"
        }

        FormattedVolumeScale(
            qtyNum = qtyNum,
            qtyLabel = qtyLabel,
            unitPriceFormatted = "$formattedUnit/kg",
            totalPriceFormatted = formattedTotal,
            compactDisplay = "$qtyLabel x $formattedTotal",
            detailedDisplay = "$qtyLabel x $formattedTotal ($formattedUnit/kg)"
        )
    } else {
        val qtyInt = qtyNum.toInt()
        val qtyLabel = if (qtyNum % 1.0 == 0.0) "${qtyInt}u" else "${cleanQty}u"

        FormattedVolumeScale(
            qtyNum = qtyNum,
            qtyLabel = qtyLabel,
            unitPriceFormatted = "$formattedUnit c/u",
            totalPriceFormatted = formattedTotal,
            compactDisplay = "$qtyLabel x $formattedTotal",
            detailedDisplay = "$qtyLabel x $formattedTotal ($formattedUnit c/u)"
        )
    }
}

@Composable
private fun VolumePriceBadge(
    volumePrices: List<VolumePrice>,
    saleWeight: Boolean,
    isGridMode: Boolean,
    modifier: Modifier = Modifier
) {
    val formattedScales = remember(volumePrices, saleWeight) {
        volumePrices.mapNotNull { formatVolumeScale(it, saleWeight) }
            .sortedBy { it.qtyNum }
    }

    if (formattedScales.isEmpty()) return

    if (isGridMode) {
        // Grid mode (3 columns): Stack up to 3 scales vertically
        val scalesToShow = formattedScales.take(3)
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            scalesToShow.forEach { scale ->
                Surface(
                    color = Color(0xFFFFF8E1), // Light Warm Amber
                    shape = RoundedCornerShape(5.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB300))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(8.dp)
                        )
                        Spacer(Modifier.width(2.5.dp))
                        Text(
                            text = scale.compactDisplay,
                            color = Color(0xFF4E342E),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    } else {
        // List mode / Hero mode: Left-aligned rows of 2 chips
        val scalesToShow = formattedScales.take(4)
        val scaleRows = scalesToShow.chunked(2)

        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            scaleRows.forEach { rowScales ->
                Row(
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowScales.forEachIndexed { index, scale ->
                        if (index > 0) Spacer(Modifier.width(4.dp))
                        Surface(
                            color = Color(0xFFFFF8E1),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Color(0xFFFFB300)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalOffer,
                                    contentDescription = null,
                                    tint = Color(0xFFE65100),
                                    modifier = Modifier.size(8.5.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = scale.compactDisplay,
                                    color = Color(0xFF4E342E),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoRibbonBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFFFD600), // High Energy Yellow
        shape = RoundedCornerShape(6.dp),
        shadowElevation = 1.5.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE65100)),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = Color(0xFFBF360C),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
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

private fun formatPrice(price: Float): String {
    val rounded = price.roundToInt()
    return "$$rounded"
}
