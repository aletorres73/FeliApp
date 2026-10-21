package com.feliapp.domain.model.product

sealed class ProductAction {
    data object Edit : ProductAction()
    data object Delete : ProductAction()
    data object AddToOrder : ProductAction()
    data object ToggleExpand : ProductAction()
}