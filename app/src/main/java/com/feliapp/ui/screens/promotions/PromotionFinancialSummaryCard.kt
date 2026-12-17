package com.feliapp.ui.screens.promotions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.services.PromotionFinancialsCalculator
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PromotionFinancialSummaryCard(
    promotion: Promotion,
    products: List<Product>,
    onAdjustMinMargin: ((Double) -> Unit)? = null
) {
    val financials = remember(promotion, products) {
        PromotionFinancialsCalculator.calculate(promotion, products)
    }
    val hasProducts = promotion.productIds.isNotEmpty() ||
            (promotion.type == "COMBO" && promotion.comboMode == "ONE_PER_GROUP" &&
                    promotion.comboGroups.any { it.productIds.isNotEmpty() })

    val ars = remember {
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR")).apply {
            maximumFractionDigits = 2
        }
    }

    if (!hasProducts) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Agregá al menos un producto para ver costo, precio normal y margen en vivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(10.dp)
            )
        }
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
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
                Text(
                    text = if (financials.isEstimate) "Resumen en vivo (estimado)" else "Resumen financiero en vivo",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (financials.savingsPercent > 0) {
                    Text(
                        text = "-${financials.savingsPercent}% (${ars.format(financials.savingsAmount)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricTile(
                    label = "Precio normal",
                    value = ars.format(financials.regularTotal),
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricTile(
                    label = "Costo total",
                    value = ars.format(financials.costTotal),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricTile(
                    label = "Precio promo",
                    value = ars.format(financials.proposedTotal),
                    modifier = Modifier.weight(1f),
                    highlight = true
                )
                val marginText = financials.resultingMarginPercent?.let { "$it%" } ?: "Sin costo"
                SummaryMetricTile(
                    label = "Margen resultante",
                    value = marginText,
                    modifier = Modifier.weight(1f),
                    isError = financials.isBelowCost,
                    isWarning = !financials.isBelowCost && financials.isBelowMinMargin
                )
            }

            Text(
                text = "Piso por margen mín. (${promotion.minMarginPercent}%): ${
                    ars.format(
                        financials.minAllowedTotal
                    )
                }" +
                        if (financials.isBelowMinMargin) " · En POS cobrará: ${ars.format(financials.effectiveTotal)}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (financials.isBelowCost) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "El precio elegido (${ars.format(financials.proposedTotal)}) está por debajo del costo (${
                            ars.format(
                                financials.costTotal
                            )
                        }).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (financials.isBelowMinMargin) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Por debajo del margen mínimo (${promotion.minMarginPercent}%). En POS se cobrará ${
                                ars.format(
                                    financials.minAllowedTotal
                                )
                            } salvo que ajustes el margen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (onAdjustMinMargin != null) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { onAdjustMinMargin(financials.suggestedMinMarginPercent) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            ) {
                                Text("Ajustar margen mín. a ${financials.suggestedMinMarginPercent}%")
                            }
                        }
                    }
                }
            }

            if (financials.missingCostCount > 0) {
                Text(
                    text = "${financials.missingCostCount} producto(s) sin costo cargado.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    isWarning: Boolean = false,
    isError: Boolean = false
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = when {
                    isError -> MaterialTheme.colorScheme.error
                    isWarning -> MaterialTheme.colorScheme.tertiary
                    highlight -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

val WEIGHT_GRAM_PRESETS = listOf(100, 200, 250, 500, 1000)

fun gramPresetLabel(grams: Int): String = if (grams == 1000) "1 kg" else "${grams}g"

fun Double.toGramsInt(): Int = (this * 1000.0).roundToInt().coerceAtLeast(1)
