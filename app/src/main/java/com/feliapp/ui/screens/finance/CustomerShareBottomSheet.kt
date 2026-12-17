package com.feliapp.ui.screens.finance

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.finance.BALANCE_EPSILON
import com.feliapp.domain.model.finance.CustomerShareSettings
import com.feliapp.domain.model.finance.buildWhatsAppUrl
import com.feliapp.domain.model.finance.customerFullName
import com.feliapp.domain.model.finance.formatCustomerBalanceShareMessage
import com.feliapp.domain.model.finance.formatOrderShareMessage
import com.feliapp.domain.model.finance.normalizePhoneForWhatsApp
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderStatus

class CustomerShareSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CustomerShareSettings = CustomerShareSettings(
        businessName = prefs.getString(KEY_BUSINESS_NAME, "").orEmpty(),
        includeBusinessName = prefs.getBoolean(KEY_INCLUDE_BUSINESS_NAME, true),
        paymentInfo = prefs.getString(KEY_PAYMENT_INFO, "").orEmpty(),
        includePaymentInfo = prefs.getBoolean(KEY_INCLUDE_PAYMENT_INFO, true)
    )

    fun save(settings: CustomerShareSettings) {
        prefs.edit()
            .putString(KEY_BUSINESS_NAME, settings.businessName)
            .putBoolean(KEY_INCLUDE_BUSINESS_NAME, settings.includeBusinessName)
            .putString(KEY_PAYMENT_INFO, settings.paymentInfo)
            .putBoolean(KEY_INCLUDE_PAYMENT_INFO, settings.includePaymentInfo)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "feliapp_customer_share_settings"
        private const val KEY_BUSINESS_NAME = "business_name"
        private const val KEY_INCLUDE_BUSINESS_NAME = "include_business_name"
        private const val KEY_PAYMENT_INFO = "payment_info"
        private const val KEY_INCLUDE_PAYMENT_INFO = "include_payment_info"
    }
}

fun openWhatsAppOrShareChooser(
    context: Context,
    message: String,
    rawPhone: String?
) {
    val url = buildWhatsAppUrl(message, rawPhone)
    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(viewIntent)
    } catch (_: ActivityNotFoundException) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Compartir con cliente"))
    }
}

private fun isOrderSettledOrCancelled(order: OrderModel?): Boolean {
    if (order == null) return false
    if (order.status == OrderStatus.CANCELLED) return true
    return (order.total - order.payed) <= BALANCE_EPSILON
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerShareBottomSheet(
    customer: Customer,
    order: OrderModel? = null,
    pendingOrders: List<OrderModel> = emptyList(),
    hasMorePendingOrders: Boolean = false,
    isLoadingPendingOrders: Boolean = false,
    warning: String? = null,
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { CustomerShareSettingsStore(context.applicationContext) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var settings by remember { mutableStateOf(store.load()) }
    var includePaymentForThisMessage by remember(order?.docId) {
        mutableStateOf(
            if (order != null && isOrderSettledOrCancelled(order)) {
                false
            } else {
                store.load().includePaymentInfo
            }
        )
    }
    var showSettingsSection by remember { mutableStateOf(false) }
    var isManuallyEdited by remember(customer.id, order?.docId) { mutableStateOf(false) }
    var manualText by remember(customer.id, order?.docId) { mutableStateOf("") }

    val effectiveSettings = remember(settings, includePaymentForThisMessage) {
        settings.copy(includePaymentInfo = includePaymentForThisMessage)
    }

    val generatedMessage = remember(
        customer,
        order,
        pendingOrders,
        hasMorePendingOrders,
        effectiveSettings
    ) {
        if (order != null) {
            formatOrderShareMessage(
                order = order,
                customer = customer,
                settings = effectiveSettings
            )
        } else {
            formatCustomerBalanceShareMessage(
                customer = customer,
                orders = pendingOrders,
                settings = effectiveSettings,
                hasMorePendingOrders = hasMorePendingOrders
            )
        }
    }

    val messageText = if (isManuallyEdited) manualText else generatedMessage
    val normalizedPhone = remember(customer.phone) { normalizePhoneForWhatsApp(customer.phone) }

    LaunchedEffect(generatedMessage, isManuallyEdited) {
        if (!isManuallyEdited) {
            manualText = generatedMessage
        }
    }

    fun updateSettings(next: CustomerShareSettings) {
        settings = next
        store.save(next)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (order != null) {
                    val orderLabel = if (order.id > 0) order.id.toString() else order.docId
                    "Compartir venta #$orderLabel"
                } else {
                    "Compartir balance de cuenta"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (normalizedPhone != null) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = customerFullName(customer),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (normalizedPhone != null) {
                            "Tel: ${customer.phone} (WhatsApp: +$normalizedPhone)"
                        } else {
                            "Sin teléfono válido: WhatsApp te permitirá elegir el contacto."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isLoadingPendingOrders) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Consultando todas las ventas pendientes...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!warning.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            TextButton(
                onClick = { showSettingsSection = !showSettingsSection },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Text(
                    text = "Datos del negocio y pago",
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (showSettingsSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = showSettingsSection) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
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
                            Text(
                                text = "Incluir nombre del negocio",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = settings.includeBusinessName,
                                onCheckedChange = { checked ->
                                    updateSettings(settings.copy(includeBusinessName = checked))
                                }
                            )
                        }
                        OutlinedTextField(
                            value = settings.businessName,
                            onValueChange = { value ->
                                updateSettings(settings.copy(businessName = value))
                            },
                            enabled = settings.includeBusinessName,
                            label = { Text("Nombre del negocio") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Incluir Alias / CBU",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = includePaymentForThisMessage,
                                onCheckedChange = { checked ->
                                    includePaymentForThisMessage = checked
                                    if (!isOrderSettledOrCancelled(order)) {
                                        updateSettings(settings.copy(includePaymentInfo = checked))
                                    }
                                }
                            )
                        }
                        OutlinedTextField(
                            value = settings.paymentInfo,
                            onValueChange = { value ->
                                updateSettings(settings.copy(paymentInfo = value))
                            },
                            enabled = includePaymentForThisMessage,
                            label = { Text("Alias / CBU") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vista previa del mensaje (editable)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isManuallyEdited) {
                    TextButton(
                        onClick = {
                            isManuallyEdited = false
                            manualText = generatedMessage
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Restablecer")
                    }
                }
            }

            OutlinedTextField(
                value = messageText,
                onValueChange = { next ->
                    isManuallyEdited = true
                    manualText = next
                },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                minLines = 7,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard =
                            context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("Mensaje al cliente", messageText)
                        )
                        onCopied()
                    },
                    enabled = messageText.isNotBlank() && !isLoadingPendingOrders,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Copiar")
                }

                Button(
                    onClick = {
                        openWhatsAppOrShareChooser(
                            context = context,
                            message = messageText,
                            rawPhone = customer.phone
                        )
                        onDismiss()
                    },
                    enabled = messageText.isNotBlank() && !isLoadingPendingOrders,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp")
                }
            }
        }
    }
}
