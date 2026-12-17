package com.feliapp.ui.screens.orders.orderDraft

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderItem

@Composable
fun OrderItemRowDesign(item: OrderItem) {
    Card(
        shape = RectangleShape
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            val style = MaterialTheme.typography.labelLarge
            Column(
                modifier = Modifier.weight(0.45f)
            ) {
                Text(
                    item.branch,
                    style = MaterialTheme.typography.labelSmall
                )

                Text(
                    item.article,
                    style = style
                )
                if (item.originalPrice != null && item.originalPrice != item.unitPrice) {
                    Text(
                        "Original: $${"%.2f".format(item.originalPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                "${item.quantity}",
                modifier = Modifier.weight(0.15f),
                style = style
            )

            Text(
                "$${item.unitPrice}",
                fontWeight = FontWeight
                    .SemiBold,
                modifier = Modifier.weight(0.2f),
                style = style
            )

            Column(modifier = Modifier.weight(0.2f), horizontalAlignment = Alignment.End) {
                Text(
                    "$${"%.2f".format(item.subtotal)}",
                    fontWeight = FontWeight.SemiBold,
                    style = style
                )
                val savings =
                    (item.pricing?.volumeDiscount ?: 0.0) +
                            (item.pricing?.promotionDiscount ?: 0.0) +
                            (item.pricing?.customerDiscount ?: item.customerDiscount ?: 0.0)
                if (savings > 0.0) {
                    Text(
                        "-$${"%.2f".format(savings)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun OrderItemRowDesignPreview() {
    OrderItemRowDesign(
        OrderItem(
            productId = 77000145.toString(),
            barcode = 77000145.toString(),
            branch = "Coca Cola",
            article = "Botella 3L",
            unitPrice = 5200.0,
            quantity = 1f,
            subtotal = 5200.0
        )
    )
}

