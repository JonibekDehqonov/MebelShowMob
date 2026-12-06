package com.mebelshow.core.infrastructure.tracking

import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.TrackedEvent
import com.mebelshow.core.domain.Tracker
import com.mebelshow.core.infrastructure.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Как на сайте: так сервер знает, что это тот же посетитель. */
internal const val VISITOR_HEADER = "X-Visitor-Id"

/**
 * Статистика уходит в те же таблицы, что и с сайта, поэтому экраны называются путями сайта.
 *
 * @param userAgent «как у браузера»: всё остальное сайт считает ботом и не учитывает.
 * @param scope живёт дольше экрана: событие уходит, даже если экран уже закрыли.
 */
internal class KtorTracker(
    private val client: HttpClient,
    private val visitors: VisitorIds,
    private val userAgent: String,
    private val scope: CoroutineScope,
) : Tracker {
    override fun track(event: TrackedEvent) {
        val describe = event.toRequest() ?: return

        scope.launch {
            val visitorId = visitors.current()
            apiCall(
                request = {
                    client.post {
                        header(VISITOR_HEADER, visitorId)
                        header(HttpHeaders.UserAgent, userAgent)
                        contentType(ContentType.Application.Json)
                        describe()
                    }
                },
                parse = {},
            )
        }
    }
}

@Serializable
internal data class PageViewDto(
    val route: String,
    val path: String,
    @SerialName("product_id") val productId: Long? = null,
    @SerialName("store_id") val storeId: Long? = null,
)

@Serializable
internal data class ContactClickDto(
    val type: String,
    @SerialName("store_id") val storeId: Long,
    @SerialName("product_id") val productId: Long? = null,
)

/** Пути и названия — как у страниц сайта: в «Посещениях» экран приложения выглядит так же. */
private fun TrackedEvent.toRequest(): (HttpRequestBuilder.() -> Unit)? = when (this) {
    is TrackedEvent.ProductViewed -> {
        { pageView(PageViewDto("product", "/mahsulot/$slug", productId, storeId)) }
    }
    is TrackedEvent.StoreViewed -> {
        { pageView(PageViewDto("store", "/dokon/$slug", storeId = storeId)) }
    }
    is TrackedEvent.ContactClicked -> type.serverName()?.let { name ->
        {
            url("catalog/track/contact")
            setBody(ContactClickDto(name, storeId, productId))
        }
    }
}

private fun HttpRequestBuilder.pageView(body: PageViewDto) {
    url("catalog/track/view")
    setBody(body)
}

private fun ContactType.serverName(): String? = when (this) {
    ContactType.Phone -> "phone"
    ContactType.Telegram -> "telegram"
    ContactType.WhatsApp -> "whatsapp"
    ContactType.Instagram -> "instagram"
    ContactType.Email -> "email"
    ContactType.Website -> "website"
    ContactType.Other -> null
}
