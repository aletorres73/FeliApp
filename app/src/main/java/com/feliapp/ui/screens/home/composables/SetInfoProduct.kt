package com.feliapp.ui.screens.home.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp


@Composable
fun SetInfoProduct(
    modifier: Modifier = Modifier,
    id: String = "",
    branch: String = "",
    article: String = "",
    price: String = ""
) {
    Column(
        modifier = modifier.height(140.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        val mapText = linkedMapOf(
            "Código Articulo: " to id,
            "Marca: " to branch,
            "Articulo: " to article,
            "Precio: " to price,
        )
        for ((key, value) in mapText.iterator()) {
            TextRowValues(modifier = modifier, text = key, value = value)
        }
    }
}


@Composable
private fun TextRowValues(modifier: Modifier, text: String, value: String) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}