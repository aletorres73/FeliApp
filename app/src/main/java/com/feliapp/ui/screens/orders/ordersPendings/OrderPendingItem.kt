package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.R
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderPayStatusText
import com.feliapp.domain.model.order.toFormattedDate
import com.feliapp.ui.theme.PaidStatusColor
import com.feliapp.ui.theme.PendingStatusColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderPendingItem(
    order: OrderModel,
    client: Customer,
    onClickChip: () -> Unit,
    onClickCard: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = MaterialTheme.shapes.medium,
        onClick = onClickCard
    ) {
        val rest = order.total - order.payed
        val restColor = if (rest <= 0f) PaidStatusColor else PendingStatusColor

        val label: OrderPayStatusText = when (order.payStatus) {
            OrderPayStatus.PENDING -> OrderPayStatusText.PayPending
            OrderPayStatus.PAID -> OrderPayStatusText.Paid
        }

        val containerColor = when (label) {
            OrderPayStatusText.PayPending -> MaterialTheme.colorScheme.tertiaryContainer
            OrderPayStatusText.Paid -> MaterialTheme.colorScheme.secondaryContainer
        }

        val contentColor = when (label) {
            OrderPayStatusText.PayPending -> MaterialTheme.colorScheme.onTertiaryContainer
            OrderPayStatusText.Paid -> MaterialTheme.colorScheme.onSecondaryContainer
        }

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Orden #${order.id}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = order.createdAt.toFormattedDate(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AssistChip(
                    onClick = onClickChip,
                    label = {
                        Text(
                            text = label.text,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = containerColor,
                        labelColor = contentColor
                    )
                )
            }

            val clientName = client.name + " " + client.lastname
            TextInfoRow(
                text = "Cliente:",
                value = (if (order.client == "0" || order.client == null) stringResource(R.string.FinalClient) else clientName)
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TextInfoRow(text = "Total:", value = "$${"%.2f".format(order.total)}")
            TextInfoRow(text = "Pagado:", value = "$${"%.2f".format(order.payed)}")

            TextInfoRow(
                text = "Saldo pendiente:",
                value = "$${"%.2f".format(rest)}",
                color = restColor,
                valueStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun TextInfoRow(
    text: String,
    value: String,
    color: Color = Color.Unspecified,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    valueStyle: TextStyle = MaterialTheme.typography.titleSmall
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = textStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = valueStyle,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color
        )
    }
}
