package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.entities.OrderPayStatus
import com.feliapp.domain.model.OrderModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderPendingItem(
    order: OrderModel,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        onClick = onClick
    ) {
        val containerColor = when (order.payStatus) {
            OrderPayStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
            OrderPayStatus.PAID -> MaterialTheme.colorScheme.surface
        }

        val label = when (order.payStatus) {
            OrderPayStatus.PENDING -> "Pendiente de pago"
            OrderPayStatus.PAID -> "Pagado"
        }

        val rest = order.total - order.payed
        val restColor = if (rest == 0f) Color(0xFF148C14) else Color(0xFFC55B5B)

        Box(Modifier.fillMaxSize()) {
            AssistChip(
                modifier = Modifier.align(Alignment.TopEnd),
                onClick = {},
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                colors = AssistChipDefaults.assistChipColors(containerColor = containerColor)
            )

            Column(
                Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Orden #${order.id}",
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = "Total: $${order.total}",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Pagado: $${order.payed}",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Saldo: $${rest}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = restColor
                )
            }
        }
    }
}
