package com.feliapp.ui.screens.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feliapp.domain.entities.OrderDraft
import com.feliapp.domain.model.local.OrderItem
import com.feliapp.ui.screens.common.SearchBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewOrderScreen() {

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Feli App- Nuevo pedido", fontSize = 18.sp) }
            )
        },
        bottomBar = {
            BottomAppBar {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal")
                        Text("$ 0.00", fontWeight = FontWeight.Bold)
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Guardar pendiente")
                        }

                        Button(
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cobrar")
                        }
                    }
                }
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Buscador
            SearchBar(
                query = "",
                onQueryChange = {},
                onCleanQuery = {},
                searchText = "Buscar o escanear",
                paddingValues = PaddingValues(horizontal = 0.dp),
                trailingIcon = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.Scanner,
                            contentDescription = "scan"
                        )
                    }
                }
            )

            // Encabezado
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Artículo", modifier = Modifier.weight(0.5f))
                Text("Cant.", modifier = Modifier.weight(0.2f))
                Text("Total", modifier = Modifier.weight(0.3f))
            }

            Divider()

            // Lista simulada (placeholder visual)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                val orderDraft = OrderDraft(
                    items = listOf(
                        OrderItem(
                            productId = "1",
                            barcode = "123456789",
                            branch = "Coca Cola",
                            article = "Coca Cola 2.25L",
                            unitPrice = 1500f,
                            quantity = 1,
                            subtotal = 1500f
                        )
                    )
                )
                LazyColumn {
                    items(orderDraft.items) { item ->
                        OrderItemRowDesign(item)
                    }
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
            Text(
                item.article,
                modifier = Modifier.weight(0.5f)
            )

            Text(
                "${item.quantity}",
                modifier = Modifier.weight(0.2f)
            )

            Text(
                "$${item.unitPrice}",
                fontWeight = FontWeight
                    .SemiBold,
                modifier = Modifier.weight(0.3f)
            )
        }
    }
}


@Preview
@Composable
fun NewOrderScreenPreview() {
    NewOrderScreen()
}