package com.feliapp.ui.screens.finance

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FinancePage(
    title: String,
    onBack: (() -> Unit)? = null,
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (Modifier) -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = actions
            )
        },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton
    ) { padding ->
        content(Modifier
            .fillMaxSize()
            .padding(padding))
    }
}

@Composable
internal fun FinanceFeedback(state: com.feliapp.ui.viewmodel.FinanceViewModel.UiState) {
    state.error?.let {
        Text(
            it,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
    state.message?.let {
        Text(
            it,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
    if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
}

internal fun money(value: Double): String =
    NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR")).format(value)

internal fun formatQuantity(value: Double): String {
    val rounded = (value * 100).let { Math.round(it) } / 100.0
    if (rounded % 1.0 == 0.0) {
        return rounded.toLong().toString()
    }
    val df = java.text.DecimalFormat(
        "#,##0.##",
        java.text.DecimalFormatSymbols(Locale.forLanguageTag("es-AR"))
    )
    return df.format(rounded)
}

internal fun dateTime(value: Long): String = if (value <= 0L) "Sin fecha" else
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-AR")).format(Date(value))

internal fun dateOnly(value: Long): String = if (value <= 0L) "Sin fecha" else
    SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-AR")).format(Date(value))

