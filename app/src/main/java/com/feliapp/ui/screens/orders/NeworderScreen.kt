package com.feliapp.ui.screens.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
                repeat(3) {
                    OrderItemRowDesign()
                }
            }
        }
    }
}

@Composable
private fun OrderItemRowDesign() {
    Card {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Coca Cola 2L",
                modifier = Modifier.weight(0.5f)
            )

            Text(
                "1",
                modifier = Modifier.weight(0.2f)
            )

            Text(
                "$ 1500",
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