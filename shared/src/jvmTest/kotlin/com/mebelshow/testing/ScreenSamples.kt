package com.mebelshow.testing

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import com.mebelshow.app.main.MainScreen
import com.mebelshow.app.main.MainTab
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.PagedTail
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.presentation.ProductGridActions
import com.mebelshow.core.domain.Discount
import com.mebelshow.core.domain.Product

internal val NoGridActions =
    ProductGridActions(onProductClick = {}, onFavoriteChange = { _, _ -> }, onLoadMore = {}, onRetry = {}, onRefresh = {})

/** Неудобные случаи: длинное название, крупные цены разных стран, нет города или скидки. */
internal val SampleProducts = listOf(
    product(1, "Угловой диван", "4 800 с.", Discount(20, "6 000 с.")),
    product(2, "Кровать двуспальная с мягким изголовьем и ящиком для белья", "2 350 с.", city = "Худжанд"),
    product(3, "Кухонный гарнитур", "12 400 000 soʻm", Discount(20, "15 500 000 soʻm"), city = "Toshkent"),
    product(4, "Шкаф-купе с зеркалом", "Договорная", city = null),
    product(5, "Обеденный стол", "38 900 сом", city = "Бишкек"),
    product(6, "Кресло", "Бесплатно"),
)

internal val SampleCategories = listOf("Диваны", "Кровати", "Кухни", "Шкафы-купе", "Столы и стулья")
    .mapIndexed { index, name -> category("category-$index", id = index + 1L, name = name) }

internal fun sampleFeed(
    items: List<Product> = SampleProducts,
    tail: PagedTail = PagedTail.End,
    total: Int = 836,
) = UiState.Content(PagedList(items, total, tail))

/** Как в приложении: с фоном и панелями, под которые не должно попасть начало списка. */
@Composable
internal fun InApp(
    tab: MainTab,
    cityName: String? = null,
    content: @Composable (PaddingValues, LazyGridState) -> Unit,
) {
    MainScreen(
        selected = tab,
        onSelect = {},
        cityName = cityName,
        onSearchClick = {},
        onCityClick = {},
        home = content,
        catalog = content,
        assistant = { padding -> content(padding, rememberLazyGridState()) },
        stores = content,
        favorites = content,
    )
}
