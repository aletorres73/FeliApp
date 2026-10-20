package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderStatus

@Composable
fun OrderDetailBottomSheet(
    order: OrderModel,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {

        Text(
            text = "Orden #${order.id}",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(12.dp))

        // CONTENIDO SCROLLEABLE
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false), // clave para que no rompa el layout
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            if (order.items.isEmpty()) {
                item {
                    Text(
                        "Sin productos",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(order.items) { item ->
                    OrderItemRow(item)
                }
            }

            // COMMENTS
            order.comments?.let {
                if (!it.isEmpty())
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "Comentarios",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        order.pricing?.let { pricing ->
            Text(
                "Subtotal: $${"%.2f".format(pricing.grossSubtotal)}",
                style = MaterialTheme.typography.bodySmall
            )
            if (pricing.volumeDiscount > 0.0) Text(
                "Descuento por volumen: -$${"%.2f".format(pricing.volumeDiscount)}",
                style = MaterialTheme.typography.bodySmall
            )
            if (pricing.promotionDiscount > 0.0) Text(
                "Promociones: -$${"%.2f".format(pricing.promotionDiscount)}",
                style = MaterialTheme.typography.bodySmall
            )
            if (pricing.manualDiscount > 0.0) Text(
                "Descuento manual: -$${"%.2f".format(pricing.manualDiscount)}",
                style = MaterialTheme.typography.bodySmall
            )
            order.appliedPromotions.orEmpty().forEach { promotion ->
                Text(
                    "${promotion.name}: -$${"%.2f".format(promotion.discount)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // FOOTER (clave: siempre visible)
        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Total",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "$${"%.2f".format(order.total)}",
                style = MaterialTheme.typography.titleLarge
            )
        }

        Spacer(modifier = Modifier.height(45.dp))
    }
}


@Composable
fun OrderItemRow(item: OrderItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                item.article,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "$${"%.2f".format(item.subtotal)}",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Text(
            text = "${item.branch} - ${item.quantity} x $${"%.2f".format(item.unitPrice)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (item.originalPrice != null && item.originalPrice != item.unitPrice) {
            Text(
                "Precio original: $${"%.2f".format(item.originalPrice)}",
                style = MaterialTheme.typography.labelSmall
            )
        }
        item.promotionName?.let {
            Text(
                "Promocion: $it",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}


@Preview(backgroundColor = 0xFFFFFFFF, showBackground = true)
@Composable
fun OrderDetailBottomSheetPreview() {
    val order = OrderModel(
        id = 100,
        status = OrderStatus.CONFIRMED,
        payStatus = OrderPayStatus.PENDING,
        items = listOf(
            OrderItem(
                productId = "123",
                branch = "Coca Cola",
                article = "Botella 2.25l",
                quantity = 2f,
                unitPrice = 10.0,
                subtotal = 20.0,
            )
        ),
        total = 4800.0,
        payed = 4500.0,
        createdAt = 7711154757,
        confirmedAt = 7771115457856,
        cancelledAt = 0,
        client = null,
        comments = null,
        customerPayment = 4500.0
    )
    OrderDetailBottomSheet(order)
}