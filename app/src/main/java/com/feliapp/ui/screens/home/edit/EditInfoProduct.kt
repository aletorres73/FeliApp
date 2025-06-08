package com.feliapp.ui.screens.home.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.feliapp.data.model.Product
import com.feliapp.ui.screens.home.add.getPrice

@Composable
fun EditInfoProduct(
    item: Product,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = TextStyle(),
    onSubmit: (MutableMap<String, String>) -> Unit
) {
    var id by remember { mutableStateOf(TextFieldValue(item.id.toString())) }
    var branch by remember { mutableStateOf(TextFieldValue(item.branch)) }
    var article by remember { mutableStateOf(TextFieldValue(item.article)) }
    var cost by remember { mutableStateOf(TextFieldValue(item.cost.toString())) }
    var gains by remember { mutableStateOf(TextFieldValue(item.gains.toString())) }
    var price by remember { mutableStateOf(TextFieldValue(item.price.toString())) }


    fun updatePrice() {
        price = getPrice(cost, gains)
    }

    fun checkDataNotChanged(): Boolean {
        return id.text == item.id &&
                branch.text == item.branch &&
                article.text == item.article &&
                cost.text == item.cost.toString() &&
                gains.text == item.gains.toString()
    }

    LaunchedEffect(cost, gains) {
        updatePrice()
    }
    val textFields = listOf(
        "Marca" to branch,
        "Artículo" to article,
        "Costo" to cost,
        "Ganancia" to gains,
        "Precio" to price
    )

    fun checkPlaceholder(value: String) =
        value == "Precio" || value == "Ganancia" || value == "Costo"

    Column {
        textFields.forEach { (placeholder, state) ->
            OutlinedTextField(
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    keyboardType = if (checkPlaceholder(placeholder)) KeyboardType.Number else KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                modifier = modifier,
                textStyle = textStyle,
                value = state,
                onValueChange = { newValue ->
                    when (placeholder) {
                        "Código" -> id = newValue
                        "Marca" -> branch = newValue
                        "Artículo" -> article = newValue
                        "Costo" -> cost = newValue
                        "Ganancia" -> gains = newValue
                    }
                },
                placeholder = { Text(text = placeholder) },
                label = { Text(text = placeholder) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    if (placeholder == "Código") {
                        Icon(
                            modifier = Modifier
                                .size(24.dp)
                                .shadow(8.dp, CircleShape)
                                .clickable { },
                            imageVector = Icons.Filled.Scanner,
                            contentDescription = null
                        )
                    }
                },
                leadingIcon = {
                    if (placeholder == "Costo" || placeholder == "Precio") {
                        Icon(imageVector = Icons.Filled.AttachMoney, contentDescription = "money")
                    }
                    if (placeholder == "Ganancia") {
                        Icon(imageVector = Icons.Filled.Percent, contentDescription = "money")
                    }
                },
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                val fields = mutableMapOf(
                    "id" to id.text,
                    "branch" to branch.text,
                    "article" to article.text,
                    "cost" to cost.text,
                    "gains" to gains.text,
                    "price" to price.text
                )
                onSubmit(fields)
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !checkDataNotChanged()
        ) {
            Text(text = "Guardar cambios")
        }
    }
}
