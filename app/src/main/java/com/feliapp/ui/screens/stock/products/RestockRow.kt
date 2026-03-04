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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.StockLevel

@Composable
fun RestockRow(p: Product, level: StockLevel, onGoToProduct: (Product) -> Unit) {
    val color = when (level) {
        StockLevel.CRITICAL -> MaterialTheme.colorScheme.error
        StockLevel.LOW -> Color(0xFFFFB300)
        else -> MaterialTheme.colorScheme.onSurface
    }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onGoToProduct(p) }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(p.article, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                val inventoryText =
                    if (p.saleWeight) "Peso: ${p.weight} kg" else "Stock: ${p.stock}"
                Text(
                    "${p.branch} · $inventoryText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(color, CircleShape)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when (level) {
                        StockLevel.CRITICAL -> "Sin stock"
                        StockLevel.LOW -> "Bajo stock"
                        else -> "Disponnible"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
        }
    }
}
