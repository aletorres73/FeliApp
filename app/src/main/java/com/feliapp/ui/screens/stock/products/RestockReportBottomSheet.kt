package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.stockLevel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RestockReportBottomSheet(
    items: List<Product>,
    onDismiss: () -> Unit,
    onGoToProduct: (Product) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = {
            scope.launch {
                sheetState.hide()
                onDismiss()
            }
        }
    ) {
        // agrupamos por nivel
        val critical = remember(items) { items.filter { it.stockLevel() == StockLevel.CRITICAL } }
        val low = remember(items) { items.filter { it.stockLevel() == StockLevel.LOW } }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Text("Reporte de reposición", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Productos en nivel bajo o crítico. Prioridad: rojo → amarillo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
            }

            // sección crítica
            if (critical.isNotEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sin stock", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("${critical.size}", style = MaterialTheme.typography.titleSmall)
                    }
                }

                items(critical) { p ->
                    RestockRow(p, StockLevel.CRITICAL, onGoToProduct)
                }
            }

            // sección baja
            if (low.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .background(Color(0xFFFFB300), CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Bajo", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("${low.size}", style = MaterialTheme.typography.titleSmall)
                    }
                }

                items(low) { p ->
                    RestockRow(p, StockLevel.LOW, onGoToProduct)
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = { /* posible acción: exportar o generar pedido */ },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Generar pedido (borrador)")
                }

                TextButton(
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp)
                ) {
                    Text("Cerrar")
                }
            }
        }
    }
}
