package com.mebelshow.feature.store.infrastructure

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.infrastructure.dto.PageDto
import com.mebelshow.core.infrastructure.dto.toDomain
import com.mebelshow.core.infrastructure.network.DataEnvelope
import com.mebelshow.core.infrastructure.network.apiCall
import com.mebelshow.feature.store.domain.Store
import com.mebelshow.feature.store.domain.StoreDetails
import com.mebelshow.feature.store.domain.StoreRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.encodeURLPathPart

internal class KtorStoreRepository(private val client: HttpClient) : StoreRepository {
    override suspend fun stores(cities: Set<String>, page: Int): Outcome<Page<Store>> = apiCall(
        request = {
            client.get("catalog/stores") {
                cities.forEach { parameter("cities[]", it) }
                parameter("page", page)
            }
        },
        parse = { response -> response.body<PageDto<StoreDto>>().toDomain { it.toDomain() } },
    )

    override suspend fun store(slug: String): Outcome<StoreDetails> = apiCall(
        // slug может прийти из внешней ссылки: косая черта в нём не должна менять адрес запроса.
        request = { client.get("catalog/stores/${slug.encodeURLPathPart()}") },
        parse = { response -> response.body<DataEnvelope<StoreDto>>().data.toDetails() },
    )
}
