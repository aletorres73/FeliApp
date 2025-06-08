package com.feliapp.data.model

sealed class ProductAction {
    data object Edit : ProductAction()
    data object Delete : ProductAction()
}