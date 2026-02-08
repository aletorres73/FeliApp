package com.feliapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.feliapp.ui.screens.stock.products.HomeScreen
import com.feliapp.ui.theme.FeliAppTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FeliAppTheme {
                HomeScreen()
            }
        }
    }
}