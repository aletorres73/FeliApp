package com.feliapp.ui.screens.orders.orderDraft

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderItem

@Composable
fun OrderItemRowDesign(item: OrderItem) {
    Card {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val style = MaterialTheme.typography.labelLarge
            Text(
                item.article,
                modifier = Modifier.weight(0.4f),
                style = style
            )

            Text(
                "${item.quantity}",
                modifier = Modifier.weight(0.2f),
                style = style
            )

            Text(
                "$${item.unitPrice}",
                fontWeight = FontWeight
                    .SemiBold,
                modifier = Modifier.weight(0.2f),
                style = style
            )

            Text(
                "$${"%.2f".format(item.subtotal)}",
                fontWeight = FontWeight
                    .SemiBold,
                modifier = Modifier.weight(0.2f),
                style = style
            )
        }
    }
}
