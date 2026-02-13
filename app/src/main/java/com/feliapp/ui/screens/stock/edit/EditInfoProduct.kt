package com.feliapp.ui.screens.stock.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.feliapp.domain.entities.EditProductControl
import com.feliapp.domain.entities.toFloatSafe
import com.feliapp.domain.model.local.Product
import com.feliapp.ui.screens.stock.add.getGain
import com.feliapp.ui.screens.stock.add.getPrice

@Composable
fun EditInfoProduct(
    item: Product,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = LocalTextStyle.current,
    onChange: (Product) -> Unit
) {
    val id by remember { mutableStateOf(item.id) }
    var branch by remember { mutableStateOf(item.branch) }
    var article by remember { mutableStateOf(item.article) }
    var cost by remember { mutableStateOf(item.cost.toString()) }
    var gains by remember { mutableStateOf(item.gains.toString()) }
    var price by remember { mutableStateOf(item.price.toString()) }

    var stock by remember { mutableStateOf(item.stock.toString()) }
    var weight by remember { mutableStateOf(item.weight.toString()) }
    var saleWeight by remember { mutableStateOf(item.saleWeight) }

    var controlEdit by remember {
        mutableStateOf<EditProductControl>(EditProductControl.CostEdit)
    }

    fun updatePrice() {
        price = getPrice(TextFieldValue(cost), TextFieldValue(gains)).text
    }

    fun updateGain() {
        gains = getGain(TextFieldValue(price), TextFieldValue(cost)).text
    }

    LaunchedEffect(cost, gains, price, stock, weight, saleWeight) {
        when (controlEdit) {
            is EditProductControl.CostEdit -> updatePrice()
            is EditProductControl.GainEdit -> updatePrice()
            is EditProductControl.PriceEdit -> updateGain()
        }

        onChange(
            item.copy(
                id = id.trim(),
                branch = branch.trim(),
                article = article.trim(),
                cost = cost.toFloatSafe(),
                gains = gains.toFloatSafe(),
                price = price.toFloatSafe(),
                stock = if (saleWeight) 0 else stock.toIntOrNull() ?: 0,
                weight = if (saleWeight) weight.toFloatSafe() else 0f,
                saleWeight = saleWeight
            )
        )
    }

    Column {

        OutlinedTextField(
            modifier = modifier,
            value = branch,
            onValueChange = { branch = it },
            label = { Text("Marca") },
            singleLine = true,
            textStyle = textStyle,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            modifier = modifier,
            value = article,
            onValueChange = { article = it },
            label = { Text("Artículo") },
            singleLine = true,
            textStyle = textStyle,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            modifier = modifier,
            value = cost,
            onValueChange = {
                cost = it
                controlEdit = EditProductControl.CostEdit
            },
            label = { Text("Costo") },
            singleLine = true,
            textStyle = textStyle,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            leadingIcon = { Icon(Icons.Default.AttachMoney, null) },
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            modifier = modifier,
            value = gains,
            onValueChange = {
                gains = it
                controlEdit = EditProductControl.GainEdit
            },
            label = { Text("Ganancia") },
            singleLine = true,
            textStyle = textStyle,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            leadingIcon = { Icon(Icons.Default.Percent, null) },
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            modifier = modifier,
            value = price,
            onValueChange = {
                price = it
                controlEdit = EditProductControl.PriceEdit
            },
            label = { Text("Precio") },
            singleLine = true,
            textStyle = textStyle,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            leadingIcon = { Icon(Icons.Default.AttachMoney, null) },
            shape = RoundedCornerShape(12.dp)
        )

        // -------- toggle --------
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Venta por peso", style = MaterialTheme.typography.bodyMedium)

            Switch(
                checked = saleWeight,
                onCheckedChange = { saleWeight = it }
            )
        }

        // -------- inventory --------
        if (saleWeight) {
            OutlinedTextField(
                modifier = modifier,
                value = weight,
                onValueChange = { weight = it },
                label = { Text("Peso disponible (kg)") },
                singleLine = true,
                textStyle = textStyle,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp)
            )
        } else {
            OutlinedTextField(
                modifier = modifier,
                value = stock,
                onValueChange = { stock = it },
                label = { Text("Stock") },
                singleLine = true,
                textStyle = textStyle,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}
