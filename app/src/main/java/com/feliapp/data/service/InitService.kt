package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteInitConfig
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class InitService @Inject constructor(
    firebaseService: FirebaseService
) {
    companion object {
        const val PATH = "appConfig/android/releases"
    }

    private val db = firebaseService.getFirebaseService()


    suspend fun init(): RemoteInitConfig {
        val doc = db
            .collection(PATH)
            .get()
            .await()
            .last()

        return try {
            val result = doc.toObject(RemoteInitConfig::class.java)
            if (result.apkUrl.isEmpty()) {
                Log.e("FeliAppOnly", "InitService --- init: ${doc.data}")
                RemoteInitConfig()
            } else {
                Log.i("FeliAppOnly", "InitService --- init: $result")
                result
            }
        } catch (e: Exception) {
            Firebase.crashlytics.recordException(e)
            Log.e("FeliAppOnly", "InitService --- init: ${e.message}")
            RemoteInitConfig()
        }

    }
}