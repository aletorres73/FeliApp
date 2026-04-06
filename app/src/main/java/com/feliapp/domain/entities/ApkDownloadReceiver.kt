package com.feliapp.domain.entities

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics

class ApkDownloadReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == DownloadManager.ACTION_DOWNLOAD_COMPLETE) {

            val downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)

            // Buscamos todos los archivos que empiecen con "feliapp_update" y terminen en ".apk"
            val apkFile = downloadsDir.listFiles()?.filter { file ->
                file.name.startsWith("feliapp_update") && file.name.endsWith(".apk")
            }?.maxByOrNull { it.lastModified() } // Opcional: toma el más nuevo si hay varios

            if (apkFile != null && apkFile.exists()) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )

                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                try {
                    context.startActivity(installIntent)
                } catch (e: Exception) {
                    Firebase.crashlytics.recordException(e)
                    Log.e("FeliAppOnly", "Error al instalar: ${e.message}")
                }
            } else {
                Firebase.crashlytics.log("No se encontró ningún APK con el prefijo feliapp_update")
            }
        }
    }
}