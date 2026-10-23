package com.feliapp.ui.screens.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.feliapp.domain.entities.UpdateState

@Composable
fun AppUpdateDialog(
    uiState: AppUpdateUiState,
    onStartDownload: () -> Unit,
    onDismiss: () -> Unit,
    onClearError: () -> Unit
) {
    if (uiState.shouldShowDialog) {
        val isForce = uiState.updateState == UpdateState.FORCE_UPDATE

        AlertDialog(
            onDismissRequest = {
                if (!isForce && !uiState.isDownloading) {
                    onDismiss()
                }
            },
            title = {
                Text(
                    text = if (isForce) "Actualización obligatoria" else "Nueva versión disponible"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isForce) {
                            "Tu versión actual ya no es compatible. Por favor, actualiza FeliApp para continuar utilizándola."
                        } else {
                            val versionLabel =
                                uiState.releaseConfig.versionName.ifBlank { "nueva versión" }
                            "Hay una nueva versión de FeliApp disponible para descargar ($versionLabel)."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )

                    val notes = uiState.releaseNotes.ifBlank { uiState.releaseConfig.releaseNotes }
                    if (notes.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Novedades:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = notes,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    if (uiState.errorMessage != null) {
                        Text(
                            text = uiState.errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (uiState.isDownloading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Descargando actualización...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !uiState.isDownloading,
                    onClick = {
                        onClearError()
                        onStartDownload()
                    }
                ) {
                    Text(
                        text = if (uiState.isDownloading) "Descargando..." else "Actualizar ahora"
                    )
                }
            },
            dismissButton = {
                if (!isForce) {
                    OutlinedButton(
                        enabled = !uiState.isDownloading,
                        onClick = onDismiss
                    ) {
                        Text("Más tarde")
                    }
                }
            }
        )
    }
}
