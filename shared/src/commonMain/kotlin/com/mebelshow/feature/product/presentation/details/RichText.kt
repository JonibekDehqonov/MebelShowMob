package com.mebelshow.feature.product.presentation.details

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration

/** Кусок описания со своим отступом: абзац, заголовок, пункт списка, цитата. */
internal data class RichBlock(val kind: Kind, val text: AnnotatedString, val marker: String? = null) {
    enum class Kind { Paragraph, Heading, ListItem, Quote }
}

private val TagOrText = Regex("<(/?)([a-zA-Z][a-zA-Z0-9]*)([^>]*)>|[^<]+|<")
private val Href = Regex("""href\s*=\s*"([^"]*)"""")
private val Spaces = Regex("""\s+""")
private val Entity = Regex("&(#[0-9]+|#[xX][0-9a-fA-F]+|[a-zA-Z]+);")

private val NamedEntities = mapOf(
    "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to "\u00A0",
    "laquo" to "«", "raquo" to "»", "mdash" to "—", "ndash" to "–", "hellip" to "…", "times" to "×",
)

private val InlineStyles = mapOf(
    "strong" to SpanStyle(fontWeight = FontWeight.Bold),
    "b" to SpanStyle(fontWeight = FontWeight.Bold),
    "em" to SpanStyle(fontStyle = FontStyle.Italic),
    "i" to SpanStyle(fontStyle = FontStyle.Italic),
    "u" to SpanStyle(textDecoration = TextDecoration.Underline),
    "s" to SpanStyle(textDecoration = TextDecoration.LineThrough),
    "code" to SpanStyle(fontFamily = FontFamily.Monospace),
    "sub" to SpanStyle(baselineShift = BaselineShift.Subscript),
    "sup" to SpanStyle(baselineShift = BaselineShift.Superscript),
)

private val LinkStyles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))

/**
 * Описание товара из редактора админки — в куски для Compose.
 *
 * HTML уже очищен сервером (RichText.php в mebel-pro): там белый список тегов,
 * поэтому здесь разбираются только они. Картинки из описания не показываем:
 * все фото товара и так в галерее. Таблица становится строками «ячейка · ячейка».
 *
 * @param onLink нажатие на ссылку. Сама Compose открывает их без проверки,
 *     а tel: на планшете без звонилки уронил бы приложение.
 */
internal fun parseRichText(html: String, onLink: (String) -> Unit = {}): List<RichBlock> =
    RichTextParser(onLink).apply { parse(html) }.blocks

private class RichTextParser(private val onLink: (String) -> Unit) {
    val blocks = mutableListOf<RichBlock>()

    private var builder = AnnotatedString.Builder()
    private var kind = RichBlock.Kind.Paragraph
    private var marker: String? = null
    private var isPreformatted = false
    private var isFirstCell = true

    /** Открытые теги начертания: новый абзац внутри них начинается с того же начертания. */
    private val inline = mutableListOf<String>()

    /** Номер следующего пункта для каждого вложенного списка; null — маркированный. */
    private val lists = mutableListOf<Int?>()

    fun parse(html: String) {
        TagOrText.findAll(html).forEach { match ->
            val name = match.groupValues[2].lowercase()

            when {
                name.isEmpty() -> text(match.value)
                match.groupValues[1].isEmpty() -> open(name, match.groupValues[3])
                else -> close(name)
            }
        }
        flush()
    }

    private fun open(name: String, attributes: String) {
        when (name) {
            "p", "pre" -> startBlock(RichBlock.Kind.Paragraph, preformatted = name == "pre")
            "h2", "h3" -> startBlock(RichBlock.Kind.Heading)
            "blockquote" -> startBlock(RichBlock.Kind.Quote)
            "ul" -> lists += null
            "ol" -> lists += 1
            "li" -> startBlock(RichBlock.Kind.ListItem, marker = nextMarker())
            "tr" -> {
                startBlock(RichBlock.Kind.Paragraph)
                isFirstCell = true
            }
            "td", "th" -> {
                if (!isFirstCell) builder.append(" · ")
                isFirstCell = false
            }
            "br" -> builder.append('\n')
            "a" -> {
                val url = Href.find(attributes)?.groupValues?.get(1)?.let(::decodeEntities)

                inline += name
                if (url.isNullOrBlank()) {
                    builder.pushStyle(LinkStyles.style ?: SpanStyle())
                } else {
                    builder.pushLink(LinkAnnotation.Url(url, LinkStyles) { onLink(url) })
                }
            }
            in InlineStyles -> {
                inline += name
                builder.pushStyle(InlineStyles.getValue(name))
            }
        }
    }

    private fun close(name: String) {
        when (name) {
            "p", "pre", "h2", "h3", "blockquote", "li", "tr" -> flush()
            "ul", "ol" -> {
                flush()
                lists.removeLastOrNull()
            }
            "a", in InlineStyles -> if (inline.lastOrNull() == name) {
                inline.removeLast()
                builder.pop()
            }
        }
    }

    private fun text(raw: String) {
        val decoded = decodeEntities(raw)

        builder.append(if (isPreformatted) decoded else decoded.replace(Spaces, " "))
    }

    private fun startBlock(kind: RichBlock.Kind, marker: String? = null, preformatted: Boolean = false) {
        flush()
        this.kind = kind
        this.marker = marker
        isPreformatted = preformatted
    }

    private fun nextMarker(): String {
        val number = lists.lastOrNull() ?: return "•"

        lists[lists.lastIndex] = number + 1
        return "$number."
    }

    /** Закончить кусок. Пробелы по краям — следы вёрстки, пустой кусок не нужен. */
    private fun flush() {
        val text = builder.toAnnotatedString()
        val start = text.indexOfFirst { !it.isWhitespace() }

        if (start >= 0) {
            val end = text.indexOfLast { !it.isWhitespace() } + 1

            blocks += RichBlock(kind, text.subSequence(start, end), marker)
        }

        builder = AnnotatedString.Builder()
        inline.forEach { name -> builder.pushStyle(InlineStyles[name] ?: LinkStyles.style ?: SpanStyle()) }
        kind = RichBlock.Kind.Paragraph
        marker = null
        isPreformatted = false
    }
}

private fun decodeEntities(text: String): String = text.replace(Entity) { match ->
    val code = match.groupValues[1]

    when {
        code.startsWith("#x") || code.startsWith("#X") -> code.drop(2).toIntOrNull(16)?.let(::codePointToString)
        code.startsWith("#") -> code.drop(1).toIntOrNull()?.let(::codePointToString)
        else -> NamedEntities[code]
    } ?: match.value
}

private fun codePointToString(codePoint: Int): String? = when {
    codePoint < 0 || codePoint > 0x10FFFF -> null
    codePoint < 0x10000 -> codePoint.toChar().toString()
    else -> {
        val offset = codePoint - 0x10000
        charArrayOf(((offset shr 10) + 0xD800).toChar(), ((offset and 0x3FF) + 0xDC00).toChar()).concatToString()
    }
}
