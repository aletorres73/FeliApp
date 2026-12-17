package com.feliapp.domain.model.order

data class OrderCreditNoteItem(
    val productId: String = "",
    val article: String = "",
    val quantity: Double = 0.0
)

data class OrderCreditNote(
    val id: String = "",
    val amount: Double = 0.0,
    val reason: String = "",
    val stockReturned: Boolean = false,
    val returnedItems: List<OrderCreditNoteItem> = emptyList(),
    val clientId: String? = null,
    val refundDisposition: String? = "CREDIT",
    val refundAccountId: String? = null,
    val reopenedPayment: Boolean = false,
    val reopenedAmount: Double = 0.0,
    val createdAt: Long = 0L
)
