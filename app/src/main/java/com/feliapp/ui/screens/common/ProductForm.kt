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

    val branchFocus = remember { FocusRequester() }
    val articleFocus = remember { FocusRequester() }
    val costFocus = remember { FocusRequester() }
    val gainsFocus = remember { FocusRequester() }
    val priceFocus = remember { FocusRequester() }
    val stockFocus = remember { FocusRequester() }
    val weightFocus = remember { FocusRequester() }

    var state by remember(product.id) {
        mutableStateOf(product.toFormState())
    }

    fun dispatch(event: ProductFormEvent) {
        state = state.reduce(event)

        state.toProductOrNull()?.let { validProduct ->
            onChange(validProduct)
        }
    }

    // ---------------- UI ----------------

    Column(modifier) {

        if (showScanner) {
            OutlinedTextField(
                modifier = modifier,
                value = state.id,
                onValueChange = {
                    dispatch(ProductFormEvent.IdChanged(it))
                },
                label = { Text("Código") },
                singleLine = true,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Scanner,
                        contentDescription = null,
                        modifier = Modifier.clickable {
                            onScan?.invoke(state.id)
                        }
                    )
                }
            )
        }

        OutlinedTextField(
            modifier = modifier
                .focusRequester(branchFocus),
            value = state.branch,
            onValueChange = {
                dispatch(ProductFormEvent.BranchChanged(it))
            },
            label = { Text("Marca") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { articleFocus.requestFocus() }
            )
        )

        OutlinedTextField(
            modifier = modifier
                .focusRequester(articleFocus),
            value = state.article,
            onValueChange = {
                dispatch(ProductFormEvent.ArticleChanged(it))
            },
            label = { Text("Artículo") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { costFocus.requestFocus() }
            )
        )

        OutlinedTextField(
            modifier = modifier
                .focusRequester(costFocus),
            value = state.cost,
            onValueChange = {
                dispatch(ProductFormEvent.CostChanged(it))
            },
            label = { Text("Costo") },
            prefix = { Text("$") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { gainsFocus.requestFocus() }
            )
        )

        OutlinedTextField(
            modifier = modifier
                .focusRequester(gainsFocus),
            value = state.gains,
            onValueChange = {
                dispatch(ProductFormEvent.GainsChanged(it))
            },
            label = { Text("Ganancia") },
            prefix = { Text("%") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { priceFocus.requestFocus() }
            )
        )

        OutlinedTextField(
            modifier = modifier
                .focusRequester(priceFocus),
            value = state.price,
            onValueChange = {
                dispatch(ProductFormEvent.PriceChanged(it))
            },
            label = { Text("Precio") },
            prefix = { Text("$") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = {
                    if (state.saleWeight) {
                        weightFocus.requestFocus()
                    } else {
                        stockFocus.requestFocus()
                    }
                }
            )
        )


        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Venta por peso")
            Switch(
                checked = state.saleWeight,
                onCheckedChange = {
                    dispatch(ProductFormEvent.SaleWeightChanged(it))
                }
            )
        }

        if (state.saleWeight) {
            OutlinedTextField(
                modifier = modifier
                    .focusRequester(weightFocus),
                value = state.weight,
                onValueChange = {
                    dispatch(ProductFormEvent.WeightChanged(it))
                },
                label = { Text("Peso disponible") },
                suffix = { Text("kg") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                )
            )
        } else {
            OutlinedTextField(
                modifier = modifier
                    .focusRequester(stockFocus),
                value = state.stock,
                onValueChange = {
                    dispatch(ProductFormEvent.StockChanged(it))
                },
                label = { Text("Stock") },
                suffix = { Text("unidades") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                )
            )
        }
    }
}
