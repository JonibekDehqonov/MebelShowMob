package com.mebelshow.feature.catalog.presentation.home

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import com.mebelshow.app.main.MainTab
import com.mebelshow.core.design.glass.GlassSupport
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.presentation.PagedTail
import com.mebelshow.core.presentation.UiState
import com.mebelshow.testing.InApp
import com.mebelshow.testing.NoGridActions
import com.mebelshow.testing.SampleCategories
import com.mebelshow.testing.SampleProducts
import com.mebelshow.testing.ScreenshotConfig
import com.mebelshow.testing.renderScreenshot
import com.mebelshow.testing.sampleFeed
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeScreenshotTest {
    private val loaded = HomeUiState(
        categories = SampleCategories,
        discounts = SampleProducts.filter { it.price.discount != null },
        feed = sampleFeed(),
    )

    @Test
    fun everyGlassLevelIsDrawnInBothThemes() {
        GlassSupport.entries.forEach { glass ->
            listOf(false, true).forEach { dark ->
                val theme = if (dark) "dark" else "light"

                draw("home-${glass.name.lowercase()}-$theme", ScreenshotConfig(dark, glass))
            }
        }
    }

    @Test
    fun glassLevelsLookDifferent() {
        val images = GlassSupport.entries.map { glass ->
            // Лента прокручена: под панелями лежат карточки, иначе разницы не видно.
            draw("glass-${glass.name.lowercase()}", ScreenshotConfig(glass = glass), firstItem = 1).readBytes()
        }

        assertFalse(images[0].contentEquals(images[1]), "Преломление не отличается от размытия")
        assertFalse(images[1].contentEquals(images[2]), "Размытие не отличается от заливки")
    }

    @Test
    fun everyLanguageFitsNarrowPhone() {
        listOf("ru", "tg", "uz").forEach { language ->
            draw("home-narrow-$language", ScreenshotConfig(language = language, widthDp = 360))
        }
    }

    @Test
    fun largeFontIsDrawn() {
        val config = ScreenshotConfig(language = "tg", widthDp = 360, fontScale = 1.5f)

        draw("home-large-font", config, firstItem = 1)
    }

    @Test
    fun everyStateIsDrawn() {
        val category = loaded.copy(selectedCategory = SampleCategories[1].slug)
        val failedTail = sampleFeed(SampleProducts.take(2), PagedTail.Failed(AppError.Busy))

        draw("home-category", state = category, cityName = "Худжанд")
        draw("home-loading", state = HomeUiState())
        draw("home-offline", state = HomeUiState(SampleCategories, feed = UiState.Error(AppError.Offline)))
        draw("home-empty", state = category.copy(feed = sampleFeed(emptyList(), total = 0)), cityName = "Худжанд")
        draw("home-next-page-failed", state = category.copy(feed = failedTail))
    }

    private fun draw(
        name: String,
        config: ScreenshotConfig = ScreenshotConfig(),
        state: HomeUiState = loaded,
        cityName: String? = null,
        firstItem: Int = 0,
    ) = renderScreenshot(name, config) { Home(state, cityName, firstItem) }.also { assertTrue(it.length() > 0) }

    @Composable
    private fun Home(state: HomeUiState, cityName: String?, firstItem: Int) {
        val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = firstItem)

        InApp(MainTab.Home, cityName) { padding, _ ->
            HomeContent(
                state = state,
                cityName = cityName,
                actions = NoGridActions,
                onCategorySelect = {},
                onAllDiscountsClick = {},
                onCityClick = {},
                contentPadding = padding,
                gridState = gridState,
            )
        }
    }
}
