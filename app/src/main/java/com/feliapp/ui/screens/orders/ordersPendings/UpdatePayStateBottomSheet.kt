package com.feliapp.ui.screens.orders.ordersPendings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.OrderPayStatusText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatePayStateBottomSheet(
    order: OrderModel,
    onStatusChange: (OrderPayStatus) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cambiar estado",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Orden ${order.id}",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        OrderPayStatus.entries.forEach { status ->

            val label = when (status) {
                OrderPayStatus.PENDING -> OrderPayStatusText.PayPending
                OrderPayStatus.PAID -> OrderPayStatusText.Paid
            }

            val selected = status == order.payStatus

            ElevatedCard(
                onClick = {
                    if (!selected) {
                        onStatusChange(status)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (selected)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label.text)

                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null
                        )
                    }
                }
            }
        }
        Spacer(Modifier.size(20.dp))
    }
}
