package com.feliapp.domain.entities

enum class OrderStatus {
    DRAFT,
    CONFIRMED,
    CANCELLED,
    PENDING,
}

enum class OrderPayStatus {
    PENDING,
    PAID
}