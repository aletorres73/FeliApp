package com.feliapp.ui.screens.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feliapp.ui.navigation.NavDashboard
import com.feliapp.ui.navigation.NavExpenses
import com.feliapp.ui.navigation.NavLedger
import com.feliapp.ui.navigation.NavNotifications
import com.feliapp.ui.navigation.NavPending
import com.feliapp.ui.navigation.NavPromotions
import com.feliapp.ui.navigation.NavPurchases
import com.feliapp.ui.navigation.NavStock
import com.feliapp.ui.theme.LocalThemeController

private data class NavSheetOption(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: Any
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigationBottomSheet(
    sheetState: SheetState,
    onDismissRequest: () -> Unit,
    onNavigate: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeController = LocalThemeController.current

    val options = listOf(
        NavSheetOption(
            "Stock y Catálogo",
            "Gestión de productos y precios",
            Icons.AutoMirrored.Filled.List,
            NavStock
        ),
        NavSheetOption(
            "Pedidos Pendientes",
            "Control de ventas y cobros",
            Icons.AutoMirrored.Filled.ReceiptLong,
            NavPending
        ),
        NavSheetOption(
            "Promociones",
            "Ofertas y descuentos activos",
            Icons.Default.LocalOffer,
            NavPromotions
        ),
        NavSheetOption(
            "Cuenta Corriente",
            "Saldos y libreta de clientes",
            Icons.Default.People,
            NavLedger
        ),
        NavSheetOption(
            "Compras y Proveedores",
            "Ingreso de mercadería y compras",
            Icons.Default.ShoppingCart,
            NavPurchases
        ),
        NavSheetOption(
            "Gastos",
            "Registro de costos operativos",
            Icons.AutoMirrored.Filled.TrendingDown,
            NavExpenses
        ),
        NavSheetOption(
            "Dashboard",
            "Resumen financiero general",
            Icons.Default.AccountBalanceWallet,
            NavDashboard
        ),
        NavSheetOption(
            "Notificaciones",
            "Alertas de stock y vencimiento",
            Icons.Default.Notifications,
            NavNotifications
        )
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Lo de Feli",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tu almacén amigo · Menú de navegación",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (themeController.isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = "Modo Oscuro",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = themeController.isDarkTheme,
                        onCheckedChange = { themeController.toggleTheme() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                items(options) { option ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismissRequest()
                                onNavigate(option.route)
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}
