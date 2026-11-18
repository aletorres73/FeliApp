package com.feliapp.ui.screens.finance.purchases

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.ui.screens.finance.FinanceFeedback
import com.feliapp.ui.screens.finance.FinancePage
import com.feliapp.ui.screens.finance.money
import com.feliapp.ui.viewmodel.FinanceViewModel

@Composable
fun SupplierListScreen(
    viewModel: FinanceViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onSupplierSelected: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var supplierSearchQuery by remember { mutableStateOf("") }
    var showSupplierBottomSheet by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }

    LaunchedEffect(Unit) { viewModel.loadPurchases() }

    val filteredSuppliers = remember(state.suppliers, supplierSearchQuery) {
        if (supplierSearchQuery.isBlank()) state.suppliers
        else state.suppliers.filter { supplier ->
            supplier.name.contains(supplierSearchQuery, ignoreCase = true) ||
                    supplier.contact.contains(supplierSearchQuery, ignoreCase = true)
        }
    }

    FinancePage("Compras y Proveedores", onBack) { modifier ->
        Box(modifier = modifier) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 100.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.error != null || state.message != null || state.isLoading) {
                    item {
                        FinanceFeedback(state)
                    }
                }

                item {
                    OutlinedTextField(
                        value = supplierSearchQuery,
                        onValueChange = { supplierSearchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Buscar proveedor") },
                        placeholder = { Text("Escribe nombre o contacto...") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Buscar",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (supplierSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { supplierSearchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Registrados (${filteredSuppliers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Button(
                            onClick = {
                                editingSupplier = null
                                showSupplierBottomSheet = true
                            },
                            shape = MaterialTheme.shapes.large
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Nuevo",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Proveedor")
                        }
                    }
                }

                if (filteredSuppliers.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "No se encontraron proveedores.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Crea un nuevo proveedor para comenzar a registrar sus compras y pedidos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        editingSupplier = null
                                        showSupplierBottomSheet = true
                                    },
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Text("+ Crear Proveedor")
                                }
                            }
                        }
                    }
                }

                items(filteredSuppliers, key = { "supplier-${it.id}" }) { supplier ->
                    SupplierListItemCard(
                        supplier = supplier,
                        onClick = {
                            viewModel.selectSupplier(supplier)
                            onSupplierSelected()
                        },
                        onEdit = {
                            editingSupplier = supplier
                            showSupplierBottomSheet = true
                        }
                    )
                }
            }
        }
    }

    if (showSupplierBottomSheet) {
        SupplierBottomSheet(
            supplier = editingSupplier,
            onDismiss = { showSupplierBottomSheet = false },
            onSave = { name, contact ->
                viewModel.saveSupplier(
                    Supplier(
                        id = editingSupplier?.id.orEmpty(),
                        name = name,
                        contact = contact,
                        currentBalance = editingSupplier?.currentBalance ?: 0.0
                    )
                )
                showSupplierBottomSheet = false
            }
        )
    }
}

private fun getSupplierInitials(name: String): String {
    val parts = name.split(" ").filter(String::isNotBlank)
    return when {
        parts.size >= 2 -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "P"
    }
}

@Composable
private fun SupplierListItemCard(
    supplier: Supplier,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val isDebtor = supplier.currentBalance > 0
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = if (isDebtor) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = getSupplierInitials(supplier.name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = supplier.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (supplier.contact.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = supplier.contact,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Saldo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = money(supplier.currentBalance),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDebtor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                val hasCredit = supplier.currentBalance < -0.001
                val badgeText = when {
                    isDebtor -> "DEUDOR"
                    hasCredit -> "A FAVOR"
                    else -> "AL DÍA"
                }

                Surface(
                    shape = CircleShape,
                    color = if (isDebtor) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDebtor) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierBottomSheet(
    supplier: Supplier?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(supplier) { mutableStateOf(supplier?.name.orEmpty()) }
    var contact by remember(supplier) { mutableStateOf(supplier?.contact.orEmpty()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (supplier == null) "Nuevo Proveedor" else "Editar Proveedor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider()

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre de la empresa / proveedor") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )
            OutlinedTextField(
                value = contact,
                onValueChange = { contact = it },
                label = { Text("Teléfono / Contacto") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = name.isNotBlank(),
                    onClick = { onSave(name.trim(), contact.trim()) },
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}
