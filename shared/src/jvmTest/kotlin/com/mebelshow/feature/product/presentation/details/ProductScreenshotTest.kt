package com.mebelshow.feature.product.presentation.details

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.presentation.LocalPlatformActions
import com.mebelshow.core.presentation.PlatformActions
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.domain.Discount
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.feature.product.domain.ProductSpec
import com.mebelshow.core.domain.ProductStore
import com.mebelshow.testing.ScreenshotConfig
import com.mebelshow.testing.branch
import com.mebelshow.testing.contact
import com.mebelshow.testing.product
import com.mebelshow.testing.productDetails
import com.mebelshow.testing.renderScreenshot
import kotlin.test.Test
import kotlin.test.assertTrue

class ProductScreenshotTest {
    private val details = productDetails(
        videos = listOf("https://example.test/1.mp4"),
        showrooms = listOf(branch(1), branch(2, city = "Худжанд", workingHours = null)),
    )

    /** Неудобный товар: длинное название, огромная цена, длинные характеристики, нет мессенджера. */
    private val awkward = productDetails(
        product = product(
            id = 7,
            name = "Кухонный гарнитур «Прованс» с островом, барной стойкой и встроенной техникой",
            price = "112 400 000 soʻm",
            discount = Discount(35, "172 900 000 soʻm"),
            city = "Toshkent",
        ).copy(store = ProductStore("uy", "Uy Mebel Toshkent Chilonzor filiali", null)),
        images = emptyList(),
        specs = listOf(ProductSpec("Материал фасадов", "МДФ в плёнке ПВХ, фрезеровка, патина под старину")),
        descriptionHtml = null,
        contacts = listOf(contact(1, ContactType.Phone, "tel:+998900000001")),
        showrooms = listOf(branch(1, city = "Toshkent", address = "Чиланзарский район, 7-й квартал, дом 15, ориентир — метро")),
        related = emptyList(),
    )

    @Test
    fun productIsDrawnInBothThemes() {
        draw("product-light")
        draw("product-dark", ScreenshotConfig(darkTheme = true))
    }

    @Test
    fun everyLanguageFitsNarrowPhone() {
        listOf("ru", "tg", "uz").forEach { language ->
            draw("product-narrow-$language", ScreenshotConfig(language = language, widthDp = 360))
            draw("product-addresses-$language", ScreenshotConfig(language = language, widthDp = 360), firstItem = 3)
        }
    }

    @Test
    fun awkwardProductAndLargeFontFit() {
        val config = ScreenshotConfig(language = "uz", widthDp = 360, fontScale = 1.5f)

        draw("product-awkward", config, UiState.Content(awkward))
        draw("product-awkward-details", config, UiState.Content(awkward), firstItem = 1)
    }

    @Test
    fun everyStateIsDrawn() {
        draw("product-loading", state = UiState.Loading)
        draw("product-offline", state = UiState.Error(AppError.Offline))
        draw("product-gone", state = UiState.Error(AppError.NotFound))
        draw("product-photo-viewer", ScreenshotConfig(darkTheme = true), viewerPage = 1)
    }

    private fun draw(
        name: String,
        config: ScreenshotConfig = ScreenshotConfig(),
        state: UiState<ProductDetails> = UiState.Content(details),
        firstItem: Int = 0,
        viewerPage: Int? = null,
    ) = renderScreenshot(name, config) { Product(state, firstItem, viewerPage) }.also { assertTrue(it.length() > 0) }

    @Composable
    private fun Product(state: UiState<ProductDetails>, firstItem: Int, viewerPage: Int?) {
        CompositionLocalProvider(LocalPlatformActions provides NoActions) {
            ProductContent(
                state = state,
                onBack = {},
                onProductClick = {},
                onRetry = {},
                listState = rememberLazyListState(initialFirstVisibleItemIndex = firstItem),
                viewerPage = viewerPage,
            )
        }
    }

    private object NoActions : PlatformActions {
        override fun open(url: String) = true

        override fun share(text: String) = Unit

        override fun copy(text: String) = Unit
    }
}
