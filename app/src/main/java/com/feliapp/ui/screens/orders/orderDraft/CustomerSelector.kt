package com.feliapp.ui.screens.orders.orderDraft

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.CustomerPricingPolicy
import com.feliapp.domain.model.customers.isAnonymous
import com.feliapp.domain.model.customers.isInternal

@Composable
fun CustomerSelector(
    selectedCustomer: Customer,
    pricingPolicy: CustomerPricingPolicy? = null,
    onToggleInternalConsumption: (() -> Unit)? = null,
    onStackWithPromotionsChange: ((Boolean) -> Unit)? = null,
    onStackWithVolumePricesChange: ((Boolean) -> Unit)? = null,
    onSelectClick: () -> Unit
) {
    val customerName = (selectedCustomer.name + " " + selectedCustomer.lastname).trim()
    val isAnonymous = selectedCustomer.isAnonymous()
    val isInternal =
        pricingPolicy?.pricingMode == "INTERNAL_COST" || (!isAnonymous && selectedCustomer.isInternal())
    val discountPercent = pricingPolicy?.discountPercent ?: selectedCustomer.discountPercent
    val hasCustomerDiscount = !isAnonymous && !isInternal && discountPercent > 0.0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        onClick = onSelectClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isInternal) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isAnonymous) {
                                if (isInternal) "Consumo interno" else "Consumidor final"
                            } else customerName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (isInternal) {
                            Text(
                                text = "Al costo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        } else if (hasCustomerDiscount) {
                            Text(
                                text = "-${discountPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (!isAnonymous) {
                        Text(
                            text = if (isInternal) {
                                "Costo exacto (sin redondeo) · Saldo: $${selectedCustomer.currentBalance}"
                            } else {
                                "Saldo: $${selectedCustomer.currentBalance}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedCustomer.currentBalance > 0) Color.Red else Color.Gray
                        )
                    } else if (isInternal) {
                        Text(
                            text = "Precio al costo exacto (sin redondeo) · Tocar para asignar persona",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
            }

            if (onToggleInternalConsumption != null || (hasCustomerDiscount && pricingPolicy != null && onStackWithPromotionsChange != null && onStackWithVolumePricesChange != null)) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onToggleInternalConsumption != null) {
                        FilterChip(
                            selected = isInternal,
                            onClick = onToggleInternalConsumption,
                            label = {
                                Text(
                                    if (isInternal) "Consumo interno ✓" else "Consumo interno",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                    if (hasCustomerDiscount && pricingPolicy != null && onStackWithPromotionsChange != null && onStackWithVolumePricesChange != null) {
                        FilterChip(
                            selected = pricingPolicy.stackWithPromotions,
                            onClick = { onStackWithPromotionsChange(!pricingPolicy.stackWithPromotions) },
                            label = {
                                Text(
                                    "Acum. promos",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                        FilterChip(
                            selected = pricingPolicy.stackWithVolumePrices,
                            onClick = { onStackWithVolumePricesChange(!pricingPolicy.stackWithVolumePrices) },
                            label = {
                                Text(
                                    "Acum. volumen",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}