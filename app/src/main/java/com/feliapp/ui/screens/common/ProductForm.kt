package com.feliapp.ui.screens.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.feliapp.domain.entities.toFloatSafe
import com.feliapp.domain.model.Product

@Composable
fun ProductForm(
    product: Product,
    modifier: Modifier = Modifier,
    showScanner: Boolean = false,
    onScan: ((String) -> Unit)? = null,
    onChange: (Product) -> Unit
) {

    var id by remember(product) { mutableStateOf(product.id) }
    var branch by rememberSaveable { mutableStateOf(product.branch) }
    var article by rememberSaveable { mutableStateOf(product.article) }


    var cost by remember(product) {
        mutableStateOf(
            if (product.cost == 0f) "0.00"
            else "%.2f".format(product.cost)
        )
    }

    var gains by remember(product) {
        mutableStateOf(
            if (product.gains == 0f) "0"
            else "%.0f".format(product.gains)
        )
    }

    var price by remember(product) {
        mutableStateOf(
            if (product.price == 0f) "0.00"
            else "%.2f".format(product.price)
        )
    }

    var stock by remember(product) {
        mutableStateOf(product.stock.toString())
    }

    var weight by remember(product) {
        mutableStateOf(product.weight.toString())
    }

    var saleWeight by remember(product) {
        mutableStateOf(product.saleWeight)
    }

    // ---------------- CALCULOS ----------------

    fun calculatePrice() {
        val c = cost.toFloatSafe() ?: return
        val g = gains.toFloatSafe() ?: return
        val result = c + (c * g / 100f)
        price = "%.2f".format(result)
    }

    fun calculateGain() {
        val p = price.toFloatSafe() ?: return
        val c = cost.toFloatSafe() ?: return
        if (c == 0f) return
        val result = ((p - c) / c) * 100f
        gains = "%.0f".format(result)
    }

    fun emitChange() {
        onChange(
            product.copy(
                id = id.trim(),
                branch = branch.trim(),
                article = article.trim(),
                cost = cost.toFloatSafe() ?: 0f,
                gains = gains.toFloatSafe() ?: 0f,
                price = price.toFloatSafe() ?: 0f,
                stock = if (saleWeight) 0 else stock.toIntOrNull() ?: 0,
                weight = if (saleWeight) weight.toFloatSafe() ?: 0f else 0f,
                saleWeight = saleWeight
            )
        )
    }

    // ---------------- UI ----------------

    Column(modifier) {

        if (showScanner) {
            OutlinedTextField(
                modifier = modifier,
                shape = MaterialTheme.shapes.large,
                value = id,
                onValueChange = {
                    id = it
                    emitChange()
                },
                label = { Text("Código") },
                singleLine = true,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Scanner,
                        contentDescription = null,
                        modifier = Modifier.clickable {
                            onScan?.invoke(id)
                        }
                    )
                }
            )
        }

        OutlinedTextField(
            value = branch,
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            onValueChange = {
                branch = it
                emitChange()
            },
            label = { Text("Marca") },
            singleLine = true
        )

        OutlinedTextField(
            value = article,
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            onValueChange = {
                article = it
                emitChange()
            },
            label = { Text("Artículo") },
            singleLine = true
        )

        // COSTO
        OutlinedTextField(
            value = if (cost == "0.00") "" else cost,
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            onValueChange = {
                cost = it
                emitChange()
            },
            label = { Text("Costo") },
            prefix = { Text("$") },
            placeholder = { Text("0.00") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    calculatePrice()
                    emitChange()
                }
            )
        )

        // GANANCIA
        OutlinedTextField(
            value = if (gains == "0") "" else gains,
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            onValueChange = {
                gains = it
                emitChange()
            },
            label = { Text("Ganancia") },
            placeholder = { Text("0") },
            prefix = { Text("%") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    calculatePrice()
                    emitChange()
                }
            )
        )

        // PRECIO
        OutlinedTextField(
            value = if (price == "0.00") "" else price,
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            onValueChange = {
                price = it
                emitChange()
            },
            label = { Text("Precio") },
            prefix = { Text("$") },
            placeholder = { Text("0.00") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    calculateGain()
                    emitChange()
                }
            )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Venta por peso")
            Switch(
                checked = saleWeight,
                onCheckedChange = {
                    saleWeight = it
                    emitChange()
                }
            )
        }

        if (saleWeight) {
            OutlinedTextField(
                value = if (weight == 0f.toString()) "" else weight,
                modifier = modifier,
                shape = MaterialTheme.shapes.large,
                onValueChange = {
                    weight = it
                    emitChange()
                },
                label = { Text("Peso disponible") },
                placeholder = { Text("0") },
                suffix = { Text("kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                keyboardActions = KeyboardActions(
                    onDone = { emitChange() }
                )
            )
        } else {
            OutlinedTextField(
                value = if (stock == "0") "" else stock,
                modifier = modifier,
                shape = MaterialTheme.shapes.large,
                onValueChange = {
                    stock = it
                    emitChange()
                },
                label = { Text("Stock") },
                suffix = { Text("unidades") },
                placeholder = { Text("0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                keyboardActions = KeyboardActions(
                    onDone = { emitChange() }
                )
            )
        }
    }
}
