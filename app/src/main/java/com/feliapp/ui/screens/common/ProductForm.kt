package com.feliapp.ui.screens.common

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.feliapp.domain.entities.toDoubleSafe
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.ProductFormEvent
import com.feliapp.domain.model.product.reduce
import com.feliapp.domain.model.product.toFormState
import com.feliapp.domain.model.product.toProductOrNull
import com.feliapp.domain.model.product.toProductPartial
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ProductForm(
    product: Product,
    modifier: Modifier = Modifier,
    showScanner: Boolean = false,
    availableProducts: List<Product> = emptyList(),
    suppliers: List<Supplier> = emptyList(),
    onScan: ((String) -> Unit)? = null,
    onUploadImage: ((android.graphics.Bitmap, (String?) -> Unit) -> Unit)? = null,
    onValidityChange: (Boolean) -> Unit = {},
    onChange: (Product) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    var isUploadingImage by remember { mutableStateOf(false) }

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

    var state by remember(product.id, product.imageUrl) {
        mutableStateOf(product.toFormState())
    }
    var showParentBottomSheet by remember(product.id) { mutableStateOf(false) }
    var comboMenuExpanded by remember(product.id) { mutableStateOf(false) }

    LaunchedEffect(product.imageUrl) {
        if (product.imageUrl != state.imageUrl) {
            state = state.copy(imageUrl = product.imageUrl)
        }
    }

    LaunchedEffect(state) {
        onValidityChange(state.toProductOrNull() != null)
    }

    fun dispatch(event: ProductFormEvent) {
        val newState = state.reduce(event)
        state = newState
        onValidityChange(newState.toProductOrNull() != null)
        onChange(newState.toProductPartial())
    }

    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }

    fun processImageUri(uri: Uri) {
        if (onUploadImage != null) {
            isUploadingImage = true
            try {
                val bitmap = ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(
                        context.contentResolver,
                        uri
                    )
                )
                onUploadImage(bitmap) { uploadedUrl ->
                    isUploadingImage = false
                    if (uploadedUrl != null) {
                        dispatch(ProductFormEvent.ImageUrlChanged(uploadedUrl))
                    }
                }
            } catch (_: Exception) {
                isUploadingImage = false
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            processImageUri(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraTempUri != null) {
            processImageUri(cameraTempUri!!)
        }
    }

    fun launchCamera() {
        try {
            val photoFile = java.io.File.createTempFile("product_photo_", ".jpg", context.cacheDir)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            cameraTempUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error al abrir la cámara", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(context, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
        }
    }

    fun takePhotoWithCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val cardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ----- 0. Foto del Producto -----
        Card(
            colors = cardColors,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Foto del Producto (Fondo Transparente ML Kit)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isUploadingImage) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }

                if (!state.imageUrl.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.size(80.dp)
                        ) {
                            AsyncImage(
                                model = state.imageUrl,
                                contentDescription = "Foto del producto",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Imagen en WebP con transparencia",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { takePhotoWithCamera() },
                                    enabled = !isUploadingImage
                                ) {
                                    Icon(
                                        Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cámara")
                                }
                                TextButton(
                                    onClick = { imagePickerLauncher.launch("image/*") },
                                    enabled = !isUploadingImage
                                ) {
                                    Icon(
                                        Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Galería")
                                }
                                IconButton(
                                    onClick = { dispatch(ProductFormEvent.ImageUrlChanged(null)) },
                                    enabled = !isUploadingImage
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Quitar foto",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Agrega una foto desde la cámara o la galería. La IA removerá el fondo automáticamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { takePhotoWithCamera() },
                                enabled = !isUploadingImage,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.PhotoCamera,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Cámara")
                            }
                            OutlinedButton(
                                onClick = { imagePickerLauncher.launch("image/*") },
                                enabled = !isUploadingImage,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Galería")
                            }
                        }
                    }
                }
            }
        }

        // ----- 1. Identificación y Datos Básicos -----
        Card(
            colors = cardColors,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "1. Datos Básicos",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (showScanner) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.id,
                        onValueChange = { dispatch(ProductFormEvent.IdChanged(it)) },
                        label = { Text("Código de barras / ID") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { fr.branch.requestFocus() }),
                        trailingIcon = {
                            IconButton(onClick = { onScan?.invoke(state.id) }) {
                                Icon(Icons.Filled.Scanner, contentDescription = "Escanear")
                            }
                        }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(fr.branch),
                        value = state.branch,
                        onValueChange = { dispatch(ProductFormEvent.BranchChanged(it)) },
                        label = { Text("Marca") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { fr.article.requestFocus() })
                    )

                    OutlinedTextField(
                        modifier = Modifier
                            .weight(1.5f)
                            .focusRequester(fr.article),
                        value = state.article,
                        onValueChange = { dispatch(ProductFormEvent.ArticleChanged(it)) },
                        label = { Text("Artículo / Descripción") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { fr.cost.requestFocus() })
                    )
                }
            }
        }

        // ----- 2. Precios y Márgenes -----
        Card(
            colors = cardColors,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocalOffer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "2. Estructura de Precios",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(fr.cost),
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
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(fr.gains),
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
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(fr.price),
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
                }

                val costVal = state.cost.toDoubleSafe() ?: 0.0
                val priceVal = state.price.toDoubleSafe() ?: 0.0
                val profitVal = priceVal - costVal
                val salesMarginPercent = if (priceVal > 0.0 && profitVal > 0.0) {
                    (profitVal / priceVal) * 100.0
                } else {
                    0.0
                }

                if (priceVal > 0.0 && costVal > 0.0) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Margen de Venta Real:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${
                                    "%.2f".format(
                                        Locale.US,
                                        salesMarginPercent
                                    )
                                }% sobre precio (+$${
                                    "%.2f".format(
                                        Locale.US,
                                        profitVal
                                    )
                                }/u)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // ----- Precios Especiales por Cantidad / Volumen -----
        Card(
            colors = cardColors,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Precios Especiales por Cantidad / Volumen",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { dispatch(ProductFormEvent.AddVolumePriceScale) }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Agregar escala")
                    }
                }

                if (state.volumePrices.isEmpty()) {
                    Text(
                        text = "No hay escalas configuradas. Haz clic en '+ Agregar escala' para definir precios por volumen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val unitLabel = if (state.saleWeight) "kg" else "uds"
                    val qtyKeyboardType =
                        if (state.saleWeight) KeyboardType.Decimal else KeyboardType.Number

                    state.volumePrices.forEachIndexed { index, scale ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.extraSmall
                                    ) {
                                        Text(
                                            text = "Escala #${index + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(
                                                horizontal = 8.dp,
                                                vertical = 3.dp
                                            )
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            dispatch(
                                                ProductFormEvent.RemoveVolumePriceScale(index)
                                            )
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Eliminar escala",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledIconButton(
                                        onClick = {
                                            val delta = if (state.saleWeight) -0.5 else -1.0
                                            dispatch(
                                                ProductFormEvent.StepVolumePriceFromQuantity(
                                                    index,
                                                    delta
                                                )
                                            )
                                        },
                                        modifier = Modifier.size(32.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = "Disminuir cantidad",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    OutlinedTextField(
                                        modifier = Modifier.weight(1f),
                                        value = scale.fromQuantity,
                                        onValueChange = {
                                            dispatch(
                                                ProductFormEvent.VolumePriceFromQuantityChanged(
                                                    index,
                                                    it
                                                )
                                            )
                                        },
                                        label = { Text("A partir de ($unitLabel)") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.medium,
                                        textStyle = LocalTextStyle.current.copy(
                                            textAlign = TextAlign.Center,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = qtyKeyboardType,
                                            imeAction = ImeAction.Next
                                        )
                                    )

                                    FilledIconButton(
                                        onClick = {
                                            val delta = if (state.saleWeight) 0.5 else 1.0
                                            dispatch(
                                                ProductFormEvent.StepVolumePriceFromQuantity(
                                                    index,
                                                    delta
                                                )
                                            )
                                        },
                                        modifier = Modifier.size(32.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Aumentar cantidad",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        modifier = Modifier.weight(1f),
                                        value = scale.gains,
                                        onValueChange = {
                                            dispatch(
                                                ProductFormEvent.VolumePriceGainsChanged(
                                                    index,
                                                    it
                                                )
                                            )
                                        },
                                        label = { Text("Margen") },
                                        prefix = { Text("%") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.medium,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Next
                                        )
                                    )

                                    OutlinedTextField(
                                        modifier = Modifier.weight(1f),
                                        value = scale.specialPrice,
                                        onValueChange = {
                                            dispatch(
                                                ProductFormEvent.VolumePriceSpecialPriceChanged(
                                                    index,
                                                    it
                                                )
                                            )
                                        },
                                        label = { Text("Precio esp. u.") },
                                        prefix = { Text("$") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.medium,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Done
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ----- 3. Datos de Compra y Bulto -----
        Card(
            colors = cardColors,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.ShoppingBag,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "3. Datos de Compra y Bulto",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        modifier = Modifier.weight(1f),
                        value = state.unitsPerBulk,
                        onValueChange = { dispatch(ProductFormEvent.UnitsPerBulkChanged(it)) },
                        label = { Text("Unidades por bulto") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        singleLine = true
                    )
                    OutlinedTextField(
                        modifier = Modifier.weight(1f),
                        value = state.bulkCost,
                        onValueChange = { dispatch(ProductFormEvent.BulkCostChanged(it)) },
                        label = { Text("Costo del bulto") },
                        prefix = { Text("$") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        singleLine = true
                    )
                }
            }
        }

        // ----- 4. Inventario y Venta -----
        Card(
            colors = cardColors,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Inventory2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "4. Inventario y Venta",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Venta por peso (al gramo/kg)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = state.saleWeight,
                        onCheckedChange = { dispatch(ProductFormEvent.SaleWeightChanged(it)) }
                    )
                }

                if (state.saleWeight) {
                    OutlinedTextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(fr.weight),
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(fr.stock),
                        value = state.stock,
                        onValueChange = { dispatch(ProductFormEvent.StockChanged(it)) },
                        label = { Text("Stock disponible") },
                        suffix = { Text("unidades") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        singleLine = true,
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Mercadería indispensable",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = state.isEssential,
                        onCheckedChange = { dispatch(ProductFormEvent.IsEssentialChanged(it)) }
                    )
                }

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = state.minStockText,
                    onValueChange = { dispatch(ProductFormEvent.MinStockChanged(it)) },
                    label = { Text("Stock mínimo personalizado (opcional)") },
                    suffix = { Text(if (state.saleWeight) "kg" else "u.") },
                    placeholder = { Text("Usar umbral global") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (state.saleWeight) KeyboardType.Decimal else KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    singleLine = true,
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )

                Text(
                    "Fecha de Vencimiento",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val expirationText = state.expirationDate?.let {
                    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))
                } ?: "Sin fecha de vencimiento"

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            expirationText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row {
                        TextButton(onClick = {
                            val calendar = Calendar.getInstance().apply {
                                state.expirationDate?.let { timeInMillis = it }
                            }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    val selected = Calendar.getInstance().apply {
                                        clear()
                                        set(year, month, day, 0, 0, 0)
                                    }
                                    dispatch(
                                        ProductFormEvent.ExpirationDateChanged(selected.timeInMillis)
                                    )
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }) { Text("Elegir") }
                        if (state.expirationDate != null) {
                            TextButton(onClick = {
                                dispatch(
                                    ProductFormEvent.ExpirationDateChanged(
                                        null
                                    )
                                )
                            }) {
                                Text("Quitar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // ----- 5. Jerarquía de Productos -----
        Card(
            colors = cardColors,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "5. Jerarquía de Productos",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Es producto padre (variación principal)",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = state.isParent,
                        onCheckedChange = { dispatch(ProductFormEvent.IsParentChanged(it)) }
                    )
                }

                if (!state.isParent) {
                    val parentOptions = remember(availableProducts, state.id) {
                        availableProducts.filter {
                            it.id != state.id && it.parentId.isNullOrBlank()
                        }
                    }
                    val selectedParent = remember(availableProducts, state.parentId) {
                        availableProducts.firstOrNull { it.id == state.parentId }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Producto padre vinculado",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (selectedParent != null) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedParent.article.ifBlank { "Sin descripción" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Código: ${selectedParent.id}${if (selectedParent.branch.isNotBlank()) " · ${selectedParent.branch}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        TextButton(onClick = { showParentBottomSheet = true }) {
                                            Text("Cambiar")
                                        }
                                        IconButton(onClick = {
                                            dispatch(
                                                ProductFormEvent.ParentIdChanged(
                                                    "",
                                                    null
                                                )
                                            )
                                        }) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Desvincular padre",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = state.parentId,
                                onValueChange = { inputId ->
                                    val parent =
                                        availableProducts.firstOrNull { it.id == inputId.trim() }
                                    dispatch(ProductFormEvent.ParentIdChanged(inputId, parent))
                                },
                                label = { Text("ID del producto padre (opcional)") },
                                placeholder = { Text("Escribe el ID o busca en el inventario") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                trailingIcon = {
                                    IconButton(onClick = { showParentBottomSheet = true }) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = "Buscar producto padre",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            )

                            if (parentOptions.isNotEmpty()) {
                                TextButton(
                                    onClick = { showParentBottomSheet = true },
                                    modifier = Modifier.align(Alignment.Start)
                                ) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Elegir producto padre existente")
                                }
                            }
                        }
                    }

                    if (showParentBottomSheet) {
                        ParentProductSelectBottomSheet(
                            products = parentOptions,
                            selectedParentId = state.parentId,
                            onParentSelected = { parent ->
                                dispatch(ProductFormEvent.ParentIdChanged(parent.id, parent))
                            },
                            onClearParent = {
                                dispatch(ProductFormEvent.ParentIdChanged("", null))
                            },
                            onDismiss = { showParentBottomSheet = false }
                        )
                    }
                    if (state.parentId.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Stock vinculado al padre",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = state.stockLinked,
                                onCheckedChange = {
                                    dispatch(
                                        ProductFormEvent.StockLinkedChanged(it)
                                    )
                                }
                            )
                        }
                        if (state.stockLinked) {
                            OutlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = state.conversionFactor,
                                onValueChange = {
                                    dispatch(
                                        ProductFormEvent.ConversionFactorChanged(
                                            it
                                        )
                                    )
                                },
                                label = { Text("Factor de conversión") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                singleLine = true
                            )
                        }
                    }
                }
            }
        }

        // ----- 6. Combo -----
        Card(
            colors = cardColors,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "6. Configuración de Combo / Pack",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Es un producto combo / pack",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = state.isCombo,
                        onCheckedChange = { dispatch(ProductFormEvent.IsComboChanged(it)) }
                    )
                }

                if (state.isCombo) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.comboProductIdInput,
                        onValueChange = { dispatch(ProductFormEvent.ComboProductIdChanged(it)) },
                        label = { Text("ID del producto componente") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        singleLine = true
                    )
                    val componentOptions = availableProducts.filter { it.id != state.id }
                    if (componentOptions.isNotEmpty()) {
                        Column {
                            TextButton(onClick = { comboMenuExpanded = true }) {
                                Text("Elegir componente del inventario")
                            }
                            DropdownMenu(
                                expanded = comboMenuExpanded,
                                onDismissRequest = { comboMenuExpanded = false }
                            ) {
                                componentOptions.forEach { component ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${component.article} · $${
                                                    "%.2f".format(
                                                        Locale.US,
                                                        component.price
                                                    )
                                                }"
                                            )
                                        },
                                        onClick = {
                                            dispatch(
                                                ProductFormEvent.ComboProductIdChanged(
                                                    component.id
                                                )
                                            )
                                            dispatch(
                                                ProductFormEvent.ComboPriceChanged(
                                                    "%.2f".format(
                                                        Locale.US,
                                                        component.price
                                                    )
                                                )
                                            )
                                            comboMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = state.comboQuantityInput,
                            onValueChange = { dispatch(ProductFormEvent.ComboQuantityChanged(it)) },
                            label = { Text("Cantidad") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            singleLine = true
                        )
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = state.comboPriceInput,
                            onValueChange = { dispatch(ProductFormEvent.ComboPriceChanged(it)) },
                            label = { Text("Precio componente") },
                            prefix = { Text("$") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            singleLine = true
                        )
                    }
                    val selectedComponent =
                        availableProducts.firstOrNull { it.id == state.comboProductIdInput }
                    val componentQuantity = state.comboQuantityInput.toIntOrNull()
                    val componentPrice = state.comboPriceInput.toDoubleSafe()
                    Button(
                        onClick = { dispatch(ProductFormEvent.AddComboComponent) },
                        enabled = selectedComponent != null && selectedComponent.id != state.id &&
                                componentQuantity != null && componentQuantity > 0 && componentPrice != null && componentPrice >= 0.0
                    ) { Text("Agregar componente al combo") }

                    state.comboComponents.forEachIndexed { index, component ->
                        val componentName =
                            availableProducts.firstOrNull { it.id == component.productId }?.article
                                ?: component.productId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "$componentName x ${component.quantity} · $${
                                    "%.2f".format(
                                        Locale.US,
                                        component.priceCombo
                                    )
                                }",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TextButton(onClick = {
                                dispatch(
                                    ProductFormEvent.RemoveComboComponent(
                                        index
                                    )
                                )
                            }) {
                                Text("Quitar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // ----- 7. Historial y Auditoría (Solo Lectura) -----
        val matchedSupplier = suppliers.firstOrNull { it.id == state.lastSupplierId }
        val displaySupplierName = when {
            matchedSupplier != null -> matchedSupplier.name
            state.lastSupplierId.isNotBlank() && !state.lastSupplierId.matches(Regex("^[a-zA-Z0-9]{15,}$")) -> state.lastSupplierId
            state.lastSupplierId.isNotBlank() -> "Proveedor registrado"
            else -> null
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Información de Auditoría e Historial",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (displaySupplierName != null) {
                    Text(
                        text = "Último proveedor: $displaySupplierName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                product.previousCost?.let { cost ->
                    Text(
                        text = "Costo anterior: $${"%.2f".format(Locale.US, cost)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                product.costUpdatedAt?.let { timestamp ->
                    Text(
                        text = "Costo actualizado: ${
                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(
                                Date(timestamp)
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                product.lastSoldAt?.let { timestamp ->
                    Text(
                        text = "Última venta: ${
                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(
                                Date(timestamp)
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.toProductOrNull() == null) {
            Text(
                "Revisa los campos: precios y cantidades deben ser válidos; combos y relaciones deben estar completos.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
