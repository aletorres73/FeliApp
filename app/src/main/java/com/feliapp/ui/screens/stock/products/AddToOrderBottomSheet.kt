package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToOrderBottomSheet(
    onDismiss: () -> Unit = {},
    isWeight: Boolean = true
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        modifier = Modifier.height(300.dp),
        onDismissRequest = {
            scope.launch {
                state.hide()
                onDismiss()
            }
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ) {
        val modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
        val alignment = Alignment.CenterHorizontally
        val arrangement = Arrangement.spacedBy(16.dp)

        if (!isWeight)
            SetQuantity(modifier, alignment, arrangement)
        else
            SetWeight(
                modifier = modifier,
                alignment = alignment,
                arrangement = arrangement
            )
    }
}

@Preview
@Composable
private fun AddToOrderBottomSheetPreview() {
    AddToOrderBottomSheet()
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SetQuantity(
    modifier: Modifier,
    alignment: Alignment.Horizontal,
    arrangement: Arrangement.Vertical
) {
    var quantity by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalAlignment = alignment,
        verticalArrangement = arrangement
    ) {
        Text("Ingresar cantidad", style = MaterialTheme.typography.titleMedium)
        Divider()
        Row(
            modifier = Modifier
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val width = 120.dp
            InputChip(
                shape = CircleShape,
                modifier = Modifier.width(width),
                selected = true,
                onClick = { if (quantity > 0) quantity -= 1 },
                label = {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.Remove, "minus item") }
                },
            )
            OutlinedTextField(
                singleLine = true,
                shape = CircleShape,
                readOnly = true,
                value = quantity.toString(),
                textStyle = TextStyle(
                    textAlign = TextAlign.Center,
                    fontSize = MaterialTheme.typography.titleMedium.fontSize
                ),
                onValueChange = {},
                modifier = Modifier.width(85.dp)
            )
            InputChip(
                shape = CircleShape,
                modifier = Modifier.width(width),
                selected = true,
                onClick = { quantity += 1 },
                label = {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.Add, "add item") }
                },
            )
        }
        Button(onClick = { /*TODO agregar cantidad*/ }, modifier = Modifier.fillMaxWidth()) {
            Text("Agregar")
        }
    }
}

@Composable
fun SetWeight(
    modifier: Modifier,
    alignment: Alignment.Horizontal,
    arrangement: Arrangement.Vertical
) {
    var weightInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalAlignment = alignment,
        verticalArrangement = arrangement
    ) {
        Text("Ingresar cantidad", style = MaterialTheme.typography.titleMedium)
        Divider()
        OutlinedTextField(
            shape = RoundedCornerShape(16.dp),
            value = weightInput,
            onValueChange = { newValue ->
                if (newValue.isEmpty() || newValue.split(".").size <= 2) {
                    weightInput = newValue
                }
            },
            modifier = Modifier.fillMaxWidth(),
            suffix = { Text("kg") },
            singleLine = true,
            textStyle = TextStyle(
                textAlign = TextAlign.Center,
                fontSize = MaterialTheme.typography.titleMedium.fontSize
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Button(
            onClick = { /*TODO agregar peso*/ }, modifier = Modifier.fillMaxWidth()
        ) {
            Text("Agregar")
        }
    }
}

