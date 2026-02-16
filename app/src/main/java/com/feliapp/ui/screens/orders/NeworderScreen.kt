package com.feliapp.ui.screens.orders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DismissDirection
import androidx.compose.material3.DismissValue
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismiss
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDismissState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.model.OrderItem
import com.feliapp.ui.screens.common.CurrentOrderBottomBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewOrderScreen(
    orderDraft: OrderDraft,
    onRemoveItem: (String) -> Unit = {},
    onDeleteOrderAction: () -> Unit = {},
    onBackHandler: () -> Unit
) {
    BackHandler {
        onBackHandler()
    }

    var onDeleteOrder by remember { mutableStateOf(false) }

    if (onDeleteOrder && orderDraft.items.isNotEmpty())
        AlertDialog(
            onDismissRequest = { onDeleteOrder = false },
            confirmButton = {
                Button(onClick = {
                    onDeleteOrder = false
                    onDeleteOrderAction()
                }
                ) { Text("Eliminar") }
            },
            dismissButton = {
                Button(onClick = { onDeleteOrder = false }) {
                    Text("Cancelar")
                }
            },
            title = { Text("¿Eliminar el pedido?") },
            text = { Text("Se borrará el pedido completo.") }
        )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Feli App - Nuevo pedido", fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackHandler) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onDeleteOrder = true }) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            )
        },
        bottomBar = {
            CurrentOrderBottomBar(
                "Cobrar",
                false,
                orderDraft
            ) {}
        },
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Encabezado
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Artículo", modifier = Modifier.weight(0.4f))
                Text("Cant.", modifier = Modifier.weight(0.2f))
                Text("P.U", modifier = Modifier.weight(0.2f))
                Text("Total", modifier = Modifier.weight(0.2f))
            }

            Divider()

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(orderDraft.items, key = { it.productId }) { item ->
                    SwappableOrderItemRow(
                        item = item,
                        onSwipeRight = { onRemoveItem(item.productId) }
                    )
                }
            }
        }
    }
}


@Composable
private fun OrderItemRowDesign(item: OrderItem) {
    Card {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val style = MaterialTheme.typography.labelLarge
            Text(
                item.article,
                modifier = Modifier.weight(0.4f),
                style = style
            )

            Text(
                "${item.quantity}",
                modifier = Modifier.weight(0.2f),
                style = style
            )

            Text(
                "$${item.unitPrice}",
                fontWeight = FontWeight
                    .SemiBold,
                modifier = Modifier.weight(0.2f),
                style = style
            )

            Text(
                "$${item.subtotal}",
                fontWeight = FontWeight
                    .SemiBold,
                modifier = Modifier.weight(0.2f),
                style = style
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwappableOrderItemRow(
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


/*
@Preview
@Composable
fun NewOrderScreenPreview() {
    NewOrderScreen(
        OrderDraft(
            items = listOf(
                OrderItem(
                    productId = "1",
                    barcode = "123456789",
                    branch = "Coca Cola",
                    article = "Coca Cola 2.25L",
                    unitPrice = 1500f,
                    quantity = 1f,
                    subtotal = 1500f
                )
            )
        )
    )
}*/
