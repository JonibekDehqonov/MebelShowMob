package com.mebelshow.feature.search.infrastructure

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.infrastructure.network.DataEnvelope
import com.mebelshow.core.infrastructure.network.apiCall
import com.mebelshow.feature.search.domain.PhotoMatch
import com.mebelshow.feature.search.domain.PhotoSearch
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.Serializable

/** Снимок на сервере не хранится: его смотрит ИИ и сразу забывает. */
internal class KtorPhotoSearch(private val client: HttpClient) : PhotoSearch {
    override suspend fun find(jpeg: ByteArray): Outcome<PhotoMatch?> = apiCall(
        request = {
            client.submitFormWithBinaryData(
                url = "catalog/search/photo",
                formData = formData {
                    append(
                        key = "photo",
                        value = jpeg,
                        headers = Headers.build {
                            append(HttpHeaders.ContentType, ContentType.Image.JPEG.toString())
                            append(HttpHeaders.ContentDisposition, "filename=\"photo.jpg\"")
                        },
                    )
                },
            )
        },
        parse = { response -> response.body<DataEnvelope<PhotoMatchDto?>>().data?.toDomain() },
    )
}

@Serializable
internal data class PhotoMatchDto(val categories: List<String> = emptyList(), val color: String? = null)

private fun PhotoMatchDto.toDomain(): PhotoMatch? =
    PhotoMatch(categories.toSet(), color?.takeIf(String::isNotBlank)).takeIf { it.categories.isNotEmpty() || it.color != null }
