package com.mebelshow.feature.catalog.infrastructure

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.map
import com.mebelshow.core.infrastructure.network.DataEnvelope
import com.mebelshow.core.infrastructure.network.apiCall
import com.mebelshow.core.infrastructure.storage.ResponseCache
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.City
import com.mebelshow.feature.catalog.domain.FilterOptions
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.serialization.builtins.ListSerializer

/** Публичный каталог mebelshow.com: /api/v1/catalog. */
internal class KtorCatalogRepository(
    private val client: HttpClient,
    cache: ResponseCache,
) : CatalogRepository {
    private val categories = cache.response("categories", ListSerializer(CategoryDto.serializer())) { language ->
        fetchList("catalog/categories", language)
    }

    private val cities = cache.response("cities", ListSerializer(CityDto.serializer())) { language ->
        fetchList("catalog/cities", language)
    }

    override suspend fun categories(refresh: Boolean): Outcome<List<Category>> =
        categories.get(refresh).map { it.map(CategoryDto::toDomain) }

    override suspend fun cities(refresh: Boolean): Outcome<List<City>> =
        cities.get(refresh).map { it.map(CityDto::toDomain) }

    override suspend fun filterOptions(): Outcome<FilterOptions> = apiCall(
        request = { client.get("catalog/filters") },
        parse = { response -> response.body<DataEnvelope<FilterOptionsDto>>().data.toDomain() },
    )

    private suspend inline fun <reified T> fetchList(path: String, language: String): Outcome<List<T>> = apiCall(
        // Язык задан явно: если его сменят посреди запроса, ответ не сохранится под чужим языком.
        request = { client.get(path) { header(HttpHeaders.AcceptLanguage, language) } },
        parse = { response -> response.body<DataEnvelope<List<T>>>().data },
    )
}
