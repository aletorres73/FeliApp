package com.feliapp.ui.screens.stock.add

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.CaptureActivityPortrait
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.isValidForCreate
import com.feliapp.ui.screens.common.ProductForm
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewProductBottomSheet(
    onDismiss: () -> Unit,
    scope: CoroutineScope,
    availableProducts: List<Product>,
    suppliers: List<Supplier> = emptyList(),
    onSubmit: (info: Product, onEmptyField: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newProduct by remember { mutableStateOf(Product()) }
    var isFormValid by remember { mutableStateOf(false) }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract(),
        onResult = { result ->
            val code = result.contents ?: return@rememberLauncherForActivityResult
            newProduct = newProduct.copy(id = code)
        }
    )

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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // ---------- Fixed Header ----------
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = newProduct.article.ifBlank { "Nuevo producto" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (newProduct.id.isNotBlank()) "Cod: ${newProduct.id}" else "Completá la información para registrarlo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ---------- Scrollable Content ----------
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
            ) {
                // ---------- form ----------
                item {
                    ProductForm(
                        modifier = Modifier.fillMaxWidth(),
                        product = newProduct,
                        onChange = { newProduct = it },
                        availableProducts = availableProducts,
                        suppliers = suppliers,
                        onValidityChange = { isFormValid = it },
                        showScanner = true,
                        onScan = {
                            val options = ScanOptions().apply {
                                setBeepEnabled(true)
                                setCaptureActivity(CaptureActivityPortrait::class.java)
                                setOrientationLocked(false)
                            }
                            scanLauncher.launch(options)
                        }
                    )
                }

                // ---------- actions ----------
                item {
                    Spacer(Modifier.height(16.dp))

                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val now = System.currentTimeMillis()

                            val productToCreate = newProduct.copy(
                                createdAt = now,
                                updatedAt = now
                            )

                            onSubmit(productToCreate, false)

                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                            }
                        },
                        enabled = isFormValid && newProduct.isValidForCreate()
                    ) {
                        Text("Agregar producto")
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
        Spacer(Modifier.height(20.dp))
    }
}

