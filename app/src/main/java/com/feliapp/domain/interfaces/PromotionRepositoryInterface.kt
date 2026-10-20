package com.feliapp.domain.interfaces

import com.feliapp.domain.model.promotion.Promotion
import kotlinx.coroutines.flow.Flow

interface PromotionRepositoryInterface {
    fun observePromotions(): Flow<List<Promotion>>
    suspend fun save(promotion: Promotion)
    suspend fun update(promotion: Promotion)
    suspend fun delete(id: String)
}
