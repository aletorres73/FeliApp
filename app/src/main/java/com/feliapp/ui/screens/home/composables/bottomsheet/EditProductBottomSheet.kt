package com.feliapp.ui.screens.home.composables.bottomsheet

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feliapp.data.model.Product
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProductBottomSheet(
    item: Product,
    onDismiss: () -> Unit,
    scope: CoroutineScope,
    onSubmit: (info: Map<String, String>, onEmptyField: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        modifier = Modifier
            .fillMaxSize()
            .imeNestedScroll(),
        sheetState = sheetState,
        onDismissRequest = {
            scope.launch {
                sheetState.hide()
                onDismiss()
            }
        }
    ) {
        val modifierTextField = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)

        val textStyle = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp
        )
        LazyColumn(
            modifier = Modifier
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Text(
                    text = "Editar info de producto.",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(12.dp)
                )
                EditInfoProduct(
                    item = item,
                    modifier = modifierTextField,
                    textStyle = textStyle,
                    onSubmit = { info ->
                        val emptyFields = info.filterValues { it.isEmpty() }
                        if (emptyFields.isEmpty()) {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onSubmit(info, false)
                            }
                        } else {
                            onSubmit(emptyFields, true)
                        }
                    }
                )
            }
        }
    }
}

@Preview
@Composable
fun EditProductPreview() {
    val item = Product(
        id = 123456789,
        branch = "Coca Cola",
        article = "Botella 2L",
        cost = 3000.0f,
        gains = 30f,
        price = 3900.0f
    )
    EditProductBottomSheet(
        item = item,
        onDismiss = {},
        scope = rememberCoroutineScope(),
        onSubmit = { info, onEmptyField ->
            if (onEmptyField) {
                println("Campos vacios: $info")
            } else {
                println("Campos llenos: $info")
            }
        }

    )
}
