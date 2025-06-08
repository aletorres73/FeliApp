package com.feliapp.ui.screens.home.composables

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.data.model.Product
import com.feliapp.data.model.ProductAction

@Composable
fun ProductItem(product: Product, onStockClick: (ProductAction) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }

    ElevatedCard(
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(bounded = true)
            ) { onStockClick(ProductAction.Edit) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            SetInfoProduct(
                modifier = Modifier.align(Alignment.TopStart),
                id = product.id.toString(),
                branch = product.branch,
                article = product.article,
                price = product.price.toString()
            )

            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Eliminar",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .size(32.dp)
                    .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(8.dp))
                    .padding(4.dp)
                    .clickable { onStockClick(ProductAction.Delete) }
                    .align(Alignment.TopEnd)
            )
        }
    }
}

@Preview
@Composable
fun ProductItemPreview() {
    ProductItem(product = Product()) {
    }
}
