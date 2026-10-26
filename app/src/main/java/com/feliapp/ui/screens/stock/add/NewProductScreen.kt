package com.feliapp.ui.screens.stock.add

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.CaptureActivityPortrait
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.isValidForCreate
import com.feliapp.ui.screens.common.ProductForm
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewProductScreen(
    availableProducts: List<Product>,
    suppliers: List<Supplier> = emptyList(),
    onBackPressed: () -> Unit,
    onUploadImage: ((android.graphics.Bitmap, (String?) -> Unit) -> Unit)? = null,
    onSubmit: (info: Product) -> Unit
) {
    var newProduct by remember { mutableStateOf(Product()) }
    var isFormValid by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val lazyListState = rememberLazyListState()

    LaunchedEffect(lazyListState.isScrollInProgress) {
        if (lazyListState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract(),
        onResult = { result ->
            val code = result.contents ?: return@rememberLauncherForActivityResult
            newProduct = newProduct.copy(id = code)
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo producto") },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            // ---------- Fixed Header ----------
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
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
                state = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                        })
                    }
                    .pointerInput(Unit) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Move) {
                                    val hasDragged = event.changes.any { change ->
                                        change.pressed && change.positionChange()
                                            .getDistance() > touchSlop / 2f
                                    }
                                    if (hasDragged) {
                                        focusManager.clearFocus()
                                    }
                                }
                            }
                        }
                    },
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
                        onUploadImage = onUploadImage,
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

                            onSubmit(productToCreate)
                            onBackPressed()
                        },
                        enabled = isFormValid && newProduct.isValidForCreate()
                    ) {
                        Text("Agregar producto")
                    }

                    TextButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp),
                        onClick = onBackPressed
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }
}
