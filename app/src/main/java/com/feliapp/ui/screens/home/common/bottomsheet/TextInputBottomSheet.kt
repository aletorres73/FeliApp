package com.feliapp.ui.screens.home.common.bottomsheet

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

@Composable
fun TextInputBottomSheet(
    modifierTextField: Modifier = Modifier,
    textStyle: TextStyle = TextStyle(),
    onSubmit: (MutableMap<String, String>) -> Unit
) {
    var id by remember { mutableStateOf(TextFieldValue("")) }
    var branch by remember { mutableStateOf(TextFieldValue("")) }
    var article by remember { mutableStateOf(TextFieldValue("")) }
    var cost by remember { mutableStateOf(TextFieldValue("")) }
    var gains by remember { mutableStateOf(TextFieldValue("")) }
    var price by remember { mutableStateOf(TextFieldValue("")) }

    val textFields = listOf(
        "Codigo Producto" to id,
        "Marca" to branch,
    )

    textFields.forEach { (placeholder, state) ->
        OutlinedTextField(
            modifier = modifierTextField,
            textStyle = textStyle,
            value = state,
            onValueChange = { newValue ->
                when (placeholder) {
                    "Codigo Producto" -> id = newValue
                    "Marca" -> branch = newValue
                }
            },
            placeholder = { Text(text = placeholder) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
    }
    /*OutlinedTextField(
        modifier = modifierTextField,
        textStyle = textStyle,
        value = email,
        onValueChange = { email = it },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        placeholder = { Text(text = "E-mail") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Email,
                contentDescription = "Input Email"
            )
        }
    )
    OutlinedTextField(
        modifier = modifierTextField,
        textStyle = textStyle,
        value = phone,
        onValueChange = { phone = it },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        placeholder = { Text(text = "Teléfono") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = "Input Email"
            )
        }
    )
    OutlinedTextField(
        modifier = modifierTextField,
        textStyle = textStyle,
        value = birthday,
        onValueChange = { birthday = it },
        placeholder = { Text(text = "dd/MM/AA") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        trailingIcon = {
            Icon(
                imageVector = Icons.Filled.Cake,
                contentDescription = "Input Birthday"
            )
        }
    )*/
    Button(
        onClick = {
            val fields = mutableMapOf(
                "id" to id.text,
                "branch" to branch.text,
/*                "article" to article.text,
                "cost" to cost.text,
                "gains" to gains.text,
                "price" to price.text,*/
            )
            onSubmit(fields)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = "Agregar Producto")
    }
}


