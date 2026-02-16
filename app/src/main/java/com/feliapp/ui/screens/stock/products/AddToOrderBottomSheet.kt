package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddToOrderBottomSheet(
    onDismiss: () -> Unit = {},
    isWeight: Boolean = true,
    onConfirm: (Float) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        modifier = Modifier.imeNestedScroll(),
        onDismissRequest = {
            scope.launch {
                sheetState.hide()
                onDismiss()
            }
        },
        sheetState = sheetState
    ) {

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Agregar al pedido",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = if (isWeight) "Ingresá el peso" else "Ingresá la cantidad",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(24.dp))
            }

            item {
                if (isWeight) {
                    WeightSelector {
                        scope.launch {
                            onConfirm(it)
                            sheetState.hide()
                        }

                    }
                } else {
                    QuantitySelector {
                        scope.launch {
                            onConfirm(it.toFloat())
                            sheetState.hide()
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(12.dp))

                TextButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                    }
                ) {
                    Text("Cancelar")
                }
            }
        }
    }
}

@Preview
@Composable
private fun AddToOrderBottomSheetPreview() {
    AddToOrderBottomSheet()
}

@Composable
fun QuantitySelector(
    onConfirm: (Int) -> Unit
) {
    var quantity by remember { mutableIntStateOf(1) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {

            FilledTonalIconButton(
                onClick = { if (quantity > 1) quantity-- }
            ) {
                Icon(Icons.Default.Remove, null)
            }

            Text(
                text = quantity.toString(),
                style = MaterialTheme.typography.headlineMedium
            )

            FilledTonalIconButton(
                onClick = { quantity++ }
            ) {
                Icon(Icons.Default.Add, null)
            }
        }

        Spacer(Modifier.height(24.dp))

        FilledTonalButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onConfirm(quantity) }
        ) {
            Text("Aceptar")
        }
    }
}

@Composable
fun WeightSelector(
    onConfirm: (Float) -> Unit
) {
    var weightInput by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        OutlinedTextField(
            value = weightInput,
            onValueChange = { newValue ->
                if (newValue.isEmpty() || newValue.count { it == '.' } <= 1) {
                    weightInput = newValue
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            suffix = { Text("kg") },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                textAlign = TextAlign.Center,
                fontSize = MaterialTheme.typography.headlineSmall.fontSize
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(24.dp))

        FilledTonalButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onConfirm(weightInput.toFloatOrNull() ?: 0f) },
            enabled = weightInput.isNotBlank()
        ) {
            Text("Aceptar")
        }
    }
}

