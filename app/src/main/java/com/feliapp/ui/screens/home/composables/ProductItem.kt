package com.feliapp.ui.screens.home.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.data.model.Product

@Composable
fun ProductItem(product: Product, onStockClick: (String) -> Unit) {
    ElevatedCard(
        elevation = CardDefaults.cardElevation(6.dp),
        modifier = Modifier
            .wrapContentSize()
            .padding(vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier
//                .clickable(onClick = onStockClick)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {/*
            SetImageClient(
                image = client.imageUri.toUri(),
                modifier = Modifier
                    .size(100.dp)
                    .aspectRatio(1f / 1f)
                    .clip(CircleShape)
            )*/
            SetInfoProduct(
                id = product.id.toString(),
                branch = product.branch,
                article = product.branch,
                price = product.price.toString()
            )
            Column(
                modifier = Modifier
                    .size(40.dp, 145.dp)
                    .padding(2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = modifier
                        .clickable { onStockClick("Edit") }
                )
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    modifier = modifier
                        .clickable { onStockClick("Delete") }
                )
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
