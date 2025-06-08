package com.feliapp.ui.screens.home.add

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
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
import com.feliapp.CaptureActivityPortrait
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.util.Locale

fun getPrice(cost: TextFieldValue, gains: TextFieldValue): TextFieldValue {
    val costValue = cost.text.toDoubleOrNull() ?: 0.0
    val gainsValue = gains.text.toDoubleOrNull() ?: 0.0
    val price = costValue * (1 + gainsValue / 100)
    return TextFieldValue(text = String.format(Locale.US, "%.2f", price))
}


@Composable
fun TextInputBottomSheet(
    modifier: Modifier = Modifier,
    textStyle: TextStyle = TextStyle(),
    onSubmit: (MutableMap<String, String>) -> Unit
) {
    var id by remember { mutableStateOf(TextFieldValue("")) }
    var branch by remember { mutableStateOf(TextFieldValue("")) }
    var article by remember { mutableStateOf(TextFieldValue("")) }
    var cost by remember { mutableStateOf(TextFieldValue("")) }
    var gains by remember { mutableStateOf(TextFieldValue("")) }
    var price by remember { mutableStateOf(TextFieldValue("")) }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract(),
        onResult = { result ->
            val resultCode = result.contents ?: "No hay resultado"
            Log.i("ScanCodeScreen", "resultCode: $resultCode")
            id = TextFieldValue(resultCode)
        }
    )

    fun updatePrice() {
        price = getPrice(cost, gains)
    }
    LaunchedEffect(cost, gains) {
        updatePrice()
    }
    val textFields = listOf(
        "Código" to id,
        "Marca" to branch,
        "Artículo" to article,
        "Costo" to cost,
        "Ganancia" to gains,
        "Precio" to price
    )

    fun checkPlaceholder(value: String) =
        value == "Precio" || value == "Ganancia" || value == "Costo"

    fun checkDataNotChanged(): Boolean {
        return id.text == "" &&
                branch.text == "" &&
                article.text == "" &&
                cost.text == "" &&
                gains.text == ""
    }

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
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    if (placeholder == "Código") {
                        Icon(
                            modifier = Modifier
                                .size(24.dp)
                                .shadow(8.dp, CircleShape)
                                .clickable {
                                    val scanOptions = ScanOptions().apply {
                                        setBeepEnabled(true)
                                        setCaptureActivity(CaptureActivityPortrait::class.java)
                                        setOrientationLocked(false)
                                    }
                                    scanLauncher.launch(scanOptions)
                                },
                            imageVector = Icons.Filled.Scanner,
                            contentDescription = "scan code"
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
            Text(text = "Agregar Producto")
        }
    }
}