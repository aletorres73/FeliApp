package com.feliapp.ui.screens.flyers

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.feliapp.domain.model.product.Product

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlyerPreviewDialog(
    selectedProducts: List<Product>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var titleInput by remember { mutableStateOf("¡SÚPER OFERTAS DEL DÍA!") }
    var subtitleInput by remember { mutableStateOf("¡Hasta agotar stock! Válido en efectivo") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Vista Previa de Flyer") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Cerrar"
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
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Inputs for Title & Subtitle
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Título del Flyer") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = subtitleInput,
                    onValueChange = { subtitleInput = it },
                    label = { Text("Subtítulo / Aclaración") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )

                // Flyer Live Preview Container (Aspect Ratio 9:16)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(9f / 16f)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    FlyerStoryTemplate(
                        title = titleInput,
                        subtitle = subtitleInput,
                        products = selectedProducts
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Actions: Share & Download
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val bitmap = FlyerExporter.generateFlyerBitmap(
                                context = context,
                                widthPx = 1080,
                                heightPx = 1920
                            ) {
                                FlyerStoryTemplate(
                                    title = titleInput,
                                    subtitle = subtitleInput,
                                    products = selectedProducts
                                )
                            }
                            val success = FlyerExporter.saveToGallery(context, bitmap)
                            if (success) {
                                Toast.makeText(
                                    context,
                                    "Guardado en la Galería",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Error al guardar imagen",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Guardar")
                    }

                    Button(
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        onClick = {
                            val bitmap = FlyerExporter.generateFlyerBitmap(
                                context = context,
                                widthPx = 1080,
                                heightPx = 1920
                            ) {
                                FlyerStoryTemplate(
                                    title = titleInput,
                                    subtitle = subtitleInput,
                                    products = selectedProducts
                                )
                            }
                            FlyerExporter.shareFlyer(context, bitmap)
                        }
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Compartir", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
