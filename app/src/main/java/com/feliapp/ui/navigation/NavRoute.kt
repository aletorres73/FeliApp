package com.feliapp.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object NavStock

@Serializable
object NavOrder

@Serializable
object NavPending

@Serializable
object NavPromotions

@Serializable
object NavLedger

@Serializable
object NavPurchases

@Serializable
object NavExpenses

@Serializable
object NavDashboard

@Serializable
object NavNotifications

@Serializable
object NavRestockReport

@Serializable
data class NavEditProduct(val productId: String)

@Serializable
object NavNewProduct

@Serializable
object NavRotationSettings
