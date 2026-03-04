package com.feliapp.domain.entities

data class Page<T>(
    val items: List<T>,
    val hasMore: Boolean
)