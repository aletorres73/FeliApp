package com.feliapp.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.AppNotification
import com.feliapp.ui.viewmodel.FinanceViewModel

@Composable
fun NotificationsScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    FinancePage("Notificaciones", onBack) { modifier ->
        LazyColumn(
            modifier = modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FinanceFeedback(state)
                if (state.notifications.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Eliminar todas")
                    }
                }
            }
            if (state.notifications.isEmpty() && !state.isLoading) item { Text("No hay notificaciones.") }
            items(state.notifications, key = AppNotification::id) { notification ->
                NotificationCard(
                    notification = notification,
                    onRead = { viewModel.markNotificationRead(notification.id) },
                    onDelete = { viewModel.deleteNotification(notification.id) }
                )
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Eliminar notificaciones") },
            text = { Text("Se eliminar?n todas las notificaciones de la colecci?n.") },
            confirmButton = {
                TextButton(enabled = !state.isActionInProgress, onClick = {
                    confirmClear = false
                    viewModel.clearNotifications()
                }) { Text("Eliminar todo") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun NotificationCard(
    notification: AppNotification,
    onRead: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(notification.type.label, style = MaterialTheme.typography.labelLarge)
                Text(dateTime(notification.createdAt), style = MaterialTheme.typography.bodySmall)
            }
            Text(notification.title, style = MaterialTheme.typography.titleMedium)
            Text(notification.message)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!notification.read) TextButton(onClick = onRead) { Text("Marcar le?da") }
                TextButton(onClick = onDelete) { Text("Eliminar") }
            }
        }
    }
}
