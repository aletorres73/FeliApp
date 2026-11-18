package com.feliapp.data.repositories

import com.feliapp.data.service.PromotionService
import com.feliapp.di.ApplicationScope
import com.feliapp.domain.interfaces.PromotionRepositoryInterface
import com.feliapp.domain.model.promotion.Promotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PromotionsRepository @Inject constructor(
    private val service: PromotionService,
    @ApplicationScope private val externalScope: CoroutineScope
) : PromotionRepositoryInterface {
    private val promotionsSharedFlow: Flow<List<Promotion>> by lazy {
        service.observePromotions()
            .shareIn(
                scope = externalScope,
                started = SharingStarted.WhileSubscribed(5000),
                replay = 1
            )
    }

    override fun observePromotions(): Flow<List<Promotion>> = promotionsSharedFlow
    override suspend fun save(promotion: Promotion) = service.save(promotion)
    override suspend fun update(promotion: Promotion) = service.update(promotion)
    override suspend fun delete(id: String) = service.delete(id)
}
