package com.feliapp.ui.screens.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderDraft
import com.feliapp.domain.model.order.OrderPayStatus

@Composable
fun CurrentOrderBottomBar(
    enable: Boolean,
    confirmTextButton: String,
    onStockScreen: Boolean = true,
    orderDraft: OrderDraft,
    navigateToOrderScreen: () -> Unit = {},
    onConfirm: (OrderPayStatus) -> Unit = {}
) {
    BottomAppBar(
        modifier = Modifier
            .heightIn(min = 132.dp)
            .fillMaxWidth()
    ) {
        Column(
            Modifier
                .padding(horizontal = 16.dp),
        ) {

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Subtotal:")
                Text("$ ${"%.2f".format(orderDraft.subtotal)}", fontWeight = FontWeight.Bold)
                Text("Total:")
                Text("$ ${"%.2f".format(orderDraft.total)}", fontWeight = FontWeight.Bold)
            }
            val pricing = orderDraft.pricing
            if (pricing != null && (pricing.volumeDiscount > 0.0 || pricing.promotionDiscount > 0.0 || pricing.manualDiscount > 0.0)) {
                Text(
                    "Descuentos: volumen $${"%.2f".format(pricing.volumeDiscount)} - promociones $${
                        "%.2f".format(
                            pricing.promotionDiscount
                        )
                    } - manual $${"%.2f".format(pricing.manualDiscount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!onStockScreen)
                    OutlinedButton(
                        enabled = enable,
                        onClick = { onConfirm(OrderPayStatus.PENDING) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pendiente")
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
                    Text(confirmTextButton)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
