package com.feliapp.domain.usescases.order

import com.feliapp.domain.interfaces.OrderDraftRepository
import javax.inject.Inject

class ClearOrderDraftUseCase @Inject constructor(private val repository: OrderDraftRepository) {

    operator fun invoke() {
        repository.clearOrder()
    }
}
