package com.feliapp.domain.entities

fun String.toFloatSafe(): Float =
    this.replace(",", ".").toFloatOrNull() ?: 0f