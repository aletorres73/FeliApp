package com.feliapp.domain.services

import com.feliapp.domain.model.finance.Purchase
import com.feliapp.domain.model.finance.PurchaseItem
import com.feliapp.domain.model.finance.PurchaseStatus
import com.feliapp.domain.model.finance.Supplier
import com.feliapp.domain.model.product.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductPriceHistoryCalculatorTest {

    @Test
    fun `buildProductPriceHistoryIndex prorates global discount, normalizes stockLinked child and ranks active vs stale`() {
        val now = 1_760_000_000_000L
        val dayMs = 86_400_000L

        val parent = Product(id = "parent", article = "Coca 2L", saleWeight = false)
        val child = Product(
            id = "child",
            article = "Coca 2L Pack x6",
            parentId = "parent",
            stockLinked = true,
            conversionFactor = 6.0
        )
        val suppliers = listOf(
            Supplier(id = "s1", name = "Prov Vigente Caro"),
            Supplier(id = "s2", name = "Prov Vigente Barato"),
            Supplier(id = "s3", name = "Prov Antiguo Muy Barato")
        )
        val purchases = listOf(
            // Compra recibida hace 10 días con 10% descuento global sobre el pack (600 -> 540 => 90/unidad)
            Purchase(
                docId = "p1",
                supplierId = "s2",
                status = PurchaseStatus.RECEIVED,
                items = listOf(
                    PurchaseItem(
                        productId = "child",
                        article = "Coca 2L Pack x6",
                        branch = "Bebidas",
                        quantity = 1.0,
                        saleWeight = false,
                        unitCost = 600.0,
                        subtotal = 600.0
                    )
                ),
                total = 540.0,
                createdAt = now - 10 * dayMs,
                receivedAt = now - 10 * dayMs
            ),
            // Compra más reciente hace 2 días al proveedor s1 a $110/unidad
            Purchase(
                docId = "p2",
                supplierId = "s1",
                status = PurchaseStatus.RECEIVED,
                items = listOf(
                    PurchaseItem(
                        productId = "parent",
                        article = "Coca 2L",
                        branch = "Bebidas",
                        quantity = 5.0,
                        saleWeight = false,
                        unitCost = 110.0,
                        subtotal = 550.0
                    )
                ),
                total = 550.0,
                createdAt = now - 2 * dayMs,
                receivedAt = now - 2 * dayMs
            ),
            // Compra antigua (>60d) a $70/unidad: debe marcarse isStale=true y quedar debajo de los vigentes
            Purchase(
                docId = "p3",
                supplierId = "s3",
                status = PurchaseStatus.RECEIVED,
                items = listOf(
                    PurchaseItem(
                        productId = "parent",
                        article = "Coca 2L",
                        branch = "Bebidas",
                        quantity = 2.0,
                        saleWeight = false,
                        unitCost = 70.0,
                        subtotal = 140.0
                    )
                ),
                total = 140.0,
                createdAt = now - 75 * dayMs,
                receivedAt = now - 75 * dayMs
            ),
            // Borrador debe ignorarse
            Purchase(
                docId = "p4",
                supplierId = "s1",
                status = PurchaseStatus.DRAFT,
                items = listOf(
                    PurchaseItem(
                        productId = "parent",
                        article = "Coca 2L",
                        branch = "Bebidas",
                        quantity = 1.0,
                        saleWeight = false,
                        unitCost = 50.0,
                        subtotal = 50.0
                    )
                ),
                total = 50.0,
                createdAt = now - dayMs
            )
        )

        val index = buildProductPriceHistoryIndex(
            purchases = purchases,
            products = listOf(parent, child),
            suppliers = suppliers,
            now = now
        )

        val summary = getProductPriceSummary(index, child)
        assertNotNull(summary)
        assertEquals("parent", summary!!.canonicalProductId)
        assertEquals(3, summary.entries.size)
        assertEquals(110.0, summary.latestEntry!!.effectiveUnitCost, 0.001)
        assertEquals("s2", summary.bestSupplier!!.supplierId)
        assertEquals(90.0, summary.bestSupplier!!.lastEffectiveUnitCost, 0.001)
        assertTrue(summary.suppliersRanking.last().isStale)

        val comparison = compareDraftCostAgainstHistory(
            summary = summary,
            draftUnitCost = 121.0,
            currentSupplierId = "s1"
        )
        assertNotNull(comparison)
        assertEquals(10.0, comparison!!.deltaVsSameSupplierPercent!!, 0.01)
        assertEquals("s2", comparison.cheaperAlternative!!.supplierId)
        assertEquals(31.0, comparison.cheaperAlternative!!.savingsAmount, 0.001)
    }
}
