package com.feliapp.domain.usescases.order

import com.feliapp.domain.entities.OrderDraft

class ClearOrderDraftUseCase {

    operator fun invoke(): OrderDraft = OrderDraft()
}
