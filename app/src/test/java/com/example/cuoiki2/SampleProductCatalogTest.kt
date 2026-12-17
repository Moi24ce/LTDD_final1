package com.example.cuoiki2

import com.example.cuoiki2.repository.SampleProductCatalog
import com.example.cuoiki2.util.categories
import com.example.cuoiki2.util.formatPrice
import com.example.cuoiki2.util.matchesCategory
import com.example.cuoiki2.util.parsePrice
import com.example.cuoiki2.util.productCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleProductCatalogTest {

    @Test
    fun categoriesAndProductCategoriesAreSynchronized() {
        val expected = listOf(
            "Cà phê",
            "Trà",
            "Trà sữa",
            "Sữa chua",
            "Nước ép",
            "Sinh tố",
            "Soda",
            "Đá xay"
        )
        assertEquals(expected, productCategories)
        assertEquals(listOf("Tất cả") + expected, categories)
    }

    @Test
    fun sampleCatalogContains32ValidUniqueProductsAcrossAllCategories() {
        val entries = SampleProductCatalog.items
        assertEquals("Expected 32 sample drink products", 32, entries.size)

        val docIds = entries.map { it.docId }
        val normalizedNames = entries.map { SampleProductCatalog.normalizeProductName(it.product.name) }
        val imageUrls = entries.map { it.product.imageUrl }

        assertEquals("Duplicate docId found", entries.size, docIds.toSet().size)
        assertEquals("Duplicate product name found", entries.size, normalizedNames.toSet().size)
        assertEquals("Duplicate imageUrl found", entries.size, imageUrls.toSet().size)

        val coveredCategories = entries.map { it.product.category }.toSet()
        assertEquals(productCategories.toSet(), coveredCategories)

        val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")
        entries.forEach { entry ->
            val p = entry.product
            assertTrue("Blank name for ${entry.docId}", p.name.isNotBlank())
            assertTrue("Invalid category ${p.category}", p.category in productCategories)
            assertTrue("Invalid colorHex ${p.colorHex}", hexRegex.matches(p.colorHex))
            assertTrue("Invalid imageUrl ${p.imageUrl}", p.imageUrl.startsWith("https://"))
            assertTrue("Stock out of 30..100 for ${p.name}: ${p.stock}", p.stock in 30..100)

            val priceM = parsePrice(p.price)
            val priceL = parsePrice(p.priceL)
            assertTrue("Price M out of range for ${p.name}: ${p.price}", priceM in 20_000L..55_000L)
            assertTrue("Price L out of range for ${p.name}: ${p.priceL}", priceL in 20_000L..55_000L)
            assertTrue("Price L must be >= Price M for ${p.name}", priceL >= priceM)
            assertEquals("Price M format mismatch for ${p.name}", formatPrice(priceM), p.price)
            assertEquals("Price L format mismatch for ${p.name}", formatPrice(priceL), p.priceL)

            assertEquals(p.price, p.priceForSize("M"))
            assertEquals(p.priceL, p.priceForSize("L"))
        }
    }

    @Test
    fun filterMissingProductsPreventsDuplicatesOnRepeatedSeeding() {
        val allEntries = SampleProductCatalog.items

        // 1. Empty Firestore -> all 32 should be added
        val firstRun = SampleProductCatalog.filterMissingProducts(
            existingDocIds = emptySet(),
            existingNames = emptySet()
        )
        assertEquals(32, firstRun.size)

        // 2. Second run after seeding -> 0 added (all 32 skipped by docId)
        val secondRun = SampleProductCatalog.filterMissingProducts(
            existingDocIds = allEntries.map { it.docId }.toSet(),
            existingNames = emptySet()
        )
        assertEquals(0, secondRun.size)

        // 3. Existing manually-added products with different docId & different casing/spacing -> skipped
        val partialRun = SampleProductCatalog.filterMissingProducts(
            existingDocIds = setOf("custom_id_1", "custom_id_2"),
            existingNames = setOf("  BẠC  XỈU ", "trà đào cam sả")
        )
        assertEquals(30, partialRun.size)
        assertFalse(partialRun.any { it.docId == "sample_bac_xiu" })
        assertFalse(partialRun.any { it.docId == "sample_tra_dao_cam_sa" })
    }

    @Test
    fun categoryMatchingHandlesAllCategoriesAndCaseInsensitivity() {
        assertTrue(matchesCategory("Nước ép", "Tất cả"))
        assertTrue(matchesCategory("Nước ép", "Nước ép"))
        assertTrue(matchesCategory("  nước ép ", "Nước ép"))
        assertTrue(matchesCategory("Đá xay", "Đá xay"))
        assertFalse(matchesCategory("Soda", "Sinh tố"))
    }
}
