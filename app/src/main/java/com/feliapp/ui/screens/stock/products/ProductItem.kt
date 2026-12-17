package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.feliapp.domain.model.product.ExpirationState
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.ProductAction
import com.feliapp.domain.model.product.RotationSettings
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.UrgencyLevel
import com.feliapp.domain.model.product.dailyProfitImpact
import com.feliapp.domain.model.product.expirationState
import com.feliapp.domain.model.product.salesMarginPercent
import com.feliapp.domain.model.product.salesPerDay
import com.feliapp.domain.model.product.stockLevel
import com.feliapp.domain.model.product.urgencyLevel
import com.feliapp.ui.theme.StockEmptyColor
import com.feliapp.ui.theme.StockLowColor
import com.feliapp.ui.theme.StockOkColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductItem(
    product: Product,
    onStockClick: (ProductAction) -> Unit,
    modifier: Modifier = Modifier,
    isGroup: Boolean = product.isParent,
    selected: Boolean = false,
    selectionEnabled: Boolean = false,
    onSelectionChange: ((Boolean) -> Unit)? = null,
    canDelete: Boolean = true,
    isExpanded: Boolean = false,
    rotationSettings: RotationSettings = RotationSettings(),
    recentSales: Float? = null
) {
    val level = product.stockLevel(settings = rotationSettings)

    val (stockAccentColor, badgeBg, badgeFg, labelText) = when (level) {
        StockLevel.OK -> Quadruple(
            StockOkColor,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "Disponible"
        )

        StockLevel.LOW -> Quadruple(
            StockLowColor,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Bajo stock"
        )

        StockLevel.CRITICAL -> Quadruple(
            StockEmptyColor,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "Sin stock"
        )
    }

    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = CardDefaults.outlinedCardBorder(enabled = true),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onStockClick(ProductAction.Edit) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left Stock Status Accent Line (5dp)
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(stockAccentColor)
            )

            // Inner Content Column (Padding 12.dp horizontal, 10.dp vertical)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Top Level: Product Identity & Price/Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Column: Name & Metadata
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (onSelectionChange != null && selectionEnabled) {
                                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                                    Checkbox(
                                        checked = selected,
                                        onCheckedChange = onSelectionChange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            if (!product.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = product.imageUrl,
                                    contentDescription = product.article,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = if (product.article.isBlank()) product.branch else product.article,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (product.branch.isNotBlank()) {
                            Text(
                                text = product.branch,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val inventoryText =
                            if (product.saleWeight) "Peso: ${product.weight} kg" else "Stock: ${product.stock} u"
                        val codeSuffix =
                            if (product.id.isNotBlank()) " · Cód: ${product.id}" else ""
                        Text(
                            text = "$inventoryText$codeSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Right Column: Price & Add Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val formattedPrice = if (product.price % 1f == 0f) {
                            "$ ${product.price.toInt()}"
                        } else {
                            "$ ${"%.2f".format(product.price)}"
                        }

                        Text(
                            text = formattedPrice,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )

                        FilledTonalButton(
                            onClick = { onStockClick(ProductAction.AddToOrder) },
                            enabled = product.stock > 0 || product.weight > 0.0,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Agregar al pedido",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Agregar",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                // Section Divider
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                    thickness = 1.dp
                )

                // Commercial Performance Block (Unified metrics: Sales/day, Daily profit, Margin %)
                val dailySales =
                    product.salesPerDay(settings = rotationSettings, recentSales = recentSales)
                val dailyProfit = product.dailyProfitImpact(
                    settings = rotationSettings,
                    recentSales = recentSales
                )
                val salesMargin = product.salesMarginPercent()
                val unitLabel = if (product.saleWeight) "kg" else "u"

                if (dailySales > 0.05f) {
                    val salesText = "~${"%.1f".format(dailySales)} $unitLabel/día"
                    val profitText =
                        if (dailyProfit >= 1f) "  ·  +$${"%.0f".format(dailyProfit)}/día" else ""
                    val marginText =
                        if (salesMargin > 0f) "  ·  ${"%.0f".format(salesMargin)}% margen" else ""

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$salesText$profitText$marginText",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Bottom Level: Status Pills & Secondary Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Status & Classification Pills
                    val expirationState = product.expirationState()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        StatusTag(
                            text = labelText,
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )

                        val urgency = product.urgencyLevel(
                            settings = rotationSettings,
                            recentSales = recentSales
                        )
                        val (urgencyBg, urgencyFg, urgencyText) = when (urgency) {
                            UrgencyLevel.HIGH -> Triple(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer,
                                "Alta rotación"
                            )

                            UrgencyLevel.MEDIUM -> Triple(
                                MaterialTheme.colorScheme.tertiaryContainer,
                                MaterialTheme.colorScheme.onTertiaryContainer,
                                "Demanda media"
                            )

                            UrgencyLevel.LOW -> Triple(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                "Baja rotación"
                            )
                        }
                        StatusTag(
                            text = urgencyText,
                            containerColor = urgencyBg,
                            contentColor = urgencyFg
                        )

                        if (isGroup) StatusTag("Grupo")
                        if (!product.parentId.isNullOrBlank()) StatusTag("Variante")
                        if (product.isEssential) {
                            StatusTag(
                                text = "★ Indispensable",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (product.isCombo) StatusTag("Combo: ${product.comboComponents.size}")

                        when (expirationState) {
                            ExpirationState.EXPIRED -> StatusTag(
                                text = "Vencido",
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )

                            ExpirationState.EXPIRING_SOON -> StatusTag(
                                text = "Vence pronto",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )

                            null -> Unit
                        }

                        if (product.pricingReviewPending) StatusTag(
                            text = "Revisar precio",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )

                        product.expirationDate?.let {
                            StatusTag(
                                text = "Vence: ${
                                    SimpleDateFormat(
                                        "dd/MM/yyyy",
                                        Locale.forLanguageTag("es-AR")
                                    ).format(Date(it))
                                }"
                            )
                        }
                    }

                    // Right: Secondary Actions
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (product.pricingReviewPending) {
                            TextButton(
                                onClick = { onStockClick(ProductAction.Edit) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Revisar",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        TextButton(
                            enabled = true,
                            onClick = {
                                if (canDelete) {
                                    onStockClick(ProductAction.Delete)
                                } else {
                                    onStockClick(ProductAction.ToggleExpand)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (canDelete) "Eliminar" else if (isExpanded) "Contraer" else "Desplegar",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (canDelete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun StatusTag(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
