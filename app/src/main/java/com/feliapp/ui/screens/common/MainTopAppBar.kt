package com.feliapp.ui.screens.common

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.feliapp.R
import com.feliapp.ui.navigation.NavDashboard
import com.feliapp.ui.navigation.NavExpenses
import com.feliapp.ui.navigation.NavLedger
import com.feliapp.ui.navigation.NavNotifications
import com.feliapp.ui.navigation.NavPending
import com.feliapp.ui.navigation.NavPromotions
import com.feliapp.ui.navigation.NavPurchases
import com.feliapp.ui.theme.LocalThemeController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTopAppBar(
    title: String = String(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    onSearchIconClick: (() -> Unit)? = null,
    onOpenNavigationSheet: (() -> Unit)? = null,
    onMenuIconClick: (Any) -> Unit = {}
) {
    val themeController = LocalThemeController.current

    TopAppBar(
        title = {
            Text(
                text = if (title.isBlank()) "Lo de Feli" else title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.primary,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        actions = {
            if (onSearchIconClick != null) {
                IconButton(onClick = onSearchIconClick) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.iconContentSearch)
                    )
                }
            }

            IconButton(onClick = { themeController.toggleTheme() }) {
                Icon(
                    imageVector = if (themeController.isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                    contentDescription = "Cambiar Modo Claro/Oscuro"
                )
            }

            Box {
                var expanded by remember { mutableStateOf(false) }
                IconButton(
                    onClick = {
                        if (onOpenNavigationSheet != null) {
                            onOpenNavigationSheet()
                        } else {
                            expanded = true
                        }
                    }
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Menú de opciones")
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.PendingItemMenu)) },
                        onClick = {
                            expanded = false
                            onMenuIconClick(NavPending)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Promociones") },
                        onClick = {
                            expanded = false
                            onMenuIconClick(NavPromotions)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Cuenta corriente") },
                        onClick = {
                            expanded = false
                            onMenuIconClick(NavLedger)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Compras y proveedores") },
                        onClick = {
                            expanded = false
                            onMenuIconClick(NavPurchases)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Gastos") },
                        onClick = {
                            expanded = false
                            onMenuIconClick(NavExpenses)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Dashboard") },
                        onClick = {
                            expanded = false
                            onMenuIconClick(NavDashboard)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Notificaciones") },
                        onClick = {
                            expanded = false
                            onMenuIconClick(NavNotifications)
                        }
                    )
                }
            }
        }
    )
}
