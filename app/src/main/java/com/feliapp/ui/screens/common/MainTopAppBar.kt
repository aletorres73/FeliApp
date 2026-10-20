package com.feliapp.ui.screens.common

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.feliapp.R
import com.feliapp.ui.navigation.NavPending
import com.feliapp.ui.navigation.NavPromotions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTopAppBar(
    title: String = String(),
    scrollBehavior: TopAppBarScrollBehavior,
    onSearchIconClick: () -> Unit = {},
    onMenuIconClick: (Any) -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                fontSize = 18.sp
            )
        },
        scrollBehavior = scrollBehavior,
        actions = {
            IconButton(onClick = onSearchIconClick) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.iconContentSearch),
                )
            }
            Box {
                var expanded by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { expanded = true }
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = null)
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
                }
            }
        },
    )
}