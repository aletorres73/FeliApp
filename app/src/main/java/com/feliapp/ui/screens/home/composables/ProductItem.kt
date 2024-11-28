package com.feliapp.ui.screens.home.composables

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.feliapp.data.model.Product

@Composable
fun ProductItem(product: Product, onStockClick: () -> Unit) {
    ElevatedCard(
        elevation = CardDefaults.cardElevation(6.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onStockClick)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top
        ) {/*
            SetImageClient(
                image = client.imageUri.toUri(),
                modifier = Modifier
                    .size(100.dp)
                    .aspectRatio(1f / 1f)
                    .clip(CircleShape)
            )*/
            Spacer(modifier = Modifier.size(12.dp))
            SetInfoProduct(
                id = product.id.toString(),
                branch= product.branch,
                article = product.branch,
                price = product.price.toString()
            )
        }
    }
}
