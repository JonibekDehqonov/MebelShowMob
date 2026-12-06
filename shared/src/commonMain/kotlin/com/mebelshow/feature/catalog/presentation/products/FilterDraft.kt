package com.mebelshow.feature.catalog.presentation.products

import androidx.compose.runtime.saveable.listSaver
import com.mebelshow.feature.product.domain.ProductFilter

/** С запасом для узбекских цен; такое число ещё помещается в Int. */
private const val MAX_PRICE_DIGITS = 9

/** Незаконченный выбор в окне фильтра. На список он действует после «Показать». */
internal data class FilterDraft(
    val categories: Set<String> = emptySet(),
    val minPrice: String = "",
    val maxPrice: String = "",
    val onlyDiscounted: Boolean = false,
    val material: String? = null,
    val color: String? = null,
) {
    fun withCategory(slug: String, selected: Boolean): FilterDraft =
        copy(categories = if (selected) categories + slug else categories - slug)

    /** Чего в окне нет, например порядок товаров, остаётся прежним. */
    fun applyTo(filter: ProductFilter): ProductFilter {
        val min = minPrice.toIntOrNull()
        val max = maxPrice.toIntOrNull()
        // «От 5000 до 100» сервер не примет, а что имели в виду, и так понятно.
        val isReversed = min != null && max != null && min > max

        return filter.copy(
            categories = categories,
            minPrice = if (isReversed) max else min,
            maxPrice = if (isReversed) min else max,
            onlyDiscounted = onlyDiscounted,
            material = material,
            color = color,
        )
    }
}

internal fun ProductFilter.toDraft() = FilterDraft(
    categories = categories,
    minPrice = minPrice?.toString().orEmpty(),
    maxPrice = maxPrice?.toString().orEmpty(),
    onlyDiscounted = onlyDiscounted,
    material = material,
    color = color,
)

/** Незаконченный выбор не пропадёт, если повернуть телефон. */
internal val FilterDraftSaver = listSaver<FilterDraft, Any?>(
    save = { draft ->
        with(draft) { listOf(categories.toList(), minPrice, maxPrice, onlyDiscounted, material, color) }
    },
    restore = { saved ->
        FilterDraft(
            categories = (saved[0] as List<*>).filterIsInstance<String>().toSet(),
            minPrice = saved[1] as String,
            maxPrice = saved[2] as String,
            onlyDiscounted = saved[3] as Boolean,
            material = saved[4] as String?,
            color = saved[5] as String?,
        )
    },
)

/** Вставить в поле могут и «5 000 с.»: оставляем только цифры. */
internal fun String.toPriceInput(): String = filter { it in '0'..'9' }.take(MAX_PRICE_DIGITS)
