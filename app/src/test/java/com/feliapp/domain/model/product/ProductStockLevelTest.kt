package com.feliapp.domain.model.product

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductStockLevelTest {

    @Test
    fun `stockLevel uses custom minStock when positive and falls back to global otherwise`() {
        val settings = RotationSettings(lowStock = 3, lowWeight = 0.5f)

        val unitCustom = Product(id = "1", stock = 5, saleWeight = false, minStock = 5.0)
        assertEquals(StockLevel.LOW, unitCustom.stockLevel(settings = settings))

        val unitCustomOk = unitCustom.copy(stock = 6)
        assertEquals(StockLevel.OK, unitCustomOk.stockLevel(settings = settings))

        val unitZeroMin = Product(id = "2", stock = 4, saleWeight = false, minStock = 0.0)
        assertEquals(StockLevel.OK, unitZeroMin.stockLevel(settings = settings))

        val weightCustom = Product(id = "3", weight = 1.2f, saleWeight = true, minStock = 1.5)
        assertEquals(StockLevel.LOW, weightCustom.stockLevel(settings = settings))

        val weightCritical = weightCustom.copy(weight = 0f)
        assertEquals(StockLevel.CRITICAL, weightCritical.stockLevel(settings = settings))
    }
}
