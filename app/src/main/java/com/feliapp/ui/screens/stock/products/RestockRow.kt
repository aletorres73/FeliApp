package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.RotationSettings
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.UrgencyLevel
import com.feliapp.domain.model.product.dailyProfitImpact
import com.feliapp.domain.model.product.daysOfStockCoverage
import com.feliapp.domain.model.product.salesMarginPercent
import com.feliapp.domain.model.product.salesPerDay
import com.feliapp.domain.model.product.urgencyLevel

@Composable
fun RestockRow(
    p: Product,
    level: StockLevel,
    onGoToProduct: (Product) -> Unit,
    rotationSettings: RotationSettings = RotationSettings(),
    recentSales: Float? = null
) {
    val levelColor = when (level) {
        StockLevel.CRITICAL -> MaterialTheme.colorScheme.error
        StockLevel.LOW -> Color(0xFFFFB300)
        else -> MaterialTheme.colorScheme.onSurface
    }

    val urgency = p.urgencyLevel(settings = rotationSettings, recentSales = recentSales)
    val (urgencyBg, urgencyFg, urgencyText) = when (urgency) {
        UrgencyLevel.HIGH -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "Alta Rotación"
        )

        UrgencyLevel.MEDIUM -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Demanda Media"
        )

        UrgencyLevel.LOW -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Baja Rotación"
        )
    }

    val dailySales = p.salesPerDay(settings = rotationSettings, recentSales = recentSales)
    val dailyProfit = p.dailyProfitImpact(settings = rotationSettings, recentSales = recentSales)
    val daysCoverage = p.daysOfStockCoverage(settings = rotationSettings, recentSales = recentSales)
    val salesMargin = p.salesMarginPercent()
    val unitLabel = if (p.saleWeight) "kg" else "u"

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onGoToProduct(p) }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        p.article,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = urgencyBg,
                        contentColor = urgencyFg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = urgencyText,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (p.branch.isNotBlank()) {
                    Text(
                        p.branch,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val coverageText = if (daysCoverage != null && daysCoverage > 0f) {
                    "  ·  ~${"%.1f".format(daysCoverage)} días de stock"
                } else ""
                val inventoryText =
                    (if (p.saleWeight) "Peso: ${p.weight} kg" else "Stock: ${p.stock}") + coverageText

                Text(
                    inventoryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (dailySales > 0.05f) {
                    Spacer(Modifier.height(4.dp))
                    val profitText =
                        if (dailyProfit >= 1f) "  ·  +$${"%.0f".format(dailyProfit)}/día" else ""
                    val marginText =
                        if (salesMargin > 0f) "  ·  ${"%.0f".format(salesMargin)}% margen" else ""
                    Text(
                        "Ventas: ~${"%.1f".format(dailySales)} $unitLabel/día$profitText$marginText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(levelColor, CircleShape)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when (level) {
                        StockLevel.CRITICAL -> "Sin stock"
                        StockLevel.LOW -> "Bajo stock"
                        else -> "Disponible"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = levelColor
                )
            }
        }
    }
}
