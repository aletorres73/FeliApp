package com.feliapp.domain.usescases.promotion

import com.feliapp.domain.interfaces.PromotionRepositoryInterface
import com.feliapp.domain.model.promotion.Promotion
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObservePromotionsUseCase @Inject constructor(
    private val repository: PromotionRepositoryInterface
) {
    operator fun invoke(): Flow<List<Promotion>> = repository.observePromotions()
}
