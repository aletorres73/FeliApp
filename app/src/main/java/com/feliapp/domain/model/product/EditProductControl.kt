package com.feliapp.domain.model.product

sealed class EditProductControl {
    data object CostEdit : EditProductControl()
    data object GainEdit : EditProductControl()
    data object PriceEdit : EditProductControl()
}