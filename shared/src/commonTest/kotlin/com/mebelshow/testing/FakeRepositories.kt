package com.mebelshow.testing

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.City
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.catalog.domain.FilterOptions
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.favorites.domain.FavoriteProducts
import com.mebelshow.feature.favorites.domain.withFavorite
import com.mebelshow.feature.store.domain.Store
import com.mebelshow.feature.store.domain.StoreDetails
import com.mebelshow.feature.store.domain.StoreRepository
import com.mebelshow.feature.assistant.domain.AssistantRepository
import com.mebelshow.feature.assistant.domain.ChatMessage
import com.mebelshow.feature.search.domain.PhotoMatch
import com.mebelshow.feature.search.domain.PhotoSearch
import com.mebelshow.feature.search.domain.SearchHistory
import com.mebelshow.feature.search.domain.withQuery
import com.mebelshow.core.domain.Connectivity
import com.mebelshow.core.domain.TrackedEvent
import com.mebelshow.core.domain.Tracker
import kotlinx.coroutines.flow.MutableStateFlow

/** Пока ответ не задан, связи нет. После refresh = true отвечает тем, что лежит в fresh. */
internal class FakeCatalog(
    var categories: Outcome<List<Category>> = Outcome.Failure(AppError.Offline),
    var cities: Outcome<List<City>> = Outcome.Failure(AppError.Offline),
    var options: Outcome<FilterOptions> = Outcome.Failure(AppError.Offline),
) : CatalogRepository {
    var freshCategories: Outcome<List<Category>>? = null
    var freshCities: Outcome<List<City>>? = null

    /** Названия вызванных методов по порядку. */
    val calls = mutableListOf<String>()

    override suspend fun categories(refresh: Boolean): Outcome<List<Category>> {
        calls += "categories"
        if (refresh) freshCategories?.let { categories = it }

        return categories
    }

    override suspend fun cities(refresh: Boolean): Outcome<List<City>> {
        calls += "cities"
        if (refresh) freshCities?.let { cities = it }

        return cities
    }

    override suspend fun filterOptions(): Outcome<FilterOptions> {
        calls += "filterOptions"

        return options
    }
}

/** Страницы товаров отвечает [answer], отдельный товар — [details]; по умолчанию товара нет. */
internal class FakeProducts(
    var details: suspend (slug: String) -> Outcome<ProductDetails> = { Outcome.Failure(AppError.NotFound) },
    var answer: suspend (ProductFilter, page: Int) -> Outcome<Page<Product>>,
) : ProductRepository {
    val requests = mutableListOf<Pair<ProductFilter, Int>>()

    /** slug запрошенных страниц товара по порядку. */
    val detailRequests = mutableListOf<String>()

    /** Сколько товаров на странице просили; null — сколько отдаёт сервер. */
    val perPages = mutableListOf<Int?>()

    override suspend fun products(filter: ProductFilter, page: Int, perPage: Int?): Outcome<Page<Product>> {
        requests += filter to page
        perPages += perPage

        return answer(filter, page)
    }

    override suspend fun product(slug: String): Outcome<ProductDetails> {
        detailRequests += slug

        return details(slug)
    }
}

internal class FakeCityChoice(city: String? = null) : CityChoice {
    override val slug = MutableStateFlow(city)

    override suspend fun choose(slug: String?) {
        this.slug.value = slug
    }
}

/** Избранное в памяти, с тем же порядком и пределом, что и настоящее. */
internal class FakeFavorites(vararg slugs: String) : FavoriteProducts {
    override val slugs = MutableStateFlow(slugs.toList())

    override suspend fun setFavorite(slug: String, isFavorite: Boolean) {
        this.slugs.value = this.slugs.value.withFavorite(slug, isFavorite)
    }
}

/** Страницы салонов отвечает [answer], отдельный салон — [details]; по умолчанию салона нет. */
internal class FakeStores(
    var details: suspend (slug: String) -> Outcome<StoreDetails> = { Outcome.Failure(AppError.NotFound) },
    var answer: suspend (cities: Set<String>, page: Int) -> Outcome<Page<Store>> = { _, _ ->
        Outcome.Failure(AppError.Offline)
    },
) : StoreRepository {
    val requests = mutableListOf<Pair<Set<String>, Int>>()
    val detailRequests = mutableListOf<String>()

    override suspend fun stores(cities: Set<String>, page: Int): Outcome<Page<Store>> {
        requests += cities to page

        return answer(cities, page)
    }

    override suspend fun store(slug: String): Outcome<StoreDetails> {
        detailRequests += slug

        return details(slug)
    }
}

/** Недавние запросы в памяти, с тем же порядком и пределом, что и настоящие. */
internal class FakeSearchHistory(vararg queries: String) : SearchHistory {
    override val queries = MutableStateFlow(queries.toList())

    override suspend fun remember(query: String) {
        this.queries.value = this.queries.value.withQuery(query)
    }

    override suspend fun clear() {
        queries.value = emptyList()
    }
}

/** Отвечает [answer]; по умолчанию связи нет. */
internal class FakePhotoSearch(
    var answer: suspend (ByteArray) -> Outcome<PhotoMatch?> = { Outcome.Failure(AppError.Offline) },
) : PhotoSearch {
    val photos = mutableListOf<ByteArray>()

    override suspend fun find(jpeg: ByteArray): Outcome<PhotoMatch?> {
        photos += jpeg

        return answer(jpeg)
    }
}

/** Отвечает [answer]; по умолчанию связи нет. Запоминает, о чём и с какой перепиской спросили. */
internal class FakeAssistant(
    var answer: suspend (message: String) -> Outcome<String> = { Outcome.Failure(AppError.Offline) },
) : AssistantRepository {
    val questions = mutableListOf<Pair<String, List<ChatMessage>>>()

    override suspend fun ask(message: String, history: List<ChatMessage>): Outcome<String> {
        questions += message to history

        return answer(message)
    }
}

/** Ничего никуда не шлёт, только запоминает события. */
internal class FakeTracker : Tracker {
    val events = mutableListOf<TrackedEvent>()

    override fun track(event: TrackedEvent) {
        events += event
    }
}

/** Связь включают и выключают из теста. */
internal class FakeConnectivity(isOnline: Boolean = true) : Connectivity {
    override val isOnline = MutableStateFlow(isOnline)
}
