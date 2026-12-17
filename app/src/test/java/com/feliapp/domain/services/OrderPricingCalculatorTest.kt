package com.feliapp.domain.services

import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.promotion.Promotion
import com.feliapp.domain.model.promotion.PromotionComboGroup
import com.feliapp.domain.model.promotion.PromotionComboItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderPricingCalculatorTest {
    private val calculator = OrderPricingCalculator()
    private val now = 1_760_000_000_000L

    private fun makePromo(
        id: String = "PROMO-1",
        name: String = "Promo",
        type: String = "COMBO",
        comboMode: String? = "ALL_PRODUCTS",
        productIds: List<String> = emptyList(),
        comboItems: List<PromotionComboItem> = emptyList(),
        discountType: String = "FIXED_PRICE",
        discountValue: Double = 0.0,
        minMarginPercent: Double = 10.0
    ) = Promotion(
        id = id,
        name = name,
        type = type,
        comboMode = comboMode,
        productIds = productIds,
        comboItems = comboItems,
        discountType = discountType,
        discountValue = discountValue,
        minQuantity = 1,
        startAt = now - 3_600_000L,
        endAt = now + 3_600_000L,
        active = true,
        minMarginPercent = minMarginPercent
    )

    @Test
    fun `applies ALL_PRODUCTS combo multiple times in same order`() {
        val pan =
            Product(id = "PAN", article = "Pan dulce", cost = 2000f, price = 3500f, active = true)
        val sidra =
            Product(id = "SIDRA", article = "Sidra", cost = 1500f, price = 2500f, active = true)
        val combo = makePromo(
            id = "COMBO-NAV",
            name = "Combo Mesa Dulce",
            productIds = listOf("PAN", "SIDRA"),
            comboItems = listOf(PromotionComboItem("PAN", 1.0), PromotionComboItem("SIDRA", 1.0)),
            discountType = "FIXED_PRICE",
            discountValue = 5000.0
        )

        val result = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "PAN",
                    article = "Pan dulce",
                    unitPrice = 3500.0,
                    quantity = 2f,
                    subtotal = 7000.0
                ),
                OrderItem(
                    productId = "SIDRA",
                    article = "Sidra",
                    unitPrice = 2500.0,
                    quantity = 2f,
                    subtotal = 5000.0
                )
            ),
            products = listOf(pan, sidra),
            promotions = listOf(combo),
            manualDiscount = 0.0,
            now = now
        )

        assertEquals(12000.0, result.summary.grossSubtotal, 0.01)
        assertEquals(2000.0, result.summary.promotionDiscount, 0.01)
        assertEquals(10000.0, result.summary.total, 0.01)
    }

    @Test
    fun `applies combo with weighted products, x10 margin floor and remainder`() {
        val jamon = Product(
            id = "JAMON",
            article = "Jamón",
            saleWeight = true,
            cost = 1000f,
            price = 1500f,
            active = true
        )
        val pionono = Product(
            id = "PIONONO",
            article = "Pionono",
            saleWeight = false,
            cost = 1200f,
            price = 2000f,
            active = true
        )
        val combo = makePromo(
            id = "COMBO-PIONONO",
            name = "Combo Pionono",
            productIds = listOf("JAMON", "PIONONO"),
            comboItems = listOf(
                PromotionComboItem("JAMON", 0.2),
                PromotionComboItem("PIONONO", 1.0)
            ),
            discountType = "FIXED_PRICE",
            discountValue = 4200.0,
            minMarginPercent = 10.0
        )

        val result = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "JAMON",
                    article = "Jamón",
                    unitPrice = 1500.0,
                    quantity = 0.3f,
                    subtotal = 4500.0
                ),
                OrderItem(
                    productId = "PIONONO",
                    article = "Pionono",
                    unitPrice = 2000.0,
                    quantity = 1f,
                    subtotal = 2000.0
                )
            ),
            products = listOf(jamon, pionono),
            promotions = listOf(combo),
            manualDiscount = 0.0,
            now = now
        )

        assertEquals(5700.0, result.summary.total, 0.01)
        assertEquals(800.0, result.summary.promotionDiscount, 0.01)
        val promoJamon =
            result.items.first { it.productId == "JAMON" && it.promotionId == "COMBO-PIONONO" }
        val remJamon = result.items.first { it.productId == "JAMON" && it.promotionId == null }
        assertEquals(0.2f, promoJamon.quantity, 0.001f)
        assertEquals(2520.0, promoJamon.subtotal, 0.01)
        assertEquals(1260.0, promoJamon.unitPrice, 0.01)
        assertEquals(0.1f, remJamon.quantity, 0.001f)
        assertEquals(1500.0, remJamon.subtotal, 0.01)

        // Margin floor x10: cost = 3200 -> 10% min margin = 3520
        val lowCombo = combo.copy(discountValue = 3000.0)
        val protectedRes = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "JAMON",
                    unitPrice = 1500.0,
                    quantity = 0.2f,
                    subtotal = 3000.0
                ),
                OrderItem(
                    productId = "PIONONO",
                    unitPrice = 2000.0,
                    quantity = 1f,
                    subtotal = 2000.0
                )
            ),
            products = listOf(jamon, pionono),
            promotions = listOf(lowCombo),
            manualDiscount = 0.0,
            now = now
        )
        assertEquals(3520.0, protectedRes.summary.total, 0.01)
    }

    @Test
    fun `prioritizes combo with highest real savings across discount types`() {
        val a = Product(id = "A", cost = 2000f, price = 5000f, active = true)
        val b = Product(id = "B", cost = 2000f, price = 5000f, active = true)
        val pct40 = makePromo(
            id = "PCT-40",
            productIds = listOf("A", "B"),
            comboItems = listOf(PromotionComboItem("A", 1.0), PromotionComboItem("B", 1.0)),
            discountType = "PERCENT",
            discountValue = 40.0
        )
        val amt1500 = makePromo(
            id = "AMT-1500",
            productIds = listOf("A", "B"),
            comboItems = listOf(PromotionComboItem("A", 1.0), PromotionComboItem("B", 1.0)),
            discountType = "AMOUNT",
            discountValue = 1500.0
        )

        val result = calculator.calculate(
            sourceItems = listOf(
                OrderItem(productId = "A", unitPrice = 5000.0, quantity = 1f, subtotal = 5000.0),
                OrderItem(productId = "B", unitPrice = 5000.0, quantity = 1f, subtotal = 5000.0)
            ),
            products = listOf(a, b),
            promotions = listOf(amt1500, pct40),
            manualDiscount = 0.0,
            now = now
        )

        assertEquals("PCT-40", result.appliedPromotions.first().id)
        assertEquals(6000.0, result.summary.total, 0.01)
    }

    @Test
    fun `PromotionFinancialsCalculator computes live margin and suggested adjustment`() {
        val jamon =
            Product(id = "JAMON", saleWeight = true, cost = 1000f, price = 1500f, active = true)
        val pionono =
            Product(id = "PIONONO", saleWeight = false, cost = 1200f, price = 2000f, active = true)
        val promo = makePromo(
            productIds = listOf("JAMON", "PIONONO"),
            comboItems = listOf(
                PromotionComboItem("JAMON", 0.2),
                PromotionComboItem("PIONONO", 1.0)
            ),
            discountType = "FIXED_PRICE",
            discountValue = 3360.0,
            minMarginPercent = 15.0
        )

        val fin = PromotionFinancialsCalculator.calculate(promo, listOf(jamon, pionono))
        assertEquals(5000.0, fin.regularTotal, 0.01)
        assertEquals(3200.0, fin.costTotal, 0.01)
        assertEquals(3360.0, fin.proposedTotal, 0.01)
        assertEquals(3680.0, fin.minAllowedTotal, 0.01)
        assertEquals(3680.0, fin.effectiveTotal, 0.01)
        assertEquals(5.0, fin.resultingMarginPercent!!, 0.01)
        assertTrue(fin.isBelowMinMargin)
        assertFalse(fin.isBelowCost)
        assertEquals(5.0, fin.suggestedMinMarginPercent, 0.01)
    }

    @Test
    fun `applies 1-group mix and match combo across different and identical items`() {
        val mozza = Product(
            id = "PZ-MOZ",
            article = "Pizza Mozza",
            cost = 3500f,
            price = 6500f,
            active = true
        )
        val fugazzeta = Product(
            id = "PZ-FUG",
            article = "Pizza Fugazzeta",
            cost = 4500f,
            price = 8500f,
            active = true
        )
        val calabresa = Product(
            id = "PZ-CAL",
            article = "Pizza Calabresa",
            cost = 5500f,
            price = 10500f,
            active = true
        )

        val pizzaDoble = Promotion(
            id = "PIZZA-DOBLE",
            name = "Combo Pizza Doble",
            type = "COMBO",
            comboMode = "ONE_PER_GROUP",
            productIds = listOf("PZ-MOZ", "PZ-FUG", "PZ-CAL"),
            comboGroups = listOf(
                PromotionComboGroup(
                    id = "G-PIZZAS",
                    name = "Pizzas Listas",
                    productIds = listOf("PZ-MOZ", "PZ-FUG", "PZ-CAL"),
                    quantity = 2.0,
                    acceptAnyProduct = false
                )
            ),
            discountType = "PERCENT",
            discountValue = 10.0,
            minQuantity = 1,
            startAt = now - 3_600_000L,
            endAt = now + 3_600_000L,
            active = true,
            minMarginPercent = 10.0
        )

        // 1 Mozza + 1 Fugazzeta -> 10% OFF ($1500)
        val mixTwo = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "PZ-MOZ",
                    unitPrice = 6500.0,
                    quantity = 1f,
                    subtotal = 6500.0
                ),
                OrderItem(
                    productId = "PZ-FUG",
                    unitPrice = 8500.0,
                    quantity = 1f,
                    subtotal = 8500.0
                )
            ),
            products = listOf(mozza, fugazzeta, calabresa),
            promotions = listOf(pizzaDoble),
            manualDiscount = 0.0,
            now = now
        )
        assertEquals(1500.0, mixTwo.summary.promotionDiscount, 0.01)
        assertEquals(13500.0, mixTwo.summary.total, 0.01)

        // 2 Mozza -> 10% OFF ($1300)
        val sameTwo = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "PZ-MOZ",
                    unitPrice = 6500.0,
                    quantity = 2f,
                    subtotal = 13000.0
                )
            ),
            products = listOf(mozza, fugazzeta, calabresa),
            promotions = listOf(pizzaDoble),
            manualDiscount = 0.0,
            now = now
        )
        assertEquals(1300.0, sameTwo.summary.promotionDiscount, 0.01)
        assertEquals(11700.0, sameTwo.summary.total, 0.01)

        // 4 pizzas -> 2 combos applied
        val fourPizzas = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "PZ-CAL",
                    unitPrice = 10500.0,
                    quantity = 2f,
                    subtotal = 21000.0
                ),
                OrderItem(
                    productId = "PZ-MOZ",
                    unitPrice = 6500.0,
                    quantity = 2f,
                    subtotal = 13000.0
                )
            ),
            products = listOf(mozza, fugazzeta, calabresa),
            promotions = listOf(pizzaDoble),
            manualDiscount = 0.0,
            now = now
        )
        assertEquals(3400.0, fourPizzas.summary.promotionDiscount, 0.01)
        assertEquals(30600.0, fourPizzas.summary.total, 0.01)

        // PromotionFinancialsCalculator computes averages even with acceptAnyProduct = true
        val fin = PromotionFinancialsCalculator.calculate(
            pizzaDoble.copy(comboGroups = listOf(pizzaDoble.comboGroups[0].copy(acceptAnyProduct = true))),
            listOf(mozza, fugazzeta, calabresa)
        )
        assertEquals(17000.0, fin.regularTotal, 0.01)
        assertEquals(9000.0, fin.costTotal, 0.01)
        assertEquals(15300.0, fin.proposedTotal, 0.01)
    }
}
