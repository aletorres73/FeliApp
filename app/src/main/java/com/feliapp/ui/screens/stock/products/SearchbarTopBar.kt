package com.feliapp.ui.screens.stock.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SearchbarTopBar(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    onCleanQuery: () -> Unit,
    onClose: () -> Unit,
    onScanQuery: () -> Unit,
    focusRequester: FocusRequester
) {
    TextField(
        value = query,
        textStyle = TextStyle(fontSize = 18.sp),
        onValueChange = onQueryChange,
        modifier = Modifier
            .wrapContentHeight()
            .fillMaxWidth()
            .focusRequester(focusRequester),
        placeholder = { Text(text = "Buscar por artículo...", fontSize = 18.sp) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        trailingIcon = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onCleanQuery) {
                    Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear query")
                }
                IconButton(onClick = onScanQuery) {
                    Icon(imageVector = Icons.Filled.Scanner, contentDescription = "scan code")
                }
            }
        },
        leadingIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to TopBar"
                )
            }
        },
    )

}
