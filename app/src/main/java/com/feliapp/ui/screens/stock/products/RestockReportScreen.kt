package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.RotationSettings
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.stockLevel

enum class RestockFilter {
    ALL,
    CRITICAL,
    LOW
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestockReportScreen(
    items: List<Product>,
    onBackPressed: () -> Unit,
    onGoToProduct: (Product) -> Unit,
    onGoToPurchases: (() -> Unit)? = null,
    rotationSettings: RotationSettings = RotationSettings(),
    recentSalesMap: Map<String, Float> = emptyMap()
) {
    var selectedFilter by remember { mutableStateOf(RestockFilter.ALL) }

    val criticalCount = remember(
        items,
        rotationSettings
    ) { items.count { it.stockLevel(settings = rotationSettings) == StockLevel.CRITICAL } }
    val lowCount = remember(
        items,
        rotationSettings
    ) { items.count { it.stockLevel(settings = rotationSettings) == StockLevel.LOW } }

    val filteredItems = remember(items, selectedFilter, rotationSettings) {
        when (selectedFilter) {
            RestockFilter.ALL -> items
            RestockFilter.CRITICAL -> items.filter { it.stockLevel(settings = rotationSettings) == StockLevel.CRITICAL }
            RestockFilter.LOW -> items.filter { it.stockLevel(settings = rotationSettings) == StockLevel.LOW }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reporte de reposición") },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Productos ordenados automáticamente por urgencia y nivel de ventas perdido diario.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == RestockFilter.ALL,
                        onClick = { selectedFilter = RestockFilter.ALL },
                        label = { Text("Todos (${items.size})") }
                    )
                    FilterChip(
                        selected = selectedFilter == RestockFilter.CRITICAL,
                        onClick = { selectedFilter = RestockFilter.CRITICAL },
                        label = { Text("Sin stock (${criticalCount})") }
                    )
                    FilterChip(
                        selected = selectedFilter == RestockFilter.LOW,
                        onClick = { selectedFilter = RestockFilter.LOW },
                        label = { Text("Bajo stock (${lowCount})") }
                    )
                }

                if (onGoToPurchases != null) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onGoToPurchases,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Ir a Compras / Cargar Pedido")
                    }
                }

                Spacer(Modifier.height(4.dp))
            }

            if (filteredItems.isNotEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val dotColor = when (selectedFilter) {
                                RestockFilter.ALL -> MaterialTheme.colorScheme.primary
                                RestockFilter.CRITICAL -> MaterialTheme.colorScheme.error
                                RestockFilter.LOW -> Color(0xFFFFB300)
                            }
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .background(dotColor, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when (selectedFilter) {
                                    RestockFilter.ALL -> "Ordenados por urgencia"
                                    RestockFilter.CRITICAL -> "Sin stock"
                                    RestockFilter.LOW -> "Bajo stock"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text("${filteredItems.size}", style = MaterialTheme.typography.titleSmall)
                    }
                }

                items(filteredItems, key = { it.id }) { p ->
                    RestockRow(
                        p,
                        p.stockLevel(settings = rotationSettings),
                        onGoToProduct,
                        rotationSettings,
                        recentSalesMap[p.id]
                    )
                }
            } else {
                item {
                    Spacer(Modifier.height(32.dp))
                    Text(
                        "No hay productos que requieran reposición en esta categoría.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
