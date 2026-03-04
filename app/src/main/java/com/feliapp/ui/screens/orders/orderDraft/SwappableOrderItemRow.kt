package com.feliapp.ui.screens.orders.orderDraft

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DismissDirection
import androidx.compose.material3.DismissValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismiss
import androidx.compose.material3.rememberDismissState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwappableOrderItemRow(
    item: OrderItem,
    onSwipeRight: (OrderItem) -> Unit
) {
    val state = rememberDismissState(
        confirmValueChange = { value ->
            if (value == DismissValue.DismissedToEnd) {
                onSwipeRight(item)
                true
            } else false
        }
    )

    SwipeToDismiss(
        state = state,
        directions = setOf(DismissDirection.StartToEnd),

        // 👇 Fondo que aparece mientras se arrastra
        background = {
            val color = if (state.dismissDirection == DismissDirection.StartToEnd)
                MaterialTheme.colorScheme.errorContainer
            else
                Color.Transparent

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null
                )
            }
        },

        dismissContent = {
            OrderItemRowDesign(item)
        }
    )
}
