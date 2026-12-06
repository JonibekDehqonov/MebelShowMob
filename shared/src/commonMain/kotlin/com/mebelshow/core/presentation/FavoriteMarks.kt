package com.mebelshow.core.presentation

import androidx.compose.runtime.Immutable
import com.mebelshow.core.domain.Product

/**
 * Сердечки на карточках. Избранное одно на всё приложение, поэтому его
 * передают экранам, как и выбранный город, а не загружает каждый сам.
 *
 * @param slugs slug товаров в избранном.
 */
@Immutable
data class FavoriteMarks(
    val slugs: Set<String> = emptySet(),
    val onChange: (Product, isFavorite: Boolean) -> Unit = { _, _ -> },
)
