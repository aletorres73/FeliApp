package com.feliapp.domain.services

import com.feliapp.domain.model.customers.CustomerPricingMode
import com.feliapp.domain.model.customers.CustomerPricingPolicy
import com.feliapp.domain.model.order.OrderItem
import com.feliapp.domain.model.product.ComboComponent
import com.feliapp.domain.model.product.Product
import com.feliapp.domain.model.product.VolumePrice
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

    @Test
    fun `internal cost mode charges exact unit cost without rounding and ignores volume and promos`() {
        val p1 = Product(
            id = "P1",
            article = "Galletitas",
            cost = 834.5f,
            price = 1500f,
            active = true,
            volumePrices = listOf(
                VolumePrice(
                    fromQuantity = "2",
                    specialPrice = "1200",
                    gains = "20"
                )
            )
        )
        val weightProd = Product(
            id = "W1",
            article = "Queso",
            saleWeight = true,
            cost = 312.25f,
            price = 600f,
            active = true
        )
        val comboProd = Product(
            id = "C1",
            article = "Combo",
            cost = 0f,
            price = 3000f,
            isCombo = true,
            comboComponents = listOf(ComboComponent("P1", 2, 2500.0)),
            active = true
        )
        val promo = makePromo(
            id = "PR-1",
            type = "ROTATION",
            productIds = listOf("P1"),
            discountType = "PERCENT",
            discountValue = 30.0
        )

        val result = calculator.calculate(
            sourceItems = listOf(
                OrderItem(productId = "P1", quantity = 2f, unitPrice = 1500.0, subtotal = 3000.0),
                OrderItem(
                    productId = "W1",
                    quantity = 0.5f,
                    unitPrice = 600.0,
                    subtotal = 3000.0,
                    saleWeight = true
                ),
                OrderItem(productId = "C1", quantity = 1f, unitPrice = 3000.0, subtotal = 3000.0)
            ),
            products = listOf(p1, weightProd, comboProd),
            promotions = listOf(promo),
            manualDiscount = 0.0,
            now = now,
            customerPolicy = CustomerPricingPolicy(
                pricingMode = CustomerPricingMode.INTERNAL_COST,
                discountPercent = 20.0,
                stackWithPromotions = true
            )
        )

        assertEquals(CustomerPricingMode.INTERNAL_COST, result.summary.pricingMode)
        assertEquals("NONE", result.summary.rounding.mode)
        assertEquals(0.0, result.summary.rounding.adjustment, 0.01)
        assertEquals(4899.25, result.summary.totalBeforeRounding, 0.01)
        assertEquals(4899.25, result.summary.total, 0.01)
        assertTrue(result.appliedPromotions.isEmpty())
    }

    @Test
    fun `customer discount respects cost floor and volume stacking policy`() {
        val p1 = Product(
            id = "P1",
            article = "Prod 1",
            cost = 600f,
            price = 1000f,
            active = true,
            volumePrices = listOf(
                VolumePrice(
                    fromQuantity = "3",
                    specialPrice = "900",
                    gains = "20"
                )
            )
        )
        val p2 = Product(id = "P2", article = "Prod 2", cost = 1300f, price = 1500f, active = true)

        // Floor test: 20% on 1500 = 1200 -> clamped to cost 1300
        val floored = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "P2",
                    quantity = 1f,
                    unitPrice = 1500.0,
                    subtotal = 1500.0
                )
            ),
            products = listOf(p2),
            promotions = emptyList(),
            manualDiscount = 0.0,
            now = now,
            customerPolicy = CustomerPricingPolicy(discountPercent = 20.0)
        )
        assertEquals(1300.0, floored.items.first().unitPrice, 0.01)
        assertEquals(200.0, floored.summary.customerDiscount, 0.01)

        // Volume no-stack: customer 15% (850) beats volume (900)
        val noStack = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "P1",
                    quantity = 3f,
                    unitPrice = 1000.0,
                    subtotal = 3000.0
                )
            ),
            products = listOf(p1),
            promotions = emptyList(),
            manualDiscount = 0.0,
            now = now,
            customerPolicy = CustomerPricingPolicy(
                discountPercent = 15.0,
                stackWithVolumePrices = false
            )
        )
        assertEquals(850.0, noStack.items.first().unitPrice, 0.01)
        assertEquals(0.0, noStack.summary.volumeDiscount, 0.01)
        assertEquals(450.0, noStack.summary.customerDiscount, 0.01)

        // Volume stack: volume (900) + customer 10% = 810
        val withStack = calculator.calculate(
            sourceItems = listOf(
                OrderItem(
                    productId = "P1",
                    quantity = 3f,
                    unitPrice = 1000.0,
                    subtotal = 3000.0
                )
            ),
            products = listOf(p1),
            promotions = emptyList(),
            manualDiscount = 0.0,
            now = now,
            customerPolicy = CustomerPricingPolicy(
                discountPercent = 10.0,
                stackWithVolumePrices = true
            )
        )
        assertEquals(810.0, withStack.items.first().unitPrice, 0.01)
        assertEquals(300.0, withStack.summary.volumeDiscount, 0.01)
        assertEquals(270.0, withStack.summary.customerDiscount, 0.01)
    }

    @Test
    fun `customer discount controls stacking vs best-benefit with combo promotions`() {
        val burger =
            Product(id = "B1", article = "Burger", cost = 1000f, price = 2000f, active = true)
        val drink =
            Product(id = "D1", article = "Gaseosa", cost = 500f, price = 1000f, active = true)
        val combo = makePromo(
            id = "COMBO-1",
            name = "Combo",
            type = "COMBO",
            productIds = listOf("B1", "D1"),
            comboItems = listOf(PromotionComboItem("B1", 1.0), PromotionComboItem("D1", 1.0)),
            discountType = "PERCENT",
            discountValue = 15.0,
            minMarginPercent = 10.0
        )

        val customerBeatsCombo = calculator.calculate(
            sourceItems = listOf(
                OrderItem(productId = "B1", unitPrice = 2000.0, quantity = 1f, subtotal = 2000.0),
                OrderItem(productId = "D1", unitPrice = 1000.0, quantity = 1f, subtotal = 1000.0)
            ),
            products = listOf(burger, drink),
            promotions = listOf(combo),
            manualDiscount = 0.0,
            now = now,
            customerPolicy = CustomerPricingPolicy(
                discountPercent = 25.0,
                stackWithPromotions = false
            )
        )
        assertTrue(customerBeatsCombo.appliedPromotions.isEmpty())
        assertEquals(750.0, customerBeatsCombo.summary.customerDiscount, 0.01)
        assertEquals(2250.0, customerBeatsCombo.summary.total, 0.01)

        val stackedCombo = calculator.calculate(
            sourceItems = listOf(
                OrderItem(productId = "B1", unitPrice = 2000.0, quantity = 1f, subtotal = 2000.0),
                OrderItem(productId = "D1", unitPrice = 1000.0, quantity = 1f, subtotal = 1000.0)
            ),
            products = listOf(burger, drink),
            promotions = listOf(combo),
            manualDiscount = 0.0,
            now = now,
            customerPolicy = CustomerPricingPolicy(
                discountPercent = 10.0,
                stackWithPromotions = true
            )
        )
        assertEquals(1, stackedCombo.appliedPromotions.size)
        assertEquals(450.0, stackedCombo.summary.promotionDiscount, 0.01)
        assertEquals(255.0, stackedCombo.summary.customerDiscount, 0.01)
        assertEquals(2295.0, stackedCombo.summary.totalBeforeRounding, 0.01)
        assertEquals(2300.0, stackedCombo.summary.total, 0.01)
    }
}
