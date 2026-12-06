package com.mebelshow.feature.product.presentation.details

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import com.mebelshow.core.design.glass.GlassSupport
import com.mebelshow.core.design.glass.LocalGlassSupport
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.testing.UiTest
import com.mebelshow.testing.productDetails
import kotlin.test.Test
import kotlin.test.assertEquals

/** Нижняя панель на узком телефоне: надписи не рвутся на слоги, и все кнопки на месте. */
@OptIn(ExperimentalTestApi::class)
class ContactBarUiTest : UiTest() {
    private val opened = mutableListOf<String>()

    @Test
    fun wideScreenShowsBothLabels() = runBar(widthDp = 600) {
        assertEquals(1, onNodeWithText("Позвонить", useUnmergedTree = true).lineCount())
        assertEquals(1, onNodeWithText("Написать", useUnmergedTree = true).lineCount())
    }

    @Test
    fun onNarrowPhoneWriteKeepsOnlyItsIconButStillWorks() = runBar(widthDp = 320) {
        assertEquals(1, onNodeWithText("Позвонить", useUnmergedTree = true).lineCount())
        onAllNodesWithText("Написать").assertCountEquals(0)

        onNodeWithContentDescription("Написать").performClick()
        onNodeWithText("Позвонить").performClick()
        onNodeWithContentDescription("Маршрут").performClick()

        assertEquals(listOf("https://t.me/armon", "tel:+992900000001", "https://maps.example.test/1"), opened)
    }

    private fun runBar(widthDp: Int, test: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = widthDp, height = 200) {
            setContent {
                AppTheme {
                    CompositionLocalProvider(LocalGlassSupport provides GlassSupport.None) {
                        ContactBar(productDetails().contactActions(), onOpen = { opened += it }, onAllContacts = {})
                    }
                }
            }
            test()
        }

    private fun SemanticsNodeInteraction.lineCount(): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)

        return layouts.single().lineCount
    }
}
