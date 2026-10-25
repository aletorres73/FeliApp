package com.feliapp.domain.model.product

data class RotationSettings(
    val salesHistoryDays: Int = 90,
    val analysisWindowDays: Int = 30,
    val inactivityDays: Int = 20,
    val highRotationThreshold: Float = 0.4f,
    val mediumRotationThreshold: Float = 0.1f,
    val targetDaysOfStock: Int = 14,
    val highDailyProfitThreshold: Float = 5000f,
    val mediumDailyProfitThreshold: Float = 1500f,
    val lowStock: Int = 3,
    val lowWeight: Float = 0.3f
)
