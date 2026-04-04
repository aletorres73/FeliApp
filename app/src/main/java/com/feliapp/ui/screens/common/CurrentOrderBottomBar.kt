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
            .heightIn(min = 110.dp)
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
                Text("$ ${orderDraft.subtotal}", fontWeight = FontWeight.Bold)
                Text("Total:")
                Text("$ ${orderDraft.total}", fontWeight = FontWeight.Bold)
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
