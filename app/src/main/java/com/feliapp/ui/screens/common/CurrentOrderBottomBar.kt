package com.feliapp.ui.screens.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.customers.isAnonymous
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderPayStatus

@Composable
fun CurrentOrderBottomBar(
    enable: Boolean,
    confirmTextButton: String,
    modifier: Modifier = Modifier,
    onStockScreen: Boolean = true,
    orderDraft: OrderDraft,
    allowPending: Boolean = !orderDraft.customer.isAnonymous(),
    navigateToOrderScreen: () -> Unit = {},
    onConfirm: (OrderPayStatus) -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Subtotal:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$${"%.2f".format(orderDraft.subtotal)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Total:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$${"%.2f".format(orderDraft.total)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            val pricing = orderDraft.pricing
            if (pricing != null && (pricing.volumeDiscount > 0.0 || pricing.promotionDiscount > 0.0 || pricing.manualDiscount > 0.0)) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Descuentos: vol. $${"%.2f".format(pricing.volumeDiscount)} · promo $${
                        "%.2f".format(
                            pricing.promotionDiscount
                        )
                    } · man. $${"%.2f".format(pricing.manualDiscount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!onStockScreen) {
                    OutlinedButton(
                        enabled = enable && allowPending,
                        onClick = { onConfirm(OrderPayStatus.PENDING) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pendiente")
                    }
                }

                Button(
                    enabled = enable,
                    onClick = {
                        if (onStockScreen)
                            navigateToOrderScreen()
                        else
                            onConfirm(OrderPayStatus.PAID)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = confirmTextButton,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
