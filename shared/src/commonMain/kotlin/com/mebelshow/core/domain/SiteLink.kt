package com.mebelshow.core.domain

/**
 * Ссылка на сайт, переведённая на язык экранов приложения. Помощник отвечает
 * ссылками на сайт, а открывать их нужно здесь же, без браузера.
 */
sealed interface SiteLink {
    data object Home : SiteLink

    /** Каталог; все поля пустые — просто раздел «Каталог». */
    data class Catalog(
        val category: String? = null,
        val city: String? = null,
        val onlyDiscounted: Boolean = false,
    ) : SiteLink

    /** @param query пустой — экран поиска без запроса. */
    data class Search(val query: String) : SiteLink

    data object Stores : SiteLink

    data object Favorites : SiteLink

    data class Product(val slug: String) : SiteLink

    data class Store(val slug: String) : SiteLink

    /** Чужой сайт или страница, которой в приложении нет: открывается в браузере. */
    data class External(val url: String) : SiteLink
}

/** Адреса сайта; у ссылок на другие сайты экранов в приложении нет. */
private val SiteHosts = setOf("mebelshow.com", "www.mebelshow.com")

/** Пути — как в routes/web.php сайта. */
fun parseSiteLink(url: String): SiteLink {
    val external = SiteLink.External(url)
    val afterScheme = url.substringAfter("://", missingDelimiterValue = "")
    val host = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#').lowercase()

    if (!url.startsWith("https://") && !url.startsWith("http://") || host !in SiteHosts) {
        return external
    }

    val rest = afterScheme.removePrefix(afterScheme.substringBefore('/').substringBefore('?')).substringBefore('#')
    val path = rest.substringBefore('?').split('/').filter(String::isNotEmpty).map(::percentDecode)
    val parameters = queryParameters(rest.substringAfter('?', missingDelimiterValue = ""))

    return when (path.firstOrNull()) {
        null -> SiteLink.Home
        "katalog" -> when (path.size) {
            1 -> SiteLink.Catalog(city = parameters.firstOf("cities"))
            2 -> SiteLink.Catalog(category = path[1], city = parameters.firstOf("cities"))
            3 -> SiteLink.Catalog(category = path[1], city = path[2])
            else -> external
        }
        "chegirmalar" -> if (path.size == 1) SiteLink.Catalog(onlyDiscounted = true) else external
        "search" -> SiteLink.Search(parameters.firstOf("q").orEmpty().trim())
        "dokonlar" -> if (path.size == 1) SiteLink.Stores else external
        "sevimlilar" -> if (path.size == 1) SiteLink.Favorites else external
        "mahsulot" -> if (path.size == 2) SiteLink.Product(path[1]) else external
        "dokon" -> if (path.size == 2) SiteLink.Store(path[1]) else external
        else -> external
    }
}

/** «cities[]», «cities[0]» и просто «cities» — одно и то же поле. */
private fun List<Pair<String, String>>.firstOf(name: String): String? =
    firstOrNull { (key, value) -> key.substringBefore('[') == name && value.isNotBlank() }?.second

private fun queryParameters(query: String): List<Pair<String, String>> =
    query.split('&').filter(String::isNotEmpty).map { pair ->
        percentDecode(pair.substringBefore('=').replace('+', ' ')) to
            percentDecode(pair.substringAfter('=', missingDelimiterValue = "").replace('+', ' '))
    }

/** «%D0%B4» → «д». Испорченная последовательность остаётся как есть. */
private fun percentDecode(text: String): String {
    if ('%' !in text) {
        return text
    }

    val result = StringBuilder(text.length)
    // Байты одной буквы идут подряд, поэтому собираем их вместе и только потом превращаем в текст.
    val bytes = mutableListOf<Byte>()
    var index = 0

    fun flush() {
        if (bytes.isNotEmpty()) {
            result.append(bytes.toByteArray().decodeToString())
            bytes.clear()
        }
    }

    while (index < text.length) {
        val code = if (text[index] == '%' && index + 2 <= text.lastIndex) {
            text.substring(index + 1, index + 3).toIntOrNull(16)
        } else {
            null
        }

        if (code != null) {
            bytes += code.toByte()
            index += 3
        } else {
            flush()
            result.append(text[index])
            index++
        }
    }
    flush()

    return result.toString()
}
