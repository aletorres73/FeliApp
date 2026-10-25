package com.feliapp.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.product.RotationSettings
import com.feliapp.ui.viewmodel.RotationSettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RotationSettingsScreen(
    viewModel: RotationSettingsViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val current by viewModel.settings.collectAsState()

    var analysisWindow by remember(current) { mutableStateOf(current.analysisWindowDays.toString()) }
    var inactivityDays by remember(current) { mutableStateOf(current.inactivityDays.toString()) }
    var highThreshold by remember(current) { mutableStateOf(current.highRotationThreshold.toString()) }
    var mediumThreshold by remember(current) { mutableStateOf(current.mediumRotationThreshold.toString()) }
    var targetDays by remember(current) { mutableStateOf(current.targetDaysOfStock.toString()) }
    var highDailyProfit by remember(current) {
        mutableStateOf(
            current.highDailyProfitThreshold.toInt().toString()
        )
    }
    var mediumDailyProfit by remember(current) {
        mutableStateOf(
            current.mediumDailyProfitThreshold.toInt().toString()
        )
    }
    var lowStock by remember(current) { mutableStateOf(current.lowStock.toString()) }
    var lowWeight by remember(current) { mutableStateOf(current.lowWeight.toString()) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Ajustes de Rotación y Stock") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Configura los parámetros para el cálculo del ritmo de ventas por día, ganancia esperada y la clasificación de rotación en el catálogo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Ventana de Análisis e Inactividad",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = analysisWindow,
                        onValueChange = { analysisWindow = it },
                        label = { Text("Ventana de análisis de ventas (Días)") },
                        supportingText = { Text("Límite de días para dividir las ventas históricas (Predeterminado: 30)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = inactivityDays,
                        onValueChange = { inactivityDays = it },
                        label = { Text("Período de inactividad sin ventas (Días)") },
                        supportingText = { Text("Si un producto supera estos días sin ventas, pasa a Baja Rotación (Predeterminado: 20)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Umbrales por Unidades/Día Vendidas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = highThreshold,
                        onValueChange = { highThreshold = it },
                        label = { Text("Mínimo ventas/día para Alta Rotación") },
                        supportingText = { Text("Ejemplo: 0.4 equivale a ~12 unidades o kg vendidas en el mes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = mediumThreshold,
                        onValueChange = { mediumThreshold = it },
                        label = { Text("Mínimo ventas/día para Demanda Media") },
                        supportingText = { Text("Ejemplo: 0.1 equivale a ~3 unidades o kg vendidas en el mes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Umbrales por Ganancia Diaria Generada ($)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = highDailyProfit,
                        onValueChange = { highDailyProfit = it },
                        label = { Text("Mínimo ganancia $/día para Alta Rotación") },
                        supportingText = { Text("Si un producto genera esta ganancia diaria o más, se marca como Alta Rotación (Predeterminado: $5000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = mediumDailyProfit,
                        onValueChange = { mediumDailyProfit = it },
                        label = { Text("Mínimo ganancia $/día para Demanda Media") },
                        supportingText = { Text("Si un producto genera esta ganancia diaria o más, pasa a Demanda Media (Predeterminado: $1500)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Proyección de Pedidos en Compras",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = targetDays,
                        onValueChange = { targetDays = it },
                        label = { Text("Días de venta proyectados a cubrir en reposición") },
                        supportingText = { Text("Días de ventas a reponer al cargar sugeridos en compras (Predeterminado: 14 días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Umbral de Alerta para Bajo Stock",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = lowStock,
                        onValueChange = { lowStock = it },
                        label = { Text("Límite de unidades para Bajo Stock (u)") },
                        supportingText = { Text("Si el stock es menor o igual a este valor (y mayor a 0), se marca como Bajo Stock (Predeterminado: 3)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = lowWeight,
                        onValueChange = { lowWeight = it },
                        label = { Text("Límite de kilogramos para Bajo Stock (kg)") },
                        supportingText = { Text("Si el peso es menor o igual a este valor (y mayor a 0), se marca como Bajo Stock (Predeterminado: 0.3 kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.resetToDefaults()
                        scope.launch {
                            snackbarHostState.showSnackbar("Valores predeterminados restablecidos")
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Restablecer")
                }

                Button(
                    onClick = {
                        val parsedWindow = analysisWindow.toIntOrNull() ?: 30
                        val parsedInactivity = inactivityDays.toIntOrNull() ?: 20
                        val parsedHigh = highThreshold.replace(',', '.').toFloatOrNull() ?: 0.4f
                        val parsedMedium = mediumThreshold.replace(',', '.').toFloatOrNull() ?: 0.1f
                        val parsedTargetDays = targetDays.toIntOrNull() ?: 14
                        val parsedHighDailyProfit =
                            highDailyProfit.replace(',', '.').toFloatOrNull() ?: 5000f
                        val parsedMediumDailyProfit =
                            mediumDailyProfit.replace(',', '.').toFloatOrNull() ?: 1500f
                        val parsedLowStock = lowStock.toIntOrNull() ?: 3
                        val parsedLowWeight = lowWeight.replace(',', '.').toFloatOrNull() ?: 0.3f

                        viewModel.saveSettings(
                            RotationSettings(
                                analysisWindowDays = parsedWindow,
                                inactivityDays = parsedInactivity,
                                highRotationThreshold = parsedHigh,
                                mediumRotationThreshold = parsedMedium,
                                targetDaysOfStock = parsedTargetDays,
                                highDailyProfitThreshold = parsedHighDailyProfit,
                                mediumDailyProfitThreshold = parsedMediumDailyProfit,
                                lowStock = parsedLowStock,
                                lowWeight = parsedLowWeight
                            )
                        )
                        onBack()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Guardar")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
