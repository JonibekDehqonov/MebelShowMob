package com.mebelshow.feature.search.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Product
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.Pager
import com.mebelshow.core.presentation.PickedPhoto
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.search.domain.PhotoMatch
import com.mebelshow.feature.search.domain.PhotoSearch
import com.mebelshow.feature.search.domain.SearchHistory
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Короче искать бессмысленно: по одной букве найдётся почти всё. */
internal const val MIN_QUERY_LENGTH = 2

/** Столько принимает сервер. */
internal const val MAX_QUERY_LENGTH = 100

/** Пауза после последней буквы: пока человек печатает, сервер не спрашиваем. */
internal const val TYPING_PAUSE_MILLIS = 400L

/** Сколько разделов показать подсказками: больше не поместится без прокрутки. */
private const val SUGGESTED_CATEGORIES = 8

data class SearchUiState(
    val query: String = "",
    /** null — запрос ещё слишком короткий, на экране подсказки. */
    val results: UiState<PagedList<Product>>? = null,
    val recent: List<String> = emptyList(),
    val categories: List<Category> = emptyList(),
    val photo: PhotoState = PhotoState.Idle,
)

/** Поиск по фото: от выбора снимка до подборки. */
sealed interface PhotoState {
    data object Idle : PhotoState

    data object Searching : PhotoState

    /** ИИ не узнал мебель на снимке. */
    data object NotFound : PhotoState

    /** Файл не открылся: не картинка или испорчен. */
    data object Unreadable : PhotoState

    data class Failed(val error: AppError) : PhotoState

    /** Подборка найдена: экран открывает её в каталоге и сообщает [SearchViewModel.photoHandled]. */
    data class Found(val match: PhotoMatch) : PhotoState
}

/**
 * Поиск по названию и артикулу. Ищет сам, пока человек печатает, в выбранном городе.
 *
 * @param initialQuery запрос, с которым экран открыли, например из ответа помощника.
 */
@OptIn(FlowPreview::class)
class SearchViewModel(
    initialQuery: String,
    products: ProductRepository,
    private val history: SearchHistory,
    private val photoSearch: PhotoSearch,
    private val cityChoice: CityChoice,
    private val catalog: CatalogRepository,
) : ViewModel() {
    private val query = MutableStateFlow(initialQuery.take(MAX_QUERY_LENGTH))
    private val feed = Pager<ProductFilter, Product>(viewModelScope, Product::id) { filter, page ->
        products.products(filter, page)
    }

    /** Что сейчас показано; null — подсказки. */
    private val shown = MutableStateFlow<ProductFilter?>(null)
    private val categories = MutableStateFlow<List<Category>>(emptyList())
    private val photo = MutableStateFlow<PhotoState>(PhotoState.Idle)

    val state: StateFlow<SearchUiState> =
        combine(query, shown, feed.state, history.queries, categories) { query, shown, feed, recent, categories ->
            SearchUiState(query, if (shown == null) null else feed, recent, categories)
        }.combine(photo) { state, photo -> state.copy(photo = photo) }.stateIn(viewModelScope, SharingStarted.Eagerly, SearchUiState(query.value))

    init {
        viewModelScope.launch {
            val answer = catalog.categories()
            if (answer is Outcome.Success) {
                categories.value = answer.value.filter(Category::isTopLevel).take(SUGGESTED_CATEGORIES)
            }
        }
        viewModelScope.launch {
            // Стёртый запрос убирает результаты сразу, без паузы.
            val typed = query.debounce { if (it.isSearchable()) TYPING_PAUSE_MILLIS else 0L }

            combine(typed, cityChoice.slug, ::filterFor).collect(::show)
        }
    }

    fun type(text: String) {
        query.value = text.take(MAX_QUERY_LENGTH)
    }

    /** Кнопка «Найти» на клавиатуре: ищет сразу и запоминает запрос. */
    fun submit() {
        val text = query.value
        if (!text.isSearchable()) {
            return
        }

        viewModelScope.launch {
            show(filterFor(text, cityChoice.slug.first()))
            history.remember(text)
        }
    }

    fun searchFor(recent: String) {
        type(recent)
        submit()
    }

    /** Товар из результатов открыли — запрос был удачным, его стоит запомнить. */
    fun rememberQuery() {
        val text = query.value
        if (text.isSearchable()) {
            viewModelScope.launch { history.remember(text) }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { history.clear() }
    }

    /** @param picked null — человек закрыл выбор, ничего не выбрав. */
    internal fun searchByPhoto(picked: PickedPhoto?) {
        when (picked) {
            null -> Unit
            PickedPhoto.Unreadable -> photo.value = PhotoState.Unreadable
            is PickedPhoto.Jpeg -> viewModelScope.launch {
                photo.value = PhotoState.Searching
                photo.value = when (val answer = photoSearch.find(picked.bytes)) {
                    is Outcome.Success -> answer.value?.let(PhotoState::Found) ?: PhotoState.NotFound
                    is Outcome.Failure -> PhotoState.Failed(answer.error)
                }
            }
        }
    }

    /** Подборку открыли или сообщение закрыли. */
    fun photoHandled() {
        photo.value = PhotoState.Idle
    }

    fun loadMore() = feed.loadMore()

    fun retry() = feed.retry()

    fun refresh() = feed.refresh()

    private fun show(filter: ProductFilter?) {
        if (filter == shown.value) {
            return
        }
        shown.value = filter
        if (filter != null) {
            feed.show(filter)
        }
    }
}

private fun String.isSearchable() = trim().length >= MIN_QUERY_LENGTH

private fun filterFor(query: String, city: String?): ProductFilter? =
    if (query.isSearchable()) ProductFilter(cities = setOfNotNull(city), query = query.trim()) else null
