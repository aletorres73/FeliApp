package com.feliapp.data.service

import com.feliapp.data.remote.RemotePromotion
import com.feliapp.data.remote.toDomain
import com.feliapp.data.remote.toFirestoreData
import com.feliapp.domain.model.promotion.Promotion
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PromotionService @Inject constructor(firebaseService: FirebaseService) {
    companion object {
        const val COLLECTION_PROMOTIONS = "promotions"
    }

    private val db = firebaseService.getFirebaseService()

    fun observePromotions(): Flow<List<Promotion>> = callbackFlow {
        val listener = db.collection(COLLECTION_PROMOTIONS)
            .orderBy("startAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val now = System.currentTimeMillis()
                val promotions = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(RemotePromotion::class.java)?.toDomain(document.id)
                }.orEmpty()
                val expiredActive = promotions.filter { it.active && it.isExpired(now) }
                if (expiredActive.isNotEmpty()) {
                    expiredActive.forEach { promotion ->
                        db.collection(COLLECTION_PROMOTIONS)
                            .document(promotion.id)
                            .update(
                                mapOf(
                                    "active" to false,
                                    "updatedAt" to now
                                )
                            )
                    }
                    val expiredIds = expiredActive.mapTo(mutableSetOf()) { it.id }
                    trySend(
                        promotions.map { promotion ->
                            if (promotion.id in expiredIds) {
                                promotion.copy(active = false, updatedAt = now)
                            } else {
                                promotion
                            }
                        }
                    )
                } else {
                    trySend(promotions)
                }
            }

        awaitClose { listener.remove() }
    }

    suspend fun save(promotion: Promotion) {
        val document = db.collection(COLLECTION_PROMOTIONS).document()
        document.set(promotion.toFirestoreData()).await()
    }

    suspend fun update(promotion: Promotion) {
        require(promotion.id.isNotBlank()) { "La promoci?n no tiene identificador." }
        db.collection(COLLECTION_PROMOTIONS)
            .document(promotion.id)
            .update(promotion.toFirestoreData())
            .await()
    }

    suspend fun delete(id: String) {
        require(id.isNotBlank()) { "La promoci?n no tiene identificador." }
        db.collection(COLLECTION_PROMOTIONS).document(id).delete().await()
    }
}
