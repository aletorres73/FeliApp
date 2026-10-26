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
import com.feliapp.ui.theme.BackgroundLight
import com.feliapp.ui.theme.OnPrimaryLight
import com.feliapp.ui.theme.OnSecondaryLight
import com.feliapp.ui.theme.OnSurfaceLight
import com.feliapp.ui.theme.OnSurfaceVariantLight
import com.feliapp.ui.theme.OutlineVariantLight
import com.feliapp.ui.theme.PrimaryLight
import com.feliapp.ui.theme.SecondaryContainerLight
import com.feliapp.ui.theme.SecondaryLight
import com.feliapp.ui.theme.SurfaceContainerLight
import com.feliapp.ui.theme.SurfaceLight

enum class FlyerLayoutMode {
    LIST, // Filas (1 columna)
    GRID  // Cuadrícula (3 columnas - estilo catálogo tradicional)
}

@Composable
fun FlyerStoryTemplate(
    title: String,
    subtitle: String,
    products: List<Product>,
    layoutMode: FlyerLayoutMode = FlyerLayoutMode.GRID,
    pageIndex: Int = 1,
    totalPages: Int = 1,
    storeName: String = "LO DE FELI",
    headerTagline: String = "¡OFERTAS DEL DÍA!",
    footerContactText: String = "¡Hacé tu pedido por WhatsApp! • Consultá envíos",
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val appIconBitmap = rememberAppIconBitmap()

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
                    .height(130.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                // Background Banner in Primary Burgundy Gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(95.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    PrimaryLight,
                                    Color(0xFF9E1B1B),
                                    Color(0xFF7A1414)
                                )
                            )
                        )
                ) {
                    // Header Accents: Store Badge & Tagline
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            color = SecondaryLight,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = SecondaryContainerLight,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = storeName.ifBlank { "LO DE FELI" }.uppercase(),
                                    color = OnSecondaryLight,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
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
                        .size(68.dp)
                        .align(Alignment.BottomCenter)
                        .border(3.dp, SurfaceLight, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SurfaceLight)
                            .padding(3.dp),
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
                                tint = PrimaryLight,
                                modifier = Modifier.size(36.dp)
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
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = title.ifBlank { "¡SÚPER OFERTAS!" },
                    color = PrimaryLight,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    lineHeight = 25.sp
                )

                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = OnSurfaceVariantLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // PRODUCTS DISPLAY CONTAINER (Grid or List)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (layoutMode == FlyerLayoutMode.GRID) {
                    // 3-COLUMN GRID (Matching reference image)
                    val rows = products.chunked(3)
                    val circleSize = when (rows.size) {
                        1 -> 110.dp
                        2 -> 94.dp
                        else -> 80.dp
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(
                            if (rows.size == 1) 20.dp else 10.dp,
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
                    // 1-COLUMN LIST MODE
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        products.forEach { product ->
                            FlyerProductRowItem(
                                product = product,
                                loadedImages = loadedImages
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // FOOTER & WATERMARK SECTION
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Call-To-Action Contact Bar
                Surface(
                    color = PrimaryLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val pageText = if (totalPages > 1) "  •  Pág $pageIndex de $totalPages" else ""
                    val contactText =
                        footerContactText.ifBlank { "¡Hacé tu pedido por WhatsApp! • Consultá envíos" }
                    Text(
                        text = "$contactText$pageText",
                        color = OnPrimaryLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 12.dp)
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
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "FeliApp",
                            color = SecondaryContainerLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlyerProductGridItem(
    product: Product,
    circleSize: Dp = 80.dp,
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val titleFontSize = if (circleSize >= 100.dp) 12.5.sp else 11.sp
    val branchFontSize = if (circleSize >= 100.dp) 10.sp else 9.5.sp
    val priceFontSize = if (circleSize >= 100.dp) 12.5.sp else 11.sp

    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // CIRCULAR IMAGE WITH OVERLAPPING PRICE BADGE
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Circular Product Frame in Warm Surface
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
                            .padding(6.dp), // Inner padding so image fits completely inside without touching edges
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
                                contentScale = ContentScale.Fit, // ContentScale.Fit keeps entire product visible and centered
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = SecondaryLight,
                                modifier = Modifier.size(circleSize / 2.2f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
            }

            // Price Badge Overlaid at Bottom Center of Circle in Primary Burgundy
            Surface(
                color = PrimaryLight,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-2).dp)
            ) {
                val formattedPrice = formatPrice(product.price)
                Text(
                    text = formattedPrice,
                    color = OnPrimaryLight,
                    fontSize = priceFontSize,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // PRODUCT TITLE BELOW PRICE BADGE
        Text(
            text = product.article.ifBlank { "Producto" },
            color = OnSurfaceLight,
            fontSize = titleFontSize,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )

        if (product.branch.isNotBlank()) {
            Text(
                text = product.branch.lowercase().replaceFirstChar { it.uppercase() },
                color = SecondaryLight,
                fontSize = branchFontSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FlyerProductRowItem(
    product: Product,
    loadedImages: Map<String, ImageBitmap> = emptyMap(),
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceLight,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, OutlineVariantLight, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle Image
            Surface(
                shape = CircleShape,
                color = SurfaceContainerLight,
                modifier = Modifier
                    .size(60.dp)
                    .border(1.5.dp, OutlineVariantLight, CircleShape)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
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
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = SecondaryLight,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (product.branch.isNotBlank()) {
                    Text(
                        text = product.branch.uppercase(),
                        color = SecondaryLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = product.article.ifBlank { "Producto" },
                    color = OnSurfaceLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                color = PrimaryLight,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = formatPrice(product.price),
                    color = OnPrimaryLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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

private fun formatPrice(price: Float): String {
    return if (price % 1f == 0f) {
        "$${price.toInt()}"
    } else {
        val priceStr = "%.2f".format(price).replace('.', ',')
        "$$priceStr"
    }
}
