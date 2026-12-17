package com.feliapp.ui.screens.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.AppNotification
import com.feliapp.domain.model.finance.AppNotificationType
import com.feliapp.ui.viewmodel.FinanceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onActionRoute: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }
    var webOnlyNotice by remember { mutableStateOf<String?>(null) }

    // Filter states
    var filterUnreadOnly by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf<AppNotificationType?>(null) }

    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    val notifications = state.notifications
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    val filteredNotifications = remember(notifications, filterUnreadOnly, selectedType) {
        notifications.filter { notification ->
            (!filterUnreadOnly || !notification.read) &&
                    (selectedType == null || notification.type == selectedType)
        }
    }

    FinancePage(
        title = "Notificaciones",
        onBack = onBack,
        actions = {
            if (notifications.isNotEmpty()) {
                IconButton(onClick = { confirmClear = true }) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Eliminar todas las notificaciones",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    ) { modifier ->
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinanceFeedback(state)

                // Resumen superior y boton de marcar todas como leídas
                if (notifications.isNotEmpty()) {
                    NotificationHeaderSummary(
                        totalCount = notifications.size,
                        unreadCount = unreadCount,
                        onMarkAllRead = {
                            notifications.filter { !it.read }.forEach { notification ->
                                viewModel.markNotificationRead(notification.id)
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }

                // Chips de filtrado
                NotificationFilterBar(
                    filterUnreadOnly = filterUnreadOnly,
                    onToggleUnreadOnly = { filterUnreadOnly = !filterUnreadOnly },
                    selectedType = selectedType,
                    onSelectType = { selectedType = if (selectedType == it) null else it }
                )
            }

            if (filteredNotifications.isEmpty() && !state.isLoading) {
                item {
                    EmptyNotificationsView(
                        isFiltered = filterUnreadOnly || selectedType != null
                    )
                }
            }

            items(filteredNotifications, key = AppNotification::id) { notification ->
                NotificationCard(
                    notification = notification,
                    onRead = { viewModel.markNotificationRead(notification.id) },
                    onDelete = { viewModel.deleteNotification(notification.id) },
                    onOpenRoute = notification.actionRoute?.takeIf(String::isNotBlank)
                        ?.let { route ->
                            {
                                if (!notification.read) {
                                    viewModel.markNotificationRead(notification.id)
                                }
                                if (route.startsWith("/production")) {
                                    webOnlyNotice =
                                        "Producción y recetas se gestionan desde Web POS."
                                } else {
                                    onActionRoute(route)
                                }
                            }
                        }
                )
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Eliminar notificaciones") },
            text = { Text("Se eliminarán todas las notificaciones permanentemente.") },
            confirmButton = {
                TextButton(
                    enabled = !state.isActionInProgress,
                    onClick = {
                        confirmClear = false
                        viewModel.clearNotifications()
                    }
                ) {
                    Text("Eliminar todo", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    webOnlyNotice?.let { notice ->
        AlertDialog(
            onDismissRequest = { webOnlyNotice = null },
            title = { Text("Módulo Web POS") },
            text = { Text(notice) },
            confirmButton = {
                TextButton(onClick = { webOnlyNotice = null }) {
                    Text("Entendido")
                }
            }
        )
    }
}

@Composable
private fun NotificationHeaderSummary(
    totalCount: Int,
    unreadCount: Int,
    onMarkAllRead: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Buzón de avisos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = "$totalCount en total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (unreadCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "$unreadCount sin leer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (unreadCount > 0) {
                AssistChip(
                    onClick = onMarkAllRead,
                    label = { Text("Marcar leídas", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }
}

@Composable
private fun NotificationFilterBar(
    filterUnreadOnly: Boolean,
    onToggleUnreadOnly: () -> Unit,
    selectedType: AppNotificationType?,
    onSelectType: (AppNotificationType) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = filterUnreadOnly,
            onClick = onToggleUnreadOnly,
            label = { Text("Sin leer") },
            leadingIcon = if (filterUnreadOnly) {
                {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else null,
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        )

        AppNotificationType.entries.forEach { type ->
            if (type != AppNotificationType.UNKNOWN) {
                val isSelected = selectedType == type
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectType(type) },
                    label = { Text(type.label) },
                    leadingIcon = {
                        Icon(
                            imageVector = getNotificationTypeIcon(type),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: AppNotification,
    onRead: () -> Unit,
    onDelete: () -> Unit,
    onOpenRoute: (() -> Unit)? = null
) {
    val isUnread = !notification.read
    val icon = getNotificationTypeIcon(notification.type)
    val typeColor = getNotificationTypeColor(notification.type)

    val cardContainerColor = if (isUnread) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = cardContainerColor),
        border = BorderStroke(
            width = if (isUnread) 1.5.dp else 1.dp,
            color = if (isUnread) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header del item: Tipo + Fecha + Indicador de no leído
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(typeColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = typeColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        color = typeColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = notification.type.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = typeColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateTime(notification.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isUnread) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            // Título y Mensaje
            Text(
                text = notification.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = notification.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Fila de acciones
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenRoute != null) {
                    TextButton(onClick = onOpenRoute) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Ver")
                    }
                }
                if (isUnread) {
                    TextButton(onClick = onRead) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Marcar leída")
                    }
                }

                TextButton(
                    onClick = onDelete,
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar")
                }
            }
        }
    }
}

@Composable
private fun EmptyNotificationsView(isFiltered: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsNone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = if (isFiltered) "Sin resultados" else "Sin notificaciones",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = if (isFiltered) {
                "No hay notificaciones que coincidan con los filtros seleccionados."
            } else {
                "Estás al día. No tienes notificaciones o avisos pendientes."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun getNotificationTypeIcon(type: AppNotificationType): ImageVector {
    return when (type) {
        AppNotificationType.PRICE_UPDATE -> Icons.AutoMirrored.Filled.TrendingUp
        AppNotificationType.DEBT_ALERT -> Icons.Default.Warning
        AppNotificationType.PURCHASE_DRAFT -> Icons.Default.ShoppingCart
        AppNotificationType.VOLUME_DISCOUNT -> Icons.Default.LocalOffer
        AppNotificationType.ESSENTIAL_STOCK_ALERT -> Icons.Default.PriorityHigh
        AppNotificationType.INFO -> Icons.Default.Info
        AppNotificationType.WARNING -> Icons.Default.WarningAmber
        AppNotificationType.UNKNOWN -> Icons.Default.Notifications
    }
}

@Composable
private fun getNotificationTypeColor(type: AppNotificationType): Color {
    return when (type) {
        AppNotificationType.PRICE_UPDATE -> MaterialTheme.colorScheme.primary
        AppNotificationType.DEBT_ALERT -> MaterialTheme.colorScheme.error
        AppNotificationType.PURCHASE_DRAFT -> MaterialTheme.colorScheme.secondary
        AppNotificationType.VOLUME_DISCOUNT -> MaterialTheme.colorScheme.tertiary
        AppNotificationType.ESSENTIAL_STOCK_ALERT -> MaterialTheme.colorScheme.error
        AppNotificationType.INFO -> MaterialTheme.colorScheme.primary
        AppNotificationType.WARNING -> MaterialTheme.colorScheme.error
        AppNotificationType.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
