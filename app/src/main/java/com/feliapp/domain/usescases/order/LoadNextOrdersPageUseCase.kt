package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.Page
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.order.OrderModel
import javax.inject.Inject

class LoadNextOrdersPageUseCase @Inject constructor(
    private val repository: OrderRepositoryInterface
) {
    suspend operator fun invoke(): Page<OrderModel> {
        return repository.loadNextPage()
    }

    fun resetPagination() = repository.resetPagination()

    suspend fun updateOrder(id: String, orderModel: OrderModel) =
        repository.updateOrder(id, orderModel)
}