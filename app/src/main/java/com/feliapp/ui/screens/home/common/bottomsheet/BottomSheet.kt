package com.feliapp.ui.screens.home.common.bottomsheet

import android.widget.AutoCompleteTextView.OnDismissListener
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BottomSheet(
    onDismiss: () -> Unit,
    scope: CoroutineScope,
    onSubmit: (info: Map<String, String>, onEmptyField: Boolean) -> Unit
) {
    /* AnimatedVisibility(
         visible = sheetState.isVisible,
         enter = slideInVertically(
             initialOffsetY = { it }
         ) + expandVertically(
             expandFrom = Alignment.Bottom
         ) + fadeIn(
             initialAlpha = 0.3f
         ),
         exit = slideOutVertically(
             targetOffsetY = { it }
         ) + shrinkVertically(
             shrinkTowards = Alignment.Top
         ) + fadeOut(
             targetAlpha = 0.3f
         )
     ) {*/
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        modifier = Modifier
            .fillMaxSize()
            .imeNestedScroll(),
        sheetState = sheetState,
        onDismissRequest = {
            scope.launch {
                sheetState.hide()
                onDismiss()
            }
        }
    ) {
        val modifierTextField = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)

        val textStyle = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp
        )
//            var launchCamera by remember { mutableStateOf(false) }
//            var imageUri by remember { mutableStateOf<Uri?>(null) }
//            var imageName by remember { mutableStateOf<String?>(null) }
        LazyColumn(
            modifier = Modifier
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Text(
                    text = "Cargar Producto Nuevo",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(12.dp)
                )
                /*                    SetImageClient(
                                        image = imageUri,
                                        modifier = Modifier
                                            .size(200.dp)
                                            .clip(MaterialTheme.shapes.extraLarge)
                                            .aspectRatio(1f / 1f)
                                            .clickable { launchCamera = true }
                                            .border(width = 2.dp, color = MaterialTheme.colorScheme.primary)
                                    )*/
                /*
                                    if (launchCamera) Camera(onUri = { uri, fileName ->
                                        imageUri = uri
                                        imageName = fileName
                                        launchCamera = false
                                    })
                */
                TextInputBottomSheet(
                    modifierTextField = modifierTextField,
                    textStyle = textStyle,
                    onSubmit = { info ->
                        val emptyFields = info.filterValues { it.isEmpty() }
                        /*                            val name = if (imageName != null) imageName!! else ""
                                                    val uri = if (imageUri != null) imageUri else ""*/
                        /*                            infoClient["imageName"] = name
                                                    infoClient["imageUri"] = uri.toString()*/
                        if (emptyFields.isEmpty()) {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onSubmit(info, false)
                            }
                        } else {
                            onSubmit(emptyFields, true)
                        }
                    }
                )
            }
        }
    }
}
