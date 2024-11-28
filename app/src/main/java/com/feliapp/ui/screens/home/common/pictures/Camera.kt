package com.feliapp.ui.screens.home.common.pictures

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.feliapp.domain.usescases.ImageUriUseCase
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun Camera(
    onPictureTacked: @Composable () -> Unit = {},
    onUri: (Uri?, String?) -> Unit
) {
    val cameraPermission = rememberPermissionState(permission = android.Manifest.permission.CAMERA)
    when (cameraPermission.status) {
        PermissionStatus.Granted -> {
            val context = LocalContext.current
            val tempImageUri = remember {
                ImageUriUseCase().createImageUri(context)
            }
            val fileName = tempImageUri?.let { ImageUriUseCase().getFileNameFromUri(context, it) }
            Log.i("onCamera", "Uri: $tempImageUri")
            Log.i("onCamera", "File Name: $fileName")

            val cameraLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
                    if (success) {
                        Log.i("onCameraLauncher", "Success")
                        Log.i("In Open Camera", "imageUri : $tempImageUri")
                        onUri(tempImageUri, fileName)
                    } else {
                        Log.e("onCameraLauncher", "Error in rememberLauncherForActivityResult")
                    }
                }
            LaunchedEffect(Unit) {
                tempImageUri?.let { cameraLauncher.launch(it) }
            }
            onPictureTacked()
        }

        is PermissionStatus.Denied -> {
            LaunchedEffect(Unit) {
                cameraPermission.launchPermissionRequest()
            }
        }
    }
}

