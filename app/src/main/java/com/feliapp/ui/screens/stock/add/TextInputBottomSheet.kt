package com.feliapp.ui.screens.stock.add

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.feliapp.CaptureActivityPortrait
import com.feliapp.domain.entities.EditProductControl
import com.feliapp.domain.entities.toFloatSafe
import com.feliapp.domain.model.local.Product
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.util.Locale

fun getPrice(cost: TextFieldValue, gains: TextFieldValue): TextFieldValue {
    val costValue = cost.text.toDoubleOrNull() ?: 0.0
    val gainsValue = gains.text.toDoubleOrNull() ?: 0.0
    val price = costValue * (1 + gainsValue / 100)
    return TextFieldValue(text = String.format(Locale.US, "%.2f", price))
}

fun getGain(price: TextFieldValue, cost: TextFieldValue): TextFieldValue {
    val priceValue = price.text.toDoubleOrNull() ?: 0.0
    val costValue = cost.text.toDoubleOrNull() ?: 0.0
    val gain = (priceValue - costValue) / costValue * 100
    return TextFieldValue(text = String.format(Locale.US, "%.2f", gain))
}


@Composable
fun TextInputBottomSheet(
    product: Product,
    onChange: (Product) -> Unit
) {

    var id by remember(product) { mutableStateOf(product.id) }
    var branch by remember(product) { mutableStateOf(product.branch) }
    var article by remember(product) { mutableStateOf(product.article) }
    var cost by remember(product) { mutableStateOf(product.cost.toString()) }
    var gains by remember(product) { mutableStateOf(product.gains.toString()) }
    var price by remember(product) { mutableStateOf(product.price.toString()) }

    var stock by remember(product) { mutableStateOf(product.stock.toString()) }
    var weight by remember(product) { mutableStateOf(product.weight.toString()) }
    var saleWeight by remember(product) { mutableStateOf(product.saleWeight) }

    var controlEdit by remember {
        mutableStateOf<EditProductControl>(EditProductControl.CostEdit)
    }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract(),
        onResult = { result ->
            val resultCode = result.contents ?: ""
            id = resultCode
        }
    )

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
            product.copy(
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

        // CODIGO
        OutlinedTextField(
            value = id,
            onValueChange = { id = it },
            label = { Text("Código") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            trailingIcon = {
                Icon(
                    modifier = Modifier.clickable {
                        val scanOptions = ScanOptions().apply {
                            setBeepEnabled(true)
                            setCaptureActivity(CaptureActivityPortrait::class.java)
                            setOrientationLocked(false)
                        }
                        scanLauncher.launch(scanOptions)
                    },
                    imageVector = Icons.Filled.Scanner,
                    contentDescription = null
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )

        OutlinedTextField(
            value = branch,
            onValueChange = { branch = it },
            label = { Text("Marca") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )

        OutlinedTextField(
            value = article,
            onValueChange = { article = it },
            label = { Text("Artículo") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )

        OutlinedTextField(
            value = cost,
            onValueChange = {
                cost = it
                controlEdit = EditProductControl.CostEdit
            },
            label = { Text("Costo") },
            leadingIcon = { Icon(Icons.Filled.AttachMoney, null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )

        OutlinedTextField(
            value = gains,
            onValueChange = {
                gains = it
                controlEdit = EditProductControl.GainEdit
            },
            label = { Text("Ganancia") },
            leadingIcon = { Icon(Icons.Filled.Percent, null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )

        OutlinedTextField(
            value = price,
            onValueChange = {
                price = it
                controlEdit = EditProductControl.PriceEdit
            },
            label = { Text("Precio") },
            leadingIcon = { Icon(Icons.Filled.AttachMoney, null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )

        // -------- toggle --------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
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
                value = weight,
                onValueChange = { weight = it },
                label = { Text("Peso disponible (kg)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        } else {
            OutlinedTextField(
                value = stock,
                onValueChange = { stock = it },
                label = { Text("Stock") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
    }
}
