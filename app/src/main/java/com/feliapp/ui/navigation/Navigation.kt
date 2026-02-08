package com.feliapp.ui.navigation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.feliapp.ui.screens.orders.NewOrderScreen
import com.feliapp.ui.screens.stock.products.HomeScreen

@Composable
fun Navigation(onBackHandler: () -> Unit) {
    val navController = rememberNavController()
    var isBackHandlePressed by rememberSaveable { mutableStateOf(false) }

    NavHost(
        modifier = Modifier.fillMaxWidth(),
        navController = navController,
        startDestination = {}
    ) {
        composable<NavStock> {
            HomeScreen()
        }
        composable<NavOrder> {
            NewOrderScreen()
        }
    }
}
