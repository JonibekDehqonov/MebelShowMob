package com.mebelshow.feature.product.infrastructure

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.infrastructure.dto.PageDto
import com.mebelshow.core.infrastructure.dto.toDomain
import com.mebelshow.core.infrastructure.network.apiCall
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.product.domain.ProductSort
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.encodeURLPathPart

/** Товары не хранятся на телефоне: цена должна быть сегодняшней. */
internal class KtorProductRepository(private val client: HttpClient) : ProductRepository {
    override suspend fun products(filter: ProductFilter, page: Int, perPage: Int?): Outcome<Page<Product>> = apiCall(
        request = {
            client.get("catalog/products") {
                parameters(filter)
                parameter("page", page)
                parameter("per_page", perPage)
            }
        },
        parse = { response -> response.body<PageDto<ProductDto>>().toDomain { it.toDomain() } },
    )

    override suspend fun product(slug: String): Outcome<ProductDetails> = apiCall(
        // slug может прийти из внешней ссылки: косая черта в нём не должна менять адрес запроса.
        request = { client.get("catalog/products/${slug.encodeURLPathPart()}") },
        parse = { response -> response.body<ProductPageDto>().toDomain() },
    )
}

/** Чего нет в фильтре, того нет и в запросе: parameter() пропускает null. */
private fun HttpRequestBuilder.parameters(filter: ProductFilter) {
    filter.categories.forEach { parameter("categories[]", it) }
    filter.cities.forEach { parameter("cities[]", it) }
    parameter("store", filter.store)
    filter.slugs.forEach { parameter("slugs[]", it) }
    parameter("price_min", filter.minPrice)
    parameter("price_max", filter.maxPrice)
    parameter("material", filter.material)
    parameter("color", filter.color)
    // Слово true проверка Laravel не принимает, нужна единица.
    parameter("discount", if (filter.onlyDiscounted) 1 else null)
    parameter("q", filter.query.trim().ifEmpty { null })
    parameter("sort", filter.sort?.apiName)
}

private val ProductSort.apiName: String
    get() = when (this) {
        ProductSort.Recommended -> "recommended"
        ProductSort.New -> "new"
        ProductSort.Cheap -> "cheap"
        ProductSort.Expensive -> "expensive"
        ProductSort.Discount -> "discount"
    }
