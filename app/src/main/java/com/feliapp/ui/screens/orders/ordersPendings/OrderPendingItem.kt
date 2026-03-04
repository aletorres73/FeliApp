package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.R
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderPayStatusText
import com.feliapp.domain.model.order.OrderStatus
import com.feliapp.domain.model.order.toFormattedDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderPendingItem(
    order: OrderModel,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(2.dp),
    ) {
        val rest = order.total - order.payed
        val restColor = if (rest == 0f) Color(0xFF148C14) else Color(0xFFC55B5B)

        val label: OrderPayStatusText = when (order.payStatus) {
            OrderPayStatus.PENDING -> OrderPayStatusText.PayPending
            OrderPayStatus.PAID -> OrderPayStatusText.Paid
        }

        val containerColor = when (label) {
            OrderPayStatusText.PayPending -> MaterialTheme.colorScheme.tertiaryContainer
            OrderPayStatusText.Paid -> MaterialTheme.colorScheme.surface
        }
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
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

                AssistChip(
                    onClick = onClick,
                    label = { Text(label.text, style = MaterialTheme.typography.labelMedium) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = containerColor)
                )
            }
            TextInfoRow(
                value = order.client ?: stringResource(R.string.FinalClient),
                text = "Cliente",
            )
            Divider()

            TextInfoRow(text = "Total:", value = "$${order.total}")
            TextInfoRow(text = "Pagado:", value = "$${order.payed}")

            TextInfoRow(
                text = "Pendiente:",
                value = "$$rest", color = restColor
            )
        }
    }
}

@Composable
fun TextInfoRow(
    text: String,
    value: String,
    color: Color = Color.Black,
    textStyle: TextStyle = MaterialTheme.typography.titleSmall,
    valueStyle: TextStyle = MaterialTheme.typography.bodyMedium
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = textStyle,
        )
        Text(
            text = value,
            style = valueStyle,
            color = color
        )
    }
}

@Preview
@Composable
fun OrderPendingScreenPreview() {
    val order = OrderModel(
        id = 1,
        total = 100f,
        payed = 50f,
        createdAt = System.currentTimeMillis(),
        confirmedAt = System.currentTimeMillis(),
        cancelledAt = System.currentTimeMillis(),
        items = emptyList(),
        payStatus = OrderPayStatus.PAID,
        status = OrderStatus.CONFIRMED,
    )
    OrderPendingItem(order) {}
}

