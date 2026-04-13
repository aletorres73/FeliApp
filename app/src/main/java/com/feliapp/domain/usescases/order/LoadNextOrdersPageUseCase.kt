package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.Page
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderQueryConfig
import javax.inject.Inject

class LoadNextOrdersPageUseCase @Inject constructor(
    private val repository: OrderRepositoryInterface
) {
    suspend operator fun invoke(config: OrderQueryConfig, isFirstPage: Boolean): Page<OrderModel> {
        return repository.loadNextPage(config, isFirstPage)
    }

    fun resetPagination() = repository.resetPagination()

    suspend fun updateOrder(id: String, orderModel: OrderModel) =
        repository.updateOrder(id, orderModel)
}