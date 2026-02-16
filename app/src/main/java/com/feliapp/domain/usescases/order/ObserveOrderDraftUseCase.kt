package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.OrderDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

class ObserveOrderDraftUseCase @Inject constructor(
    private val repository: OrderDraftRepository
) {
    operator fun invoke(): Flow<OrderDraft> {
        return repository.observe()
    }
}

//todo mover a domain
interface OrderDraftRepository {
    fun observe(): Flow<OrderDraft>

    fun update(newDraft: OrderDraft)

    fun clearOrder()

}

//todo mover a data
@Singleton
class InMemoryOrderDraftRepository @Inject constructor() : OrderDraftRepository {

    private val draft = MutableStateFlow(OrderDraft())

    override fun observe(): Flow<OrderDraft> = draft

    override fun update(newDraft: OrderDraft) {
        draft.value = newDraft
    }

    override fun clearOrder() {
        draft.value = OrderDraft()
    }
}
