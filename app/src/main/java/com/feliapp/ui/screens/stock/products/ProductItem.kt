package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.product.ExpirationState
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.ProductAction
import com.feliapp.domain.model.product.StockLevel
import com.feliapp.domain.model.product.expirationState
import com.feliapp.domain.model.product.isSlowMover
import com.feliapp.domain.model.product.stockLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProductItem(
    product: Product,
    onStockClick: (ProductAction) -> Unit,
    modifier: Modifier = Modifier,
    isGroup: Boolean = product.isParent,
    selected: Boolean = false,
    selectionEnabled: Boolean = false,
    onSelectionChange: ((Boolean) -> Unit)? = null,
    canDelete: Boolean = true
) {
    val level = product.stockLevel()

    val containerColor = when (level) {
        StockLevel.OK -> MaterialTheme.colorScheme.surface
        StockLevel.LOW -> MaterialTheme.colorScheme.tertiaryContainer
        StockLevel.CRITICAL -> MaterialTheme.colorScheme.errorContainer
    }

    val label = when (level) {
        StockLevel.OK -> "Disponible"
        StockLevel.LOW -> "Bajo stock"
        StockLevel.CRITICAL -> "Sin stock"
    }

    ElevatedCard(
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onStockClick(ProductAction.Edit) },
    ) {
        Column(Modifier.padding(8.dp)) {

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {

                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val inventoryText =
                        if (product.saleWeight)
                            "Peso: ${product.weight} kg"
                        else
                            "Stock: ${product.stock}"

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onSelectionChange != null) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = onSelectionChange,
                                enabled = selectionEnabled
                            )
                        }
                        Text(
                            text = product.article,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    val expirationState = product.expirationState()
                    if (product.isCombo || isGroup || !product.parentId.isNullOrBlank() ||
                        expirationState != null || product.isSlowMover() || product.pricingReviewPending
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isGroup) AssistChip(onClick = {}, label = { Text("Grupo") })
                            if (!product.parentId.isNullOrBlank()) AssistChip(
                                onClick = {},
                                label = { Text("Hijo") })
                            if (product.isCombo) AssistChip(
                                onClick = {},
                                label = { Text("Combo: ${product.comboComponents.size}") })
                            when (expirationState) {
                                ExpirationState.EXPIRED -> AssistChip(
                                    onClick = {},
                                    label = { Text("Vencido") },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer
                                    )
                                )

                                ExpirationState.EXPIRING_SOON -> AssistChip(
                                    onClick = {},
                                    label = { Text("Vence pronto") },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                    )
                                )

                                null -> Unit
                            }
                            if (product.isSlowMover()) AssistChip(
                                onClick = {},
                                label = { Text("Baja rotacion") })
                            if (product.pricingReviewPending) AssistChip(
                                onClick = {},
                                label = { Text("Revisar precio") },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                )
                            )
                        }
                    }
                    product.expirationDate?.let {
                        Text(
                            "Vencimiento: ${
                                SimpleDateFormat(
                                    "dd/MM/yyyy",
                                    Locale.getDefault()
                                ).format(Date(it))
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (product.isCombo && product.comboComponents.isNotEmpty()) {
                        Text(
                            "Componentes: ${product.comboComponents.joinToString { "${it.productId} x ${it.quantity}" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "${product.branch} · $inventoryText",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (product.id.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Cod: ${product.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (product.unitsPerBulk != null || product.bulkCost != null || product.lastSupplierId != null) {
                        Text(
                            "Bulto: ${product.unitsPerBulk ?: "-"} un. - costo \$${product.bulkCost ?: 0.0} - proveedor ${product.lastSupplierId ?: "-"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AssistChip(
                        onClick = {},
                        label = { Text(label) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = containerColor)
                    )
                    Text(
                        text = "$${product.price}",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

            }

            Spacer(Modifier.height(10.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (product.pricingReviewPending) {
                    TextButton(onClick = { onStockClick(ProductAction.Edit) }) {
                        Text("Revisar precio")
                    }
                } else {
                    Spacer(Modifier)
                }
                TextButton(
                    enabled = canDelete,
                    onClick = { onStockClick(ProductAction.Delete) }
                ) {
                    Text(if (canDelete) "Eliminar" else "Disuelve el grupo primero")
                }
                Button(
                    onClick = { onStockClick(ProductAction.AddToOrder) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    enabled = product.stock > 0 || product.weight > 0.0
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = "add to orderDraft")
                    Text("Agregar")
                }
            }
        }
    }
}

@Preview
@Composable
fun ProductItemPreview() {
    val product = Product(
        id = "1",
        branch = "Coca Cola",
        article = "Coca Cola 2.25L",
        cost = 1500f,
        gains = 10f,
        price = 1650f,
        stock = 10,
        active = true,
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis(),
        quantitySold = 10
    )
    ProductItem(product = product, onStockClick = {})
}
