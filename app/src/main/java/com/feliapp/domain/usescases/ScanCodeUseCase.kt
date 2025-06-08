package com.feliapp.domain.usescases

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.feliapp.CaptureActivityPortrait
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class ScanCodeUseCase {

    @Composable
    operator fun invoke() = scan()

    @Composable
    fun scan(): String {
        var resultCode by remember { mutableStateOf("") }
        val scanLauncher = rememberLauncherForActivityResult(
            contract = ScanContract(),
            onResult = { result ->
                resultCode = result.contents ?: "No hay resultado"
            }
        )
        val scanOptions = ScanOptions()
        scanOptions.setBeepEnabled(true)
        scanOptions.setCaptureActivity(CaptureActivityPortrait::class.java)
        scanOptions.setOrientationLocked(false)
        scanLauncher.launch(scanOptions)
        return resultCode
    }
}