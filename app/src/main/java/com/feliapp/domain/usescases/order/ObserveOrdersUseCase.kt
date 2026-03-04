package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.order.OrderModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveOrdersUseCase @Inject constructor(
    private val repository: OrderRepositoryInterface
) {
    operator fun invoke(): Flow<List<OrderModel>> {
        return repository.observeOrders()

    }
}