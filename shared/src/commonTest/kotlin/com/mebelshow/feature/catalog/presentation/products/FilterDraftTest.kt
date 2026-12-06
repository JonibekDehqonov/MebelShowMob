package com.mebelshow.feature.catalog.presentation.products

import androidx.compose.runtime.saveable.SaverScope
import com.mebelshow.feature.catalog.presentation.activeCount
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductSort
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class FilterDraftTest {
    private val full = ProductFilter(
        categories = setOf("sofas", "beds"),
        minPrice = 100,
        maxPrice = 5000,
        material = "Дуб",
        color = "Белый",
        onlyDiscounted = true,
        sort = ProductSort.Cheap,
    )

    @Test
    fun unchangedDraftGivesTheSameFilter() {
        assertEquals(full, full.toDraft().applyTo(full))
    }

    @Test
    fun emptyDraftKeepsOnlyTheSortOrder() {
        assertEquals(ProductFilter(sort = ProductSort.Cheap), FilterDraft().applyTo(full))
    }

    @Test
    fun reversedPricesAreSwapped() {
        val filter = FilterDraft(minPrice = "5000", maxPrice = "100").applyTo(ProductFilter())

        assertEquals(100, filter.minPrice)
        assertEquals(5000, filter.maxPrice)
    }

    @Test
    fun oneBoundIsEnough() {
        val filter = FilterDraft(minPrice = "5000").applyTo(ProductFilter())

        assertEquals(5000, filter.minPrice)
        assertEquals(null, filter.maxPrice)
    }

    @Test
    fun priceInputKeepsOnlyDigitsThatFitAnInt() {
        assertEquals("5000", "5 000 с.".toPriceInput())
        assertEquals("", "-,٣".toPriceInput())
        assertEquals("999999999", "99999999999999".toPriceInput())
    }

    @Test
    fun priceRangeCountsAsOneCondition() {
        assertEquals(6, full.activeCount)
        assertEquals(1, ProductFilter(maxPrice = 100, sort = ProductSort.New).activeCount)
    }

    @Test
    fun draftSurvivesRotation() {
        listOf(full.toDraft(), FilterDraft()).forEach { draft ->
            val saved = with(FilterDraftSaver) { SaverScope { true }.save(draft) }

            assertEquals(draft, FilterDraftSaver.restore(assertNotNull(saved)))
        }
    }
}
