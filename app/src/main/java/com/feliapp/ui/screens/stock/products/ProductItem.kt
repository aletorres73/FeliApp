package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.domain.entities.ProductAction
import com.feliapp.domain.model.local.Product

@Composable
fun ProductItem(
    product: Product,
    onStockClick: (ProductAction) -> Unit
) {
    ElevatedCard(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onStockClick(ProductAction.Edit) }
    ) {
        Column(Modifier.padding(12.dp)) {

            // ---------- header ----------
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = product.article,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "$${product.price}",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            Spacer(Modifier.height(6.dp))

            // ---------- metadata ----------
            Text(
                text = "${product.branch} · Stock: ${product.stock}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // ---------- barcode (secondary info) ----------
            if (product.barcode.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Cod: ${product.barcode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))

            // ---------- actions ----------
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { onStockClick(ProductAction.Delete) }) {
                    Text("Eliminar")
                }

                FilledTonalButton(
                    onClick = { onStockClick(ProductAction.AddToOrder) }
                ) {
                    Icon(Icons.Default.ShoppingCart, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Agregar")
                }
            }
        }
    }
}

@Preview
@Composable
fun ProductItemPreview() {
    val product = Product(
        id = "1",
        barcode = "123456789",
        branch = "Coca Cola",
        article = "Coca Cola 2.25L",
        cost = 1500f,
        gains = 10f,
        price = 1650f,
        stock = 10,
        active = true,
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis(),
        quantitySold = 10
    )
    ProductItem(product = product) {
    }
}
