package com.mebelshow.core.presentation

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Загружает список по страницам. Одновременно идёт один запрос: новый отменяет
 * прежний, поэтому ответ на старый фильтр не попадёт в новый список.
 *
 * Вызывать из одного потока — обычно это главный, вместе с viewModelScope.
 *
 * @param idOf если список на сервере сдвинулся, один элемент придёт на двух
 * страницах. Повтор отбрасывается по этому значению.
 */
class Pager<Q : Any, T>(
    private val scope: CoroutineScope,
    private val idOf: (T) -> Any,
    private val load: suspend (query: Q, page: Int) -> Outcome<Page<T>>,
) {
    private val _state = MutableStateFlow<UiState<PagedList<T>>>(UiState.Loading)
    val state: StateFlow<UiState<PagedList<T>>> = _state.asStateFlow()

    private var query: Q? = null
    private var nextPage: Int? = null
    private var loading: Job? = null

    /** Показывает список для [query] с начала. Для того же запроса ничего не делает. */
    fun show(query: Q) {
        if (query == this.query) {
            return
        }

        this.query = query
        loadFirstPage()
    }

    /** Вызывается, когда до конца списка осталось немного. Лишние вызовы безопасны. */
    fun loadMore() {
        val list = content() ?: return

        if (list.tail == PagedTail.HasMore && !list.isRefreshing) {
            loadNextPage(list)
        }
    }

    /** Повторяет то, что не получилось: весь список или его следующую страницу. */
    fun retry() {
        val list = content()

        if (list == null) {
            if (_state.value is UiState.Error) loadFirstPage()
        } else if (list.tail is PagedTail.Failed && !list.isRefreshing) {
            loadNextPage(list)
        }
    }

    /** Загружает список заново. До ответа и при ошибке прежний остаётся на экране. */
    fun refresh() {
        val list = content() ?: return retry()

        if (list.isRefreshing) {
            return
        }

        // Загрузка следующей страницы сейчас отменится: к ней нужно будет вернуться.
        val tail = if (list.tail == PagedTail.Loading) PagedTail.HasMore else list.tail
        val current = list.copy(tail = tail, isRefreshing = true, refreshError = null)
        _state.value = UiState.Content(current)

        launchLoading(page = 1) { result ->
            when (result) {
                is Outcome.Success -> UiState.Content(firstPage(result.value))
                is Outcome.Failure ->
                    UiState.Content(current.copy(isRefreshing = false, refreshError = result.error))
            }
        }
    }

    private fun loadFirstPage() {
        _state.value = UiState.Loading

        launchLoading(page = 1) { result ->
            when (result) {
                is Outcome.Success -> UiState.Content(firstPage(result.value))
                is Outcome.Failure -> UiState.Error(result.error)
            }
        }
    }

    private fun loadNextPage(list: PagedList<T>) {
        val page = nextPage ?: return
        _state.value = UiState.Content(list.copy(tail = PagedTail.Loading))

        launchLoading(page) { result ->
            when (result) {
                is Outcome.Success -> UiState.Content(list + result.value)
                is Outcome.Failure -> UiState.Content(list.copy(tail = PagedTail.Failed(result.error)))
            }
        }
    }

    private fun launchLoading(page: Int, toState: (Outcome<Page<T>>) -> UiState<PagedList<T>>) {
        val query = query ?: return

        loading?.cancel()
        loading = scope.launch {
            val result = load(query, page)
            // Пока ждали ответ или прямо внутри load запрос могли сменить: этот ответ уже не нужен.
            ensureActive()
            _state.value = toState(result)
        }
    }

    private fun firstPage(page: Page<T>): PagedList<T> =
        PagedList<T>(items = emptyList(), total = 0, tail = PagedTail.End) + page

    private operator fun PagedList<T>.plus(page: Page<T>): PagedList<T> {
        nextPage = page.nextPage

        return copy(
            items = (items + page.items).distinctBy(idOf),
            total = page.total,
            tail = if (page.nextPage == null) PagedTail.End else PagedTail.HasMore,
        )
    }

    private fun content(): PagedList<T>? = (_state.value as? UiState.Content)?.value
}
