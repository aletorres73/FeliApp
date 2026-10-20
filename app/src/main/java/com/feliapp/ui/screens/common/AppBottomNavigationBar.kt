package com.feliapp.ui.screens.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.feliapp.ui.navigation.NavDashboard
import com.feliapp.ui.navigation.NavPending
import com.feliapp.ui.navigation.NavPromotions
import com.feliapp.ui.navigation.NavStock

sealed class BottomNavItem(val title: String, val icon: ImageVector, val route: Any) {
    object Stock : BottomNavItem("Stock", Icons.AutoMirrored.Filled.List, NavStock)
    object Pending : BottomNavItem("Pendientes", Icons.AutoMirrored.Filled.ReceiptLong, NavPending)
    object Promotions : BottomNavItem("Ofertas", Icons.Default.LocalOffer, NavPromotions)
    object Finance : BottomNavItem("Finanzas", Icons.Default.AccountBalanceWallet, NavDashboard)
}

@Composable
fun AppBottomNavigationBar(
    currentRoute: Any?,
    onNavigate: (Any) -> Unit,
    onOpenMoreSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        BottomNavItem.Stock,
        BottomNavItem.Pending,
        BottomNavItem.Promotions,
        BottomNavItem.Finance
    )

    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        onNavigate(item.route)
                    }
                },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title
                    )
                },
                label = {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }

        NavigationBarItem(
            selected = false,
            onClick = onOpenMoreSheet,
            icon = {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Más opciones"
                )
            },
            label = {
                Text(
                    text = "Más",
                    style = MaterialTheme.typography.labelMedium
                )
            },
            colors = NavigationBarItemDefaults.colors(
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}
