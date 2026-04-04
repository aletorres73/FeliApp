package com.feliapp.ui.screens.common


import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.ProductFormEvent
import com.feliapp.domain.model.product.reduce
import com.feliapp.domain.model.product.toFormState
import com.feliapp.domain.model.product.toProductOrNull

@Composable
fun ProductForm(
    product: Product,
    modifier: Modifier = Modifier,
    showScanner: Boolean = false,
    onScan: ((String) -> Unit)? = null,
    onChange: (Product) -> Unit
) {
    val focusManager = LocalFocusManager.current

    // 1. Centralizamos los FocusRequesters en un remember para evitar recrearlos
    val fr = remember {
        object {
            val branch = FocusRequester()
            val article = FocusRequester()
            val cost = FocusRequester()
            val gains = FocusRequester()
            val price = FocusRequester()
            val stock = FocusRequester()
            val weight = FocusRequester()
        }
    }

    // 2. Estado local: Se reinicia solo si cambia el ID del producto
    var state by remember(product.id) {
        mutableStateOf(product.toFormState())
    }

    // 3. Función Dispatch: Garantiza actualización local y notificación al padre
    fun dispatch(event: ProductFormEvent) {
        val newState = state.reduce(event)
        state = newState // Actualiza UI inmediatamente
        Log.i("FeliAppOnly", "ProductForm --- dispatch: $newState")
        // Intentamos convertir a modelo de dominio y notificar al padre
        newState.toProductOrNull()?.let { updatedProduct ->
            onChange(updatedProduct)
            Log.i("FeliAppOnly", "ProductForm --- onChange: $updatedProduct")
        } ?: Log.e("FeliAppOnly", "ProductForm --- null product")
    }

    // Usamos un Modifier base para los campos para evitar problemas de herencia
    val fieldModifier = Modifier.fillMaxWidth()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        if (showScanner) {
            OutlinedTextField(
                modifier = fieldModifier,
                value = state.id,
                onValueChange = { dispatch(ProductFormEvent.IdChanged(it)) },
                label = { Text("Código") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { onScan?.invoke(state.id) }) {
                        Icon(Icons.Filled.Scanner, contentDescription = "Escanear")
                    }
                }
            )
        }

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.branch),
            value = state.branch,
            onValueChange = { dispatch(ProductFormEvent.BranchChanged(it)) },
            label = { Text("Marca") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { fr.article.requestFocus() })
        )

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.article),
            value = state.article,
            onValueChange = { dispatch(ProductFormEvent.ArticleChanged(it)) },
            label = { Text("Artículo") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { fr.cost.requestFocus() })
        )

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.cost),
            value = state.cost,
            onValueChange = { dispatch(ProductFormEvent.CostChanged(it)) },
            label = { Text("Costo") },
            prefix = { Text("$") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { fr.gains.requestFocus() })
        )

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.gains),
            value = state.gains,
            onValueChange = { dispatch(ProductFormEvent.GainsChanged(it)) },
            label = { Text("Ganancia") },
            prefix = { Text("%") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { fr.price.requestFocus() })
        )

        OutlinedTextField(
            modifier = fieldModifier.focusRequester(fr.price),
            value = state.price,
            onValueChange = { dispatch(ProductFormEvent.PriceChanged(it)) },
            label = { Text("Precio") },
            prefix = { Text("$") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = {
                    if (state.saleWeight) fr.weight.requestFocus() else fr.stock.requestFocus()
                }
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Venta por peso")
            Switch(
                checked = state.saleWeight,
                onCheckedChange = { dispatch(ProductFormEvent.SaleWeightChanged(it)) }
            )
        }

        if (state.saleWeight) {
            OutlinedTextField(
                modifier = fieldModifier.focusRequester(fr.weight),
                value = state.weight,
                onValueChange = { dispatch(ProductFormEvent.WeightChanged(it)) },
                label = { Text("Peso disponible") },
                suffix = { Text("kg") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                singleLine = true,
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    dispatch(ProductFormEvent.WeightChanged(state.weight))
                })
            )
        } else {
            OutlinedTextField(
                modifier = fieldModifier.focusRequester(fr.stock),
                value = state.stock,
                onValueChange = { dispatch(ProductFormEvent.StockChanged(it)) },
                label = { Text("Stock") },
                suffix = { Text("unidades") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                singleLine = true,
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
        }
    }
}