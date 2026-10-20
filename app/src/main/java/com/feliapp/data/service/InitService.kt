package com.feliapp.data.service

import android.util.Log
import com.feliapp.data.remote.RemoteInitConfig
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.firestore.Query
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
        return try {
            val doc = db.collection(PATH)
                .orderBy("versionCode", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
                ?: return RemoteInitConfig()

            val result = doc.toObject(RemoteInitConfig::class.java)
                ?: return RemoteInitConfig()
            if (result.apkUrl.isEmpty()) RemoteInitConfig() else result
        } catch (e: Exception) {
            Firebase.crashlytics.recordException(e)
            Log.e("FeliAppOnly", "InitService --- init failed", e)
            RemoteInitConfig()
        }
    }
}