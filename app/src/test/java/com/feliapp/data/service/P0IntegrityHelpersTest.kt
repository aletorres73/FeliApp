package com.feliapp.data.service

import com.feliapp.domain.entities.computeSha256Hex
import com.feliapp.domain.model.product.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream

class P0IntegrityHelpersTest {

    @Test
    fun `resolveCostChangeSource returns REVIEW when pricingReviewPending clears`() {
        val current = Product(id = "p1", cost = 100f, pricingReviewPending = true)
        val updated = current.copy(price = 150f, pricingReviewPending = false)

        assertEquals("REVIEW", resolveCostChangeSource(current, updated))
    }

    @Test
    fun `resolveCostChangeSource returns MANUAL when cost changes without review transition`() {
        val current = Product(id = "p1", cost = 100f, pricingReviewPending = false)
        val updated = current.copy(cost = 120f)

        assertEquals("MANUAL", resolveCostChangeSource(current, updated))
    }

    @Test
    fun `resolveCostChangeSource returns null when neither cost nor review changes`() {
        val current = Product(id = "p1", cost = 100f, price = 150f, pricingReviewPending = false)
        val updated = current.copy(price = 160f)

        assertNull(resolveCostChangeSource(current, updated))
    }

    @Test
    fun `computeSha256Hex returns lowercase 64-char digest`() {
        val digest =
            computeSha256Hex(ByteArrayInputStream("feliapp-test".toByteArray(Charsets.UTF_8)))
        assertEquals(64, digest.length)
        assertEquals("00fe4c446e8c28ce5dd6681c7bfdc530fe8058e349edc7d207061512e9045e63", digest)
    }
}
