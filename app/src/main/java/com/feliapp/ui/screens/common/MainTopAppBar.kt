package com.feliapp.ui.screens.common

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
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
import com.feliapp.ui.navigation.NavExpenses
import com.feliapp.ui.navigation.NavLedger
import com.feliapp.ui.navigation.NavNotifications
import com.feliapp.ui.navigation.NavPurchases

import com.feliapp.ui.theme.LocalThemeController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTopAppBar(
    title: String = String(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    onSearchIconClick: (() -> Unit)? = null,
    onOpenNavigationSheet: (() -> Unit)? = null,
    onOpenRestockReport: (() -> Unit)? = null,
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

            IconButton(onClick = { onMenuIconClick(NavNotifications) }) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "Notificaciones"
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
                    if (onOpenRestockReport != null) {
                        DropdownMenuItem(
                            text = { Text("Reporte de reposición") },
                            onClick = {
                                expanded = false
                                onOpenRestockReport()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (themeController.isDarkTheme) "Modo claro" else "Modo oscuro") },
                        onClick = {
                            expanded = false
                            themeController.toggleTheme()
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
                }
            }
        }
    )
}
