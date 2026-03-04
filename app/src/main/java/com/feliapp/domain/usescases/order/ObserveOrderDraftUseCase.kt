package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.model.order.OrderDraft
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveOrderDraftUseCase @Inject constructor(
    private val repository: OrderDraftRepository
) {
    operator fun invoke(): Flow<OrderDraft> {
        return repository.observe()
    }
}

