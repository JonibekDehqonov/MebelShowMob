package com.mebelshow.feature.product.presentation.details

import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals

class RichTextTest {
    private fun texts(html: String) = parseRichText(html).map { it.kind to it.text.text }

    @Test
    fun paragraphsAndHeadingsBecomeSeparateBlocks() {
        assertEquals(
            listOf(
                RichBlock.Kind.Heading to "Диван",
                RichBlock.Kind.Paragraph to "Раскладной.",
                RichBlock.Kind.Paragraph to "С ящиком.",
            ),
            texts("<h2>Диван</h2>\n<p>Раскладной.</p>\n<p>С ящиком.</p>"),
        )
    }

    @Test
    fun listItemsAreNumberedOrBulleted() {
        val blocks = parseRichText("<ol><li>Один</li><li>Два</li></ol><ul><li>Пункт</li></ul>")

        assertEquals(listOf("1.", "2.", "•"), blocks.map { it.marker })
        assertEquals(listOf("Один", "Два", "Пункт"), blocks.map { it.text.text })
    }

    @Test
    fun layoutWhitespaceIsCollapsedButLineBreaksStay() {
        val html = "<p>  Цена   за м²\n — 500 с.<br>Доставка </p>"

        assertEquals(listOf("Цена за м² — 500 с.\nДоставка"), texts(html).map { it.second })
    }

    @Test
    fun entitiesAreDecoded() {
        val text = texts("<p>&laquo;Милан&raquo; &amp; Co &#8212; 2&nbsp;шт. &#x1F6CB;</p>").single().second

        assertEquals("«Милан» & Co — 2 шт. 🛋", text)
    }

    @Test
    fun boldTextKeepsItsStyle() {
        val text = parseRichText("<p>Цена <strong>со скидкой</strong></p>").single().text
        val bold = text.spanStyles.single { it.item.fontWeight == FontWeight.Bold }

        assertEquals("со скидкой", text.text.substring(bold.start, bold.end))
    }

    /** Ссылку открывает приложение: само Compose уронило бы его на tel: без звонилки. */
    @Test
    fun linksAreOpenedThroughTheApp() {
        val opened = mutableListOf<String>()
        val html = """<p>Звоните: <a href="tel:+992900000001" rel="nofollow">900 00 00 01</a></p>"""
        val text = parseRichText(html, opened::add).single().text
        val link = text.getLinkAnnotations(0, text.length).single()

        assertEquals("900 00 00 01", text.text.substring(link.start, link.end))
        (link.item as LinkAnnotation.Url).linkInteractionListener?.onClick(link.item)
        assertEquals(listOf("tel:+992900000001"), opened)
    }

    @Test
    fun tableRowsBecomeLines() {
        val html = "<table><tbody><tr><td>Ширина</td><td>280 см</td></tr>" +
            "<tr><td>Глубина</td><td>180 см</td></tr></tbody></table>"

        assertEquals(listOf("Ширина · 280 см", "Глубина · 180 см"), texts(html).map { it.second })
    }

    @Test
    fun emptyDescriptionGivesNothing() {
        assertEquals(emptyList(), parseRichText("<p> </p><p><br></p>"))
    }
}
