package com.mebelshow.core.presentation

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class PagerTest {
    private val offline = Outcome.Failure(AppError.Offline)
    private val requests = mutableListOf<Pair<String, Int>>()
    private var answer: suspend (String, Int) -> Outcome<Page<Int>> = { _, page -> threePages(page) }

    @Test
    fun pagesAreAddedUntilTheEnd() = runTest {
        val pager = pager()
        assertEquals(UiState.Loading, pager.state.value)

        pager.showAndWait("a")
        assertEquals(content(1..2, PagedTail.HasMore), pager.state.value)

        pager.loadMore()
        assertEquals(content(1..2, PagedTail.Loading), pager.state.value)
        runCurrent()
        assertEquals(content(1..4, PagedTail.HasMore), pager.state.value)

        pager.loadMoreAndWait()
        assertEquals(content(1..6, PagedTail.End), pager.state.value)

        pager.loadMoreAndWait()
        assertEquals(listOf("a" to 1, "a" to 2, "a" to 3), requests)
    }

    @Test
    fun samePageIsRequestedOnce() = runTest {
        val pager = pager().apply { showAndWait("a") }

        repeat(3) { pager.loadMore() }
        runCurrent()

        assertEquals(listOf("a" to 1, "a" to 2), requests)
    }

    @Test
    fun sameQueryIsNotLoadedAgain() = runTest {
        val pager = pager()

        pager.showAndWait("a")
        pager.showAndWait("a")

        assertEquals(listOf("a" to 1), requests)
    }

    @Test
    fun itemThatMovedToTheNextPageIsShownOnce() = runTest {
        answer = { _, page -> success(if (page == 1) listOf(1, 2) else listOf(2, 3), next = (page + 1).takeIf { it < 3 }) }
        val pager = pager().apply { showAndWait("a") }

        pager.loadMoreAndWait()

        assertEquals(listOf(1, 2, 3), pager.items())
    }

    @Test
    fun answerToTheOldQueryIsIgnored() = runTest {
        val slow = CompletableDeferred<Outcome<Page<Int>>>()
        // Библиотека может не заметить отмену и всё же вернуть ответ.
        answer = { query, _ ->
            if (query == "old") withContext(NonCancellable) { slow.await() } else success(listOf(9))
        }
        val pager = pager().apply { showAndWait("old") }

        pager.showAndWait("new")
        slow.complete(success(listOf(1)))
        runCurrent()

        assertEquals(listOf(9), pager.items())
    }

    @Test
    fun queryChangedWhileLoadingIsNotOverwrittenByItsError() = runTest {
        lateinit var pager: Pager<String, Int>
        answer = { query, _ ->
            if (query == "bad") {
                pager.show("repaired")
                Outcome.Failure(AppError.InvalidRequest)
            } else {
                CompletableDeferred<Outcome<Page<Int>>>().await()
            }
        }
        pager = pager()

        pager.showAndWait("bad")

        assertEquals(UiState.Loading, pager.state.value)
    }

    @Test
    fun firstPageErrorIsRetried() = runTest {
        answer = { _, _ -> offline }
        val pager = pager().apply { showAndWait("a") }
        assertEquals(UiState.Error(AppError.Offline), pager.state.value)

        answer = { _, page -> threePages(page) }
        repeat(2) { pager.retry() }
        assertEquals(UiState.Loading, pager.state.value)
        runCurrent()

        assertEquals(content(1..2, PagedTail.HasMore), pager.state.value)
        assertEquals(2, requests.size)
    }

    @Test
    fun nextPageErrorKeepsTheListAndWaitsForRetry() = runTest {
        val pager = pager().apply { showAndWait("a") }
        answer = { _, _ -> offline }

        repeat(3) { pager.loadMoreAndWait() }
        assertEquals(content(1..2, PagedTail.Failed(AppError.Offline)), pager.state.value)
        assertEquals(2, requests.size)

        answer = { _, page -> threePages(page) }
        pager.retry()
        runCurrent()
        assertEquals(content(1..4, PagedTail.HasMore), pager.state.value)
    }

    @Test
    fun refreshStartsFromTheFirstPage() = runTest {
        val pager = pager().apply { showAndWait("a") }
        pager.loadMoreAndWait()

        repeat(2) { pager.refresh() }
        assertEquals(content(1..4, PagedTail.HasMore, isRefreshing = true), pager.state.value)
        runCurrent()
        assertEquals(content(1..2, PagedTail.HasMore), pager.state.value)

        pager.loadMoreAndWait()
        assertEquals(listOf("a" to 1, "a" to 2, "a" to 1, "a" to 2), requests)
    }

    @Test
    fun failedRefreshKeepsTheList() = runTest {
        val pager = pager().apply { showAndWait("a") }
        // Следующая страница ещё грузится: после неудачного обновления её нужно запросить снова.
        pager.loadMore()
        answer = { _, _ -> offline }

        pager.refresh()
        runCurrent()
        assertEquals(
            content(1..2, PagedTail.HasMore, refreshError = AppError.Offline),
            pager.state.value,
        )

        answer = { _, page -> threePages(page) }
        pager.loadMoreAndWait()
        assertEquals((1..4).toList(), pager.items())
    }

    private fun TestScope.pager() = Pager<String, Int>(backgroundScope, idOf = { it }) { query, page ->
        requests += query to page
        answer(query, page)
    }

    context(scope: TestScope)
    private fun Pager<String, Int>.showAndWait(query: String) {
        show(query)
        scope.runCurrent()
    }

    context(scope: TestScope)
    private fun Pager<String, Int>.loadMoreAndWait() {
        loadMore()
        scope.runCurrent()
    }

    private fun Pager<String, Int>.items() = (state.value as UiState.Content).value.items

    private fun threePages(page: Int) =
        success(listOf(page * 2 - 1, page * 2), next = (page + 1).takeIf { it <= 3 })

    private fun success(items: List<Int>, next: Int? = null) = Outcome.Success(Page(items, next, total = 6))

    private fun content(
        items: IntRange,
        tail: PagedTail,
        isRefreshing: Boolean = false,
        refreshError: AppError? = null,
    ) = UiState.Content(PagedList(items.toList(), total = 6, tail, isRefreshing, refreshError))
}
