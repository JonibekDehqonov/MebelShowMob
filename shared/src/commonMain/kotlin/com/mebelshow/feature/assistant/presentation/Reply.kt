package com.mebelshow.feature.assistant.presentation

/** Кусок ответа помощника: обычный или жирный текст либо ссылка. */
internal sealed interface ReplyPart {
    data class Text(val text: String, val isBold: Boolean = false) : ReplyPart

    /** @param label подпись из самого ответа; null — подпись подберёт экран. */
    data class Link(val url: String, val label: String? = null) : ReplyPart
}

/**
 * Помощник пишет обычным текстом, но иногда выделяет **слово** и вставляет
 * ссылки — голые или в виде [подпись](ссылка).
 */
private val Markup = Regex("""\[([^\]\n]+)]\((https?://[^\s)]+)\)|(https?://[^\s<>()\[\]«»"']+)|\*\*([^*\n]+)\*\*""")

/** Точка в конце предложения к ссылке не относится. */
private const val TRAILING_PUNCTUATION = ".,;:!?"

internal fun parseReply(text: String): List<ReplyPart> {
    val parts = mutableListOf<ReplyPart>()
    var position = 0

    fun addText(chunk: String, isBold: Boolean = false) {
        if (chunk.isEmpty()) {
            return
        }
        val last = parts.lastOrNull()
        // Соседние куски одного вида склеиваем: так проще и рисовать, и проверять.
        if (last is ReplyPart.Text && last.isBold == isBold) {
            parts[parts.lastIndex] = last.copy(text = last.text + chunk)
        } else {
            parts += ReplyPart.Text(chunk, isBold)
        }
    }

    Markup.findAll(text).forEach { match ->
        addText(text.substring(position, match.range.first))
        val (label, labeledUrl, bareUrl, bold) = match.destructured

        when {
            labeledUrl.isNotEmpty() -> parts += ReplyPart.Link(labeledUrl, label)
            bareUrl.isNotEmpty() -> {
                val url = bareUrl.trimEnd { it in TRAILING_PUNCTUATION }
                parts += ReplyPart.Link(url)
                addText(bareUrl.removePrefix(url))
            }
            else -> addText(bold, isBold = true)
        }
        position = match.range.last + 1
    }
    addText(text.substring(position))

    return parts
}
