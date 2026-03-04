package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.entities.OrderPayStatusFlag
import com.feliapp.domain.model.OrderModel
import com.feliapp.domain.model.toFormattedDate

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
        val rest = order.total - order.payed
        val restColor = if (rest == 0f) Color(0xFF148C14) else Color(0xFFC55B5B)

        val label: OrderPayStatusFlag =
            if (rest == 0f) OrderPayStatusFlag.Paid else OrderPayStatusFlag.PayPending

        val containerColor = when (label) {
            OrderPayStatusFlag.PayPending -> MaterialTheme.colorScheme.tertiaryContainer
            OrderPayStatusFlag.Paid -> MaterialTheme.colorScheme.surface
        }
        Box(Modifier.fillMaxSize()) {
            AssistChip(
                modifier = Modifier.align(Alignment.TopEnd),
                onClick = {},
                label = { Text(label.text, style = MaterialTheme.typography.labelMedium) },
                colors = AssistChipDefaults.assistChipColors(containerColor = containerColor)
            )
            //todo agregar clientes al prcoceso de ordenes
            //todo agregar estado de ordenes (confirm / pending)
            Column(
                Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(38.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Orden #${order.id}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = order.createdAt.toFormattedDate(),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(2.dp))
                Divider()

                Text(
                    text = "Total: $${order.total}",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Pagado: $${order.payed}",
                    style = MaterialTheme.typography.bodyMedium
                )

                if (rest > 0) {
                    Text(
                        text = "Saldo: $${rest}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = restColor
                    )
                }
            }
        }
    }
}
