package com.mebelshow.core.design.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.glass.GlassSupport
import com.mebelshow.core.design.glass.LocalGlassSupport
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.testing.UiTest
import kotlin.test.Test

/** Плашка с ценой на фото: в узкой карточке она не растёт в две строки. */
@OptIn(ExperimentalTestApi::class)
class PriceChipUiTest : UiTest() {
    private val product = ProductCardUi(
        id = 1,
        name = "Угловой диван",
        imageUrl = null,
        price = "10 000 с.",
        oldPrice = "14 000 с.",
        discountPercent = 29,
    )

    @Test
    fun wideCardShowsTheOldPriceNextToTheNewOne() = runCard(widthDp = 320) {
        onNodeWithText("10 000 с.", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithContentDescription("Старая цена: 14 000 с.", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun narrowCardKeepsOnlyThePriceAndTheDiscountBadge() = runCard(widthDp = 140) {
        onNodeWithText("10 000 с.", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("−29%", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithContentDescription("Старая цена: 14 000 с.", useUnmergedTree = true).assertIsNotDisplayed()
    }

    private fun runCard(widthDp: Int, test: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = widthDp + 40, height = 400) {
            setContent {
                AppTheme {
                    CompositionLocalProvider(LocalGlassSupport provides GlassSupport.None) {
                        ProductCard(product, onClick = {}, modifier = Modifier.width(widthDp.dp))
                    }
                }
            }
            test()
        }
}
