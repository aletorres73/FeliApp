package com.feliapp.domain.model.product

sealed class AddProductResult {
    data object Success : AddProductResult()
    data object AlreadyExists : AddProductResult()
    data class Error(val exception: Exception) : AddProductResult()
}
