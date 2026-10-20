package com.feliapp.data.remote


data class RemoteInitConfig(
    val apkUrl: String = "",
    val minSupported: String = "",
    val releaseNotes: String = "",
    val versionCode: Int = 0,
    val versionName: String = "",
    val sha256: String = ""
)