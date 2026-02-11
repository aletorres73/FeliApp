package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp


@Composable
fun SetInfoProduct(
    modifier: Modifier = Modifier,
    id: String = "",
    branch: String = "",
    article: String = "",
    price: String = "",
    stock: String = ""
) {
    val mapText = linkedMapOf(
        "Código: " to id,
        "Marca: " to branch,
        "Articulo: " to article,
        "Precio $: " to price,
        "Stock: " to stock
    )

    Column(
        modifier = modifier
            .height(160.dp)
            .padding(4.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        mapText.forEach { (key, value) ->
            TextRowValues(text = key, value = value)
        }
    }
}


@Composable
private fun TextRowValues(text: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = Color.Gray,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(2f)

        )
    }
}