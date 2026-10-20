package com.feliapp.data.repositories

import com.feliapp.data.service.PromotionService
import com.feliapp.domain.interfaces.PromotionRepositoryInterface
import com.feliapp.domain.model.promotion.Promotion
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PromotionsRepository @Inject constructor(
    private val service: PromotionService
) : PromotionRepositoryInterface {
    override fun observePromotions(): Flow<List<Promotion>> = service.observePromotions()
    override suspend fun save(promotion: Promotion) = service.save(promotion)
    override suspend fun update(promotion: Promotion) = service.update(promotion)
    override suspend fun delete(id: String) = service.delete(id)
}
