package com.feliapp.domain.entities

sealed class EditProductControl {
    data object CostEdit : EditProductControl()
    data object GainEdit : EditProductControl()
    data object PriceEdit : EditProductControl()
}