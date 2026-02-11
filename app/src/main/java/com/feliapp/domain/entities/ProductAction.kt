package com.feliapp.domain.entities

sealed class ProductAction {
    data object Edit : ProductAction()
    data object Delete : ProductAction()
    data object AddToOrder : ProductAction()
}