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
import com.feliapp.ui.screens.finance.money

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
        val rest = (order.total - order.payed).coerceAtLeast(0.0)

        val label: OrderPayStatusText = when (order.payStatus) {
            OrderPayStatus.PENDING -> OrderPayStatusText.PayPending
            OrderPayStatus.PAID -> OrderPayStatusText.Paid
        }

        val containerColor = when (label) {
            OrderPayStatusText.PayPending -> MaterialTheme.colorScheme.tertiaryContainer
            OrderPayStatusText.Paid -> MaterialTheme.colorScheme.primaryContainer
        }

        val contentColor = when (label) {
            OrderPayStatusText.PayPending -> MaterialTheme.colorScheme.onTertiaryContainer
            OrderPayStatusText.Paid -> MaterialTheme.colorScheme.onPrimaryContainer
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Orden ${order.id}",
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
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = containerColor,
                        labelColor = contentColor
                    )
                )
            }

            val clientName =
                listOf(client.name, client.lastname).filter(String::isNotBlank).joinToString(" ")
            val displayClient =
                if (order.client == "0" || order.client == null) stringResource(R.string.FinalClient) else clientName

            TextInfoRow(
                text = "Cliente:",
                value = displayClient
            )

            if (client.id != "0" && client.currentBalance > 0) {
                TextInfoRow(
                    text = "Saldo en cuenta del cliente:",
                    value = money(client.currentBalance),
                    valueColor = MaterialTheme.colorScheme.error
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TextInfoRow(text = "Total de la orden:", value = money(order.total))
            TextInfoRow(text = "Monto pagado:", value = money(order.payed))

            TextInfoRow(
                text = "Saldo pendiente de orden:",
                value = money(rest),
                valueColor = if (rest > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                valueStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun TextInfoRow(
    text: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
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
            color = valueColor
        )
    }
}
