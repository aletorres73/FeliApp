package com.feliapp.domain.entities

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale

class ApkDownloadReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return

        val downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (downloadId < 0L) {
            rejectUpdate("APK update rejected: invalid download ID")
            return
        }

        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = downloadManager.query(DownloadManager.Query().setFilterById(downloadId))
        if (cursor == null) {
            rejectUpdate("APK update rejected: download record not found")
            return
        }

        cursor.use {
            if (!it.moveToFirst()) {
                rejectUpdate("APK update rejected: download record not found")
                return
            }

            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            if (status != DownloadManager.STATUS_SUCCESSFUL) {
                val reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                rejectUpdate("APK download failed with status $status and reason $reason")
                return
            }

            val localUriValue = it.getString(
                it.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI)
            )
            if (localUriValue.isNullOrBlank()) {
                rejectUpdate("APK update rejected: downloaded file URI is missing")
                return
            }

            val localUri = Uri.parse(localUriValue)
            val filePath = localUri.path?.takeIf { it.isNotBlank() }
            if (localUri.scheme != "file" || filePath == null) {
                rejectUpdate("APK update rejected: downloaded file URI is invalid")
                return
            }

            val downloadDirectory = try {
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.canonicalFile
            } catch (exception: IOException) {
                rejectUpdate("APK update rejected: cannot resolve download directory", exception)
                return
            } ?: run {
                rejectUpdate("APK update rejected: app download directory is unavailable")
                return
            }

            val apkFile = try {
                File(filePath).canonicalFile
            } catch (exception: IOException) {
                rejectUpdate("APK update rejected: cannot resolve downloaded file", exception)
                return
            }
            if (apkFile.parentFile != downloadDirectory) {
                rejectUpdate("APK update rejected: downloaded file is outside the app download directory")
                return
            }
            if (!apkFile.isFile || !apkFile.canRead()) {
                rejectUpdate("APK update rejected: downloaded file is missing or unreadable")
                return
            }

            val prefs = context.getSharedPreferences(APK_UPDATE_PREFS, Context.MODE_PRIVATE)
            val expectedSha256 = prefs.getString(downloadId.toString(), null)
                ?.trim()
                ?.lowercase(Locale.US)
            prefs.edit().remove(downloadId.toString()).apply()

            if (expectedSha256.isNullOrEmpty() || !SHA256_HEX_REGEX.matches(expectedSha256)) {
                apkFile.delete()
                rejectUpdate("APK update rejected: expected SHA-256 is missing")
                return
            }

            val actualSha256 = try {
                computeSha256Hex(apkFile)
            } catch (exception: Exception) {
                apkFile.delete()
                rejectUpdate("APK update rejected: cannot compute SHA-256", exception)
                return
            }
            if (actualSha256 != expectedSha256) {
                apkFile.delete()
                rejectUpdate("APK update rejected: SHA-256 mismatch")
                return
            }

            if (!hasMatchingSigningCertificate(context, apkFile)) return

            if (!context.packageManager.canRequestPackageInstalls()) {
                Log.w(TAG, "Requesting unknown app sources permission for ${context.packageName}")
                Firebase.crashlytics.log("ApkDownloadReceiver: Requesting unknown app sources permission")
                try {
                    val settingsIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(settingsIntent)
                } catch (exception: Exception) {
                    Firebase.crashlytics.recordException(exception)
                }
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }

            try {
                context.startActivity(installIntent)
            } catch (exception: ActivityNotFoundException) {
                rejectUpdate("APK update rejected: no package installer is available", exception)
            } catch (exception: SecurityException) {
                rejectUpdate("APK update rejected: package installer access was denied", exception)
            }
        }
    }

    private fun hasMatchingSigningCertificate(context: Context, apkFile: File): Boolean {
        val packageManager = context.packageManager
        val installedPackage = try {
            getInstalledPackageInfo(packageManager, context.packageName)
        } catch (exception: PackageManager.NameNotFoundException) {
            rejectUpdate("APK update rejected: cannot inspect installed app signature", exception)
            return false
        }
        val downloadedPackage = getArchivePackageInfo(packageManager, apkFile.absolutePath)
        if (downloadedPackage == null) {
            rejectUpdate("APK update rejected: downloaded file is not a valid APK")
            return false
        }
        if (downloadedPackage.packageName != context.packageName) {
            rejectUpdate("APK update rejected: package name does not match the installed app")
            return false
        }

        val installedSigners = installedPackage.signingInfo?.apkContentsSigners
            ?.map { it.toCharsString() }
            ?.toSet()
        val downloadedSigners = downloadedPackage.signingInfo?.apkContentsSigners
            ?.map { it.toCharsString() }
            ?.toSet()
        if (installedSigners.isNullOrEmpty() || installedSigners != downloadedSigners) {
            rejectUpdate("APK update rejected: signing certificate does not match the installed app")
            return false
        }

        return true
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfo(
        packageManager: PackageManager,
        packageName: String
    ): PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(
            packageName,
            PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        )
    } else {
        packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfo(
        packageManager: PackageManager,
        apkPath: String
    ): PackageInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageArchiveInfo(
            apkPath,
            PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        )
    } else {
        packageManager.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
    }

    private fun rejectUpdate(message: String, exception: Exception? = null) {
        if (exception == null) {
            Log.e(TAG, message)
        } else {
            Log.e(TAG, message, exception)
            Firebase.crashlytics.recordException(exception)
        }
        Firebase.crashlytics.log(message)
    }

    private companion object {
        const val TAG = "FeliAppUpdater"
        const val APK_UPDATE_PREFS = "feliapp_apk_updates"
        val SHA256_HEX_REGEX = Regex("^[0-9a-f]{64}$")
    }
}

internal fun computeSha256Hex(file: File): String =
    file.inputStream().use { computeSha256Hex(it) }

internal fun computeSha256Hex(input: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(8192)
    while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        digest.update(buffer, 0, read)
    }
    return digest.digest().joinToString("") { byte -> "%02x".format(Locale.US, byte) }
}
