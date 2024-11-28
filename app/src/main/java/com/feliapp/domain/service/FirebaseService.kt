package com.feliapp.domain.service

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseService @Inject constructor() {
    fun getFirebaseService(): FirebaseFirestore {
        return Firebase.firestore
    }

}