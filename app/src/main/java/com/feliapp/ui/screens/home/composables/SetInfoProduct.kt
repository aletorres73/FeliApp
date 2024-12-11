package com.feliapp.ui.screens.home.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp


@Composable
fun SetInfoProduct(
    modifier: Modifier = Modifier,
    id: String = "",
    branch: String = "",
    article: String = "",
    price: String = ""
) {

    val mapText = linkedMapOf(
        "Código: " to id,
        "Marca: " to branch,
        "Articulo: " to article,
        "Precio $: " to price,
    )

    Column(
        modifier = modifier.height(140.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        mapText.forEach { (key, value) ->
            TextRowValues(modifier = modifier, text = key, value = value)
            Divider(Modifier.fillMaxWidth())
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
        Spacer(modifier = Modifier.size(12.dp))
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}