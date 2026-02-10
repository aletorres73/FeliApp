package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.domain.entities.ProductAction
import com.feliapp.domain.model.local.Product

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductItem(product: Product, onStockClick: (ProductAction) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }

    ElevatedCard(
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp, horizontal = 4.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(bounded = true)
            ) { onStockClick(ProductAction.Edit) }
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                Modifier.weight(0.6f)
            ) {
                SetInfoProduct(
                    id = product.id,
                    branch = product.branch,
                    article = product.article,
                    price = product.price.toString(),
                    stock = product.stock.toString()
                )
            }
            Column(
                modifier = Modifier.weight(0.4f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Eliminar",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .size(28.dp)
                        .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(8.dp))
                        .padding(4.dp)
                        .clickable { onStockClick(ProductAction.Delete) }
                        .align(Alignment.End)
                )
                Row {
                    InputChip(
                        selected = true,
                        onClick = {},
                        label = { Icon(Icons.Default.Add, "add item") }
                    )
                    InputChip(
                        selected = true,
                        onClick = {},
                        label = { Icon(Icons.Default.Remove, "minus item") },
                    )
                }
                OutlinedButton(onClick = {}, enabled = product.stock > 0) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = "Add to order"
                    )
                    Text(text = "Agregar", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Preview
@Composable
fun ProductItemPreview() {
    ProductItem(product = Product()) {
    }
}
