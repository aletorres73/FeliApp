package com.feliapp.domain.usescases

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.feliapp.BuildConfig
import com.feliapp.data.remote.RemoteInitConfig
import com.feliapp.data.service.InitService
import com.feliapp.domain.entities.UpdateState
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

class InitConfigUseCase @Inject constructor(private val initService: InitService) {

    suspend operator fun invoke(): Pair<UpdateState, String> {
        val result = initService.init()
        return checkUpdate(result)
    }

    suspend fun fetchAndEvaluate(): Triple<UpdateState, String, RemoteInitConfig> {
        val config = initService.init()
        val (state, notes) = checkUpdate(config)
        return Triple(state, notes, config)
    }

    private fun checkUpdate(
        remote: RemoteInitConfig
    ): Pair<UpdateState, String> {
        if (!remote.enable) {
            return UpdateState.OK to ""
        }

        val currentVersion = BuildConfig.VERSION_NAME

        if (compareVersions(currentVersion, remote.minSupported) < 0) {
            return UpdateState.FORCE_UPDATE to remote.releaseNotes
        }

        if (compareVersions(currentVersion, remote.versionName) < 0) {
            return UpdateState.OPTIONAL_UPDATE to remote.releaseNotes
        }

        return UpdateState.OK to ""
    }

    private fun compareVersions(v1: String, v2: String): Int {
        val parts1 = v1.split(".").map { it.toIntOrNull() ?: 0 }
        val parts2 = v2.split(".").map { it.toIntOrNull() ?: 0 }

        val maxLength = maxOf(parts1.size, parts2.size)

        for (i in 0 until maxLength) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }

            if (p1 != p2) return p1.compareTo(p2)
        }

        return 0
    }

    suspend fun downloadApk(context: Context): Boolean {
        val config = initService.init()
        if (config.apkUrl.isBlank()) {
            reportInvalidApkConfig("APK update rejected: release URL is empty")
            return false
        }

        val apkUri = Uri.parse(config.apkUrl.trim())
        if (!apkUri.scheme.equals("https", ignoreCase = true) || apkUri.host.isNullOrBlank()) {
            reportInvalidApkConfig("APK update rejected: release URL must use HTTPS")
            return false
        }

        val expectedSha256 = config.sha256.trim().lowercase(Locale.US)
        if (!SHA256_HEX_REGEX.matches(expectedSha256)) {
            reportInvalidApkConfig("APK update rejected: release SHA-256 is missing or invalid")
            return false
        }

        val fileName = "feliapp_update_${UUID.randomUUID()}.apk"
        return try {
            val request = DownloadManager.Request(apkUri).apply {
                setTitle("Actualizando aplicación")
                setDescription("Descargando nueva versión ${config.versionName}")
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    fileName
                )
                setMimeType("application/vnd.android.package-archive")
            }

            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val downloadId = manager.enqueue(request)
            context.getSharedPreferences(APK_UPDATE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(downloadId.toString(), expectedSha256)
                .apply()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error enqueuing APK download", e)
            Firebase.crashlytics.recordException(e)
            false
        }
    }

    private fun reportInvalidApkConfig(message: String) {
        Log.e(TAG, message)
        Firebase.crashlytics.log(message)
    }

    private companion object {
        const val TAG = "FeliAppUpdater"
        const val APK_UPDATE_PREFS = "feliapp_apk_updates"
        val SHA256_HEX_REGEX = Regex("^[0-9a-f]{64}$")
    }
}
