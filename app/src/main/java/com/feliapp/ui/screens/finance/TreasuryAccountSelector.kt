package com.feliapp.ui.screens.finance

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.PaymentType

/**
 * Selector compacto de cuenta de tesorería reutilizable para cobros, gastos y compras.
 */
@Composable
fun TreasuryAccountChipRow(
    label: String,
    accounts: List<TreasuryAccountOption>,
    selectedAccountId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (accounts.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            accounts.forEach { account ->
                FilterChip(
                    selected = selectedAccountId == account.id,
                    onClick = { onSelect(account.id) },
                    label = { Text(account.name) }
                )
            }
        }
    }
}

fun defaultAccountIdForType(
    accounts: List<TreasuryAccountOption>,
    type: PaymentType
): String? {
    if (type == PaymentType.MIXED) return null
    return accounts.firstOrNull { type.name in it.defaultMethods }?.id ?: when (type) {
        PaymentType.CASH -> "cash_drawer"
        PaymentType.TRANSFER -> "bank_main"
        PaymentType.CARD -> "bank_main"
        PaymentType.QR -> "digital_wallet"
        PaymentType.MIXED -> null
    }
}
