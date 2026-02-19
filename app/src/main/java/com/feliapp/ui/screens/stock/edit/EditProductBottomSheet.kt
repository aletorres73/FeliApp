package com.feliapp.ui.screens.stock.edit

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.Product
import com.feliapp.ui.screens.common.ProductForm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProductBottomSheet(
    item: Product,
    onDismiss: () -> Unit,
    scope: CoroutineScope,
    onSubmit: (info: Product) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editedProduct by remember { mutableStateOf(item) }

    val formattedDate = remember(editedProduct.updatedAt) {
        if (editedProduct.updatedAt == 0L) "-"
        else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            .format(Date(editedProduct.updatedAt))
    }

    ModalBottomSheet(
        modifier = Modifier.imeNestedScroll(),
        sheetState = sheetState,
        onDismissRequest = {
            scope.launch {
                sheetState.hide()
                onDismiss()
            }
        }
    ) {

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {

            // ---------- header ----------
            item {
                Spacer(Modifier.height(8.dp))

                Text(
                    text = editedProduct.article,
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "Cod: ${editedProduct.id}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(16.dp))
            }

            // ---------- form ----------
            item {
                /* EditInfoProduct(
                     item = editedProduct,
                     modifier = Modifier
                         .fillMaxWidth()
                         .padding(vertical = 4.dp),
                     textStyle = LocalTextStyle.current,
                     onChange = { editedProduct = it }
                 )*/
                ProductForm(
                    modifier = Modifier.fillMaxWidth(),
                    product = editedProduct,
                    onChange = { editedProduct = it },
                    showScanner = false,
                )
            }

            // ---------- timestamp ----------
            item {
                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Actualizado: $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ---------- actions ----------
            item {
                Spacer(Modifier.height(16.dp))

                FilledTonalButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val now = System.currentTimeMillis()
                        val updated = editedProduct.copy(updatedAt = now)

                        // actualiza UI inmediatamente
                        editedProduct = updated

                        onSubmit(updated)
                    }
                ) {
                    Text("Guardar cambios")
                }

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
fun EditProductBottomSheetPreview() {
    EditProductBottomSheet(
        item = Product(
            id = "1",
            branch = "Coca Cola",
            article = "Coca Cola 2.25L",
            cost = 1500f,
            gains = 10f,
            price = 1650f,
            stock = 10,
            active = true,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            quantitySold = 1,
        ),
        onDismiss = {},
        scope = rememberCoroutineScope(),
        onSubmit = {}
    )
}
