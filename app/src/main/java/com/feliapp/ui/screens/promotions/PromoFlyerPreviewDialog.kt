package com.feliapp.ui.screens.promotions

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
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.ui.screens.flyers.FlyerExporter
import kotlinx.coroutines.launch

private const val PREFS_NAME = "feli_app_prefs"
private const val KEY_PROMO_STORE_NAME = "promo_flyer_store_name"
private const val KEY_PROMO_HEADER_TAGLINE = "promo_flyer_header_tagline"
private const val KEY_PROMO_FOOTER_CONTACT = "promo_flyer_footer_contact"
private const val KEY_PROMO_ASPECT_RATIO = "promo_flyer_aspect_ratio"
private const val KEY_PROMO_FLYER_STYLE = "promo_flyer_style"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromoFlyerPreviewDialog(
    promotion: Promotion,
    allProducts: List<Product>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    val coroutineScope = rememberCoroutineScope()

    var storeNameInput by remember(promotion) {
        mutableStateOf(prefs.getString(KEY_PROMO_STORE_NAME, "LO DE FELI") ?: "LO DE FELI")
    }
    var headerTaglineInput by remember(promotion) {
        mutableStateOf(
            prefs.getString(KEY_PROMO_HEADER_TAGLINE, "¡SUPER COMBO!") ?: "¡SUPER COMBO!"
        )
    }
    var titleInput by remember(promotion) {
        mutableStateOf(promotion.name)
    }
    var subtitleInput by remember(promotion) {
        mutableStateOf(promotion.description)
    }
    var footerContactInput by remember(promotion) {
        mutableStateOf(
            prefs.getString(
                KEY_PROMO_FOOTER_CONTACT,
                "¡Hacé tu pedido por WhatsApp! • Consultá envíos"
            ) ?: "¡Hacé tu pedido por WhatsApp! • Consultá envíos"
        )
    }

    var aspectRatio by remember(promotion) {
        val savedName = prefs.getString(KEY_PROMO_ASPECT_RATIO, PromoFlyerAspect.STORY_9_16.name)
        val mode = try {
            PromoFlyerAspect.valueOf(savedName ?: PromoFlyerAspect.STORY_9_16.name)
        } catch (e: Exception) {
            PromoFlyerAspect.STORY_9_16
        }
        mutableStateOf(mode)
    }

    var flyerStyle by remember(promotion) {
        val savedStyleName =
            prefs.getString(KEY_PROMO_FLYER_STYLE, PromoFlyerStyle.MODERN_EDITORIAL.name)
        val style = try {
            PromoFlyerStyle.valueOf(savedStyleName ?: PromoFlyerStyle.MODERN_EDITORIAL.name)
        } catch (e: Exception) {
            PromoFlyerStyle.MODERN_EDITORIAL
        }
        mutableStateOf(style)
    }

    // Resolve products included in promotion for image preloading
    val promotionProducts = remember(promotion, allProducts) {
        val calc = calculatePromotionDetails(promotion, allProducts)
        calc.itemsWithQty.map { it.first }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Diseñar Flyer de Oferta") },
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
                // Aspect Ratio Selector
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Formato de Publicación:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PromoFlyerAspect.entries.forEach { aspect ->
                            FilterChip(
                                selected = aspectRatio == aspect,
                                onClick = {
                                    aspectRatio = aspect
                                    prefs.edit { putString(KEY_PROMO_ASPECT_RATIO, aspect.name) }
                                },
                                label = {
                                    Text(
                                        text = aspect.displayName,
                                        fontWeight = if (aspectRatio == aspect) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Flyer Style Selection
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Estilo de Diseño:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PromoFlyerStyle.entries.forEach { style ->
                            FilterChip(
                                selected = flyerStyle == style,
                                onClick = {
                                    flyerStyle = style
                                    prefs.edit { putString(KEY_PROMO_FLYER_STYLE, style.name) }
                                },
                                label = {
                                    Text(
                                        text = style.displayName,
                                        fontWeight = if (flyerStyle == style) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            )
                        }
                    }
                }

                // Text Customization Inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        modifier = Modifier.weight(1f),
                        value = storeNameInput,
                        onValueChange = {
                            storeNameInput = it
                            prefs.edit { putString(KEY_PROMO_STORE_NAME, it) }
                        },
                        label = { Text("Nombre Tienda") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    OutlinedTextField(
                        modifier = Modifier.weight(1f),
                        value = headerTaglineInput,
                        onValueChange = {
                            headerTaglineInput = it
                            prefs.edit { putString(KEY_PROMO_HEADER_TAGLINE, it) }
                        },
                        label = { Text("Etiqueta Gancho") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )
                }

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Título de la Promoción") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = subtitleInput,
                    onValueChange = { subtitleInput = it },
                    label = { Text("Subtítulo / Descripción") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = footerContactInput,
                    onValueChange = {
                        footerContactInput = it
                        prefs.edit { putString(KEY_PROMO_FOOTER_CONTACT, it) }
                    },
                    label = { Text("Pie de Página / Contacto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )

                // LIVE PREVIEW CONTAINER
                Text(
                    text = "Vista Previa en Tiempo Real:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )

                Surface(
                    shape = MaterialTheme.shapes.large,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.96f)
                        .aspectRatio(
                            if (aspectRatio == PromoFlyerAspect.STORY_9_16) 9f / 16f else 1f
                        )
                        .clip(MaterialTheme.shapes.large)
                ) {
                    val currentDensity = LocalDensity.current.density
                    CompositionLocalProvider(
                        LocalDensity provides Density(density = currentDensity, fontScale = 1f)
                    ) {
                        PromoFlyerTemplate(
                            promotion = promotion,
                            allProducts = allProducts,
                            headerTagline = headerTaglineInput,
                            title = titleInput,
                            subtitle = subtitleInput,
                            storeName = storeNameInput,
                            footerContactText = footerContactInput,
                            aspectRatio = aspectRatio,
                            flyerStyle = flyerStyle
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Action Buttons: Save to Gallery & Share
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
                                        promotionProducts
                                    )
                                    val bitmap = FlyerExporter.generateFlyerBitmap(
                                        context = context,
                                        widthPx = aspectRatio.widthPx,
                                        heightPx = aspectRatio.heightPx
                                    ) {
                                        PromoFlyerTemplate(
                                            promotion = promotion,
                                            allProducts = allProducts,
                                            headerTagline = headerTaglineInput,
                                            title = titleInput,
                                            subtitle = subtitleInput,
                                            storeName = storeNameInput,
                                            footerContactText = footerContactInput,
                                            aspectRatio = aspectRatio,
                                            flyerStyle = flyerStyle,
                                            loadedImages = loadedImages
                                        )
                                    }
                                    val ok = FlyerExporter.saveToGallery(
                                        context = context,
                                        bitmap = bitmap
                                    )
                                    if (ok) {
                                        Toast.makeText(
                                            context,
                                            "¡Flyer guardado en Galería (FeliApp/Flyers)!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Error al guardar flyer en galería",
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
                        Text("Guardar")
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
                                        promotionProducts
                                    )
                                    val bitmap = FlyerExporter.generateFlyerBitmap(
                                        context = context,
                                        widthPx = aspectRatio.widthPx,
                                        heightPx = aspectRatio.heightPx
                                    ) {
                                        PromoFlyerTemplate(
                                            promotion = promotion,
                                            allProducts = allProducts,
                                            headerTagline = headerTaglineInput,
                                            title = titleInput,
                                            subtitle = subtitleInput,
                                            storeName = storeNameInput,
                                            footerContactText = footerContactInput,
                                            aspectRatio = aspectRatio,
                                            flyerStyle = flyerStyle,
                                            loadedImages = loadedImages
                                        )
                                    }
                                    FlyerExporter.shareFlyer(
                                        context,
                                        bitmap,
                                        "Compartir Flyer de Oferta"
                                    )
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
