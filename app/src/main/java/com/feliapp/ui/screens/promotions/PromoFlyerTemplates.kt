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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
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
    NEON_FLASH("Flash Neón", "Alto contraste con acentos neón para máximo impacto"),
    STANDARD_BURGUNDY("Marca Borgoña", "Diseño borgoña y dorado clásico de la marca"),
    SAVINGS_GREEN("Verde Ahorro", "Enfocado en descuentos y propuesta de ahorro económico")
}

data class PromoCalculationResult(
    val itemsWithQty: List<Pair<Product, Int>>,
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

    val itemsWithQty = if (promotion.comboItems.isNotEmpty()) {
        promotion.comboItems.mapNotNull { comboItem ->
            val product = productMap[comboItem.productId] ?: return@mapNotNull null
            product to comboItem.quantity.coerceAtLeast(1)
        }
    } else if (promotion.comboGroups.isNotEmpty()) {
        promotion.comboGroups.flatMap { group ->
            group.productIds.mapNotNull { id ->
                val product = productMap[id] ?: return@mapNotNull null
                product to group.quantity.coerceAtLeast(1)
            }
        }.distinctBy { it.first.id }
    } else {
        promotion.productIds.mapNotNull { id ->
            val product = productMap[id] ?: return@mapNotNull null
            product to promotion.minQuantity.coerceAtLeast(1)
        }
    }

    val originalTotal = itemsWithQty.sumOf { (product, qty) ->
        (product.price * qty).toDouble()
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
    flyerStyle: PromoFlyerStyle = PromoFlyerStyle.NEON_FLASH,
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val appIconBitmap = rememberAppIconBitmap()
    val calc = remember(promotion, allProducts) {
        calculatePromotionDetails(promotion, allProducts)
    }

    val effectiveTitle = title.ifBlank { promotion.name.ifBlank { "PROMOCIÓN ESPECIAL" } }
    val effectiveSubtitle = subtitle.ifBlank { promotion.description }

    // Theme Color Configuration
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
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough,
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
                if (calc.itemsWithQty.isEmpty()) {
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

                // Watermark: Generado por FeliApp
                Surface(
                    color = if (isDarkTheme) Color(0xFF09090B) else Color(0xFF1E293B),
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

            // Thumbnail Image
            Surface(
                shape = CircleShape,
                color = if (isDarkTheme) Color(0xFF18181B) else Color(0xFFF1F5F9),
                modifier = Modifier
                    .size(if (isSquare) 34.dp else 40.dp)
                    .border(1.dp, cardBorderColor, CircleShape)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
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
                            tint = primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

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
