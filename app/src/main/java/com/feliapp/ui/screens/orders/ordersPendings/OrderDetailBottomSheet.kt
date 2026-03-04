package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.order.OrderModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailBottomSheet(
    order: OrderModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {

            Text(
                modifier = Modifier.align(Alignment.End),
                text = "Orden #${order.id}",
                style = MaterialTheme.typography.titleMedium
            )
            Divider()

            Spacer(modifier = Modifier.height(16.dp))

            if (order.items.isEmpty()) {
                Text("Sin productos")
            } else {
                order.items.forEach { item ->
                    OrderItemRow(item)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Total: $${"%.2f".format(order.total)}",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun OrderItemRow(item: OrderItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(item.article)
            Text(
                text = "${item.quantity} x $${"%.2f".format(item.unitPrice)}",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Text(
            text = "$${"%.2f".format(item.subtotal)}"
        )
    }
}