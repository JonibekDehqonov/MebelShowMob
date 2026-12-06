package com.mebelshow.feature.catalog.presentation.products

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mebelshow.app.main.MainTab
import com.mebelshow.core.design.theme.pageBackground
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.catalog.domain.FilterOptions
import com.mebelshow.feature.catalog.domain.PriceLimits
import com.mebelshow.feature.catalog.presentation.city.CitySheetContent
import com.mebelshow.feature.catalog.presentation.city.CityUiState
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductSort
import com.mebelshow.testing.InApp
import com.mebelshow.testing.NoGridActions
import com.mebelshow.testing.ScreenshotConfig
import com.mebelshow.testing.category
import com.mebelshow.testing.city
import com.mebelshow.testing.renderScreenshot
import com.mebelshow.testing.sampleFeed
import kotlin.test.Test
import kotlin.test.assertTrue

class CatalogScreenshotTest {
    private val controls = CatalogControls({}, {}, {}, {}, {})
    private val filter = ProductFilter(
        categories = setOf("category-1", "category-12"),
        minPrice = 1000,
        onlyDiscounted = true,
        sort = ProductSort.Discount,
    )
    private val choices = FilterChoices(
        categories = UiState.Content(List(14) { category("category-$it", name = "Категория ${it + 1}") }),
        options = UiState.Content(
            FilterOptions(listOf("Дуб", "МДФ", "Экокожа"), listOf("Белый", "Серый"), PriceLimits(50, 45_000)),
        ),
    )

    @Test
    fun catalogIsDrawnInBothThemes() {
        drawCatalog("catalog-light", CatalogUiState(ProductFilter(), sampleFeed()))
        drawCatalog("catalog-dark", CatalogUiState(filter, sampleFeed()), ScreenshotConfig(darkTheme = true), "Худжанд")
    }

    @Test
    fun everyStateIsDrawn() {
        val nothing = sampleFeed(emptyList(), total = 0)

        drawCatalog("catalog-loading", CatalogUiState(ProductFilter()))
        drawCatalog("catalog-offline", CatalogUiState(ProductFilter(), UiState.Error(AppError.Offline)))
        drawCatalog("catalog-empty", CatalogUiState(filter, nothing), cityName = "Худжанд")
    }

    @Test
    fun catalogFitsNarrowPhoneInEveryLanguage() {
        listOf("ru", "tg", "uz").forEach { language ->
            val config = ScreenshotConfig(language = language, widthDp = 360)

            drawCatalog("catalog-narrow-$language", CatalogUiState(filter, sampleFeed()), config)
        }
    }

    @Test
    fun sheetsAreDrawnInEveryLanguage() {
        listOf("ru", "tg", "uz").forEach { language ->
            val config = ScreenshotConfig(language = language, widthDp = 360, darkTheme = language == "tg")

            drawSheet("sheet-filter-$language", config) { Filter(choices) }
            drawSheet("sheet-filter-empty-$language", config) { Filter(choices, FilterDraft()) }
            drawSheet("sheet-sort-$language", config) { SortSheetContent(ProductSort.Cheap, onChoose = {}) }
        }
    }

    @Test
    fun sheetsAreDrawnWithLargeFontAndWithoutNetwork() {
        val largeFont = ScreenshotConfig(language = "tg", widthDp = 360, fontScale = 1.5f)
        val offline = UiState.Error(AppError.Offline)

        drawSheet("sheet-filter-large-font", largeFont) { Filter(choices) }
        drawSheet("sheet-filter-loading") { Filter(FilterChoices()) }
        drawSheet("sheet-filter-offline") { Filter(choices.copy(options = offline)) }
        drawSheet("sheet-city-offline") { Cities(CityUiState(offline)) }
    }

    @Test
    fun citySheetIsDrawnInBothThemes() {
        val cities = UiState.Content(List(25) { city("city-$it", name = "Город ${it + 1}") })

        drawSheet("sheet-city-light") { Cities(CityUiState(cities)) }
        drawSheet("sheet-city-dark", ScreenshotConfig(darkTheme = true)) { Cities(CityUiState(cities, "city-2")) }
    }

    @Composable
    private fun Filter(choices: FilterChoices, draft: FilterDraft = filter.toDraft()) =
        FilterSheetContent(draft, choices, onChange = {}, onRetry = {}, onShow = {})

    @Composable
    private fun Cities(state: CityUiState) = CitySheetContent(state, onChoose = {}, onRetry = {})

    private fun drawCatalog(
        name: String,
        state: CatalogUiState,
        config: ScreenshotConfig = ScreenshotConfig(),
        cityName: String? = null,
    ) {
        val file = renderScreenshot(name, config) {
            InApp(MainTab.Catalog, cityName) { padding, gridState ->
                CatalogContent(state, cityName, NoGridActions, controls, padding, gridState)
            }
        }

        assertTrue(file.length() > 0)
    }

    /** Только содержимое: само окно открывается поверх экрана и проверяется в CatalogUiTest. */
    private fun drawSheet(
        name: String,
        config: ScreenshotConfig = ScreenshotConfig(),
        content: @Composable () -> Unit,
    ) {
        val file = renderScreenshot(name, config) {
            Column(Modifier.fillMaxSize().pageBackground().padding(top = 48.dp)) { content() }
        }

        assertTrue(file.length() > 0)
    }
}
