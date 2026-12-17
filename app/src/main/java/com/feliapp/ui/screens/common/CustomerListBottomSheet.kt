package com.feliapp.ui.screens.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.customers.isInternal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerListBottomSheet(
    customers: List<Customer>,
    onCustomerSelected: (Customer) -> Unit,
    onDismiss: () -> Unit,
    addCustomerEnable: Boolean = true,
    onAddNewCustomer: () -> Unit = {}// Para abrir un diálogo de creación rápida
) {
    var query by remember { mutableStateOf("") }
    val filteredCustomers = remember(customers, query) {
        customers.filter {
            it.name.contains(query, ignoreCase = true) || it.lastname.contains(
                query,
                ignoreCase = true
            )
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp) // Espacio para navegación gestual
        ) {
            Text(
                "Seleccionar Cliente",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp)
            )

            // Buscador
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Buscar cliente...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                }
            )

            Spacer(Modifier.height(8.dp))

            // Botón Crear Nuevo
            if (addCustomerEnable)
                TextButton(
                    onClick = onAddNewCustomer,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Nuevo Cliente Rápido")
                }

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                // Opción por defecto
                item {
                    ListItem(
                        headlineContent = { Text("Consumidor Final") },
                        modifier = Modifier.clickable { onCustomerSelected(AnonymousCustomer) }
                    )
                }

                items(filteredCustomers) { customer ->
                    val pricingTag = when {
                        customer.isInternal() -> " · Interno (costo)"
                        customer.discountPercent > 0.0 -> " · -${customer.discountPercent}%"
                        else -> ""
                    }
                    ListItem(
                        headlineContent = { Text("${customer.name} ${customer.lastname}$pricingTag".trim()) },
                        supportingContent = {
                            Text(
                                "Saldo: $${customer.currentBalance}",
                                color = if (customer.currentBalance > 0) Color.Red else Color.Unspecified
                            )
                        },
                        leadingContent = { Icon(Icons.Default.Person, contentDescription = null) },
                        modifier = Modifier.clickable { onCustomerSelected(customer) }
                    )
                }
            }
        }
    }
}