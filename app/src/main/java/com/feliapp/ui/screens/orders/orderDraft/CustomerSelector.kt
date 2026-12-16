package com.feliapp.ui.screens.orders.orderDraft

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.isAnonymous


@Composable
fun CustomerSelector(
    selectedCustomer: Customer,
    onSelectClick: () -> Unit
) {
    val customerName = selectedCustomer.name + " " + selectedCustomer.lastname
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        onClick = onSelectClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Person, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (selectedCustomer.isAnonymous()) "Consumidor final" else customerName,
                    style = MaterialTheme.typography.titleMedium
                )
                if (!selectedCustomer.isAnonymous()) {
                    Text(
                        text = "Saldo: $${selectedCustomer.currentBalance}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedCustomer.currentBalance > 0) Color.Red else Color.Gray
                    )
                }
            }
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}