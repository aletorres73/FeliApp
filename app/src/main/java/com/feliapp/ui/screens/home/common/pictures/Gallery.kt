package com.feliapp.ui.screens.home.common.pictures

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.feliapp.domain.usescases.ImageUriUseCase

@Composable
fun Gallery(
    onPicture: @Composable () -> Unit = {},
    onUri: (Uri?, String?) -> Unit
) {
    val context = LocalContext.current
    val galleryLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let {
                val fileName = ImageUriUseCase().getFileNameFromUri(context, uri)
                onUri(uri, fileName)
            }
        }
    LaunchedEffect(Unit) {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
        )
    }
    onPicture()
}

@Preview
@Composable
fun GalleryPreview() {
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf<String?>(null) }
    var isGalleryLaunched by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onClick = { isGalleryLaunched = true }) {
            Text(text = "Abrir galería")
        }
        AsyncImage(
            model = imageUri,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
        if (isGalleryLaunched) {
            Gallery(onUri = { uri, fileName ->
                uri?.let { imageUri = it }
                fileName?.let { name = it }
                Log.i("onGalleryLauncher", "Uri: $imageUri")
                Log.i("onGalleryLauncher", "fileName: $name")
                isGalleryLaunched = false
            })
        }
    }
}