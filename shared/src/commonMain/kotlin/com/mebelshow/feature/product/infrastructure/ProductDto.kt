package com.mebelshow.feature.product.infrastructure

import com.mebelshow.core.infrastructure.dto.BranchDto
import com.mebelshow.core.infrastructure.dto.ContactDto
import com.mebelshow.core.infrastructure.dto.toBranch
import com.mebelshow.core.infrastructure.dto.toContacts
import com.mebelshow.core.domain.Discount
import com.mebelshow.core.domain.Price
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.feature.product.domain.ProductSpec
import com.mebelshow.core.domain.ProductStore
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.roundToLong

/**
 * Ответ ProductCardResource из mebel-pro. Начиная с sku идут поля страницы
 * товара (ProductResource), в списках их нет.
 */
@Serializable
internal data class ProductDto(
    val id: Long,
    val slug: String,
    val name: String,
    val price: Double? = null,
    @SerialName("old_price") val oldPrice: Double? = null,
    val currency: String,
    @SerialName("formatted_price") val formattedPrice: String,
    @SerialName("discount_percent") val discountPercent: Int? = null,
    @SerialName("main_image_url") val mainImageUrl: String? = null,
    val store: ProductStoreDto? = null,
    val city: String? = null,
    @SerialName("showroom_count") val showroomCount: Int = 0,
    val url: String,
    val sku: String? = null,
    @SerialName("description_html") val descriptionHtml: String? = null,
    @SerialName("image_urls") val imageUrls: List<String> = emptyList(),
    @SerialName("video_urls") val videoUrls: List<String> = emptyList(),
    val specs: List<ProductSpecDto> = emptyList(),
    val contacts: List<ContactDto> = emptyList(),
    val showrooms: List<BranchDto> = emptyList(),
)

@Serializable
internal data class ProductStoreDto(
    val id: Long? = null,
    val name: String? = null,
    val slug: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
)

@Serializable
internal data class ProductSpecDto(val name: String, val value: String)

/** Похожие товары лежат рядом с data, а не внутри. */
@Serializable
internal data class ProductPageDto(val data: ProductDto, val related: List<ProductDto> = emptyList())

internal fun ProductPageDto.toDomain() = ProductDetails(
    product = data.toDomain(),
    storeId = data.store?.id,
    sku = data.sku,
    descriptionHtml = data.descriptionHtml?.takeIf(String::isNotBlank),
    imageUrls = data.imageUrls,
    videoUrls = data.videoUrls,
    specs = data.specs.map { ProductSpec(it.name, it.value) },
    contacts = data.contacts.toContacts(),
    showrooms = data.showrooms.map(BranchDto::toBranch),
    related = related.map { it.toDomain() },
)

internal fun ProductDto.toDomain() = Product(
    id = id,
    slug = slug,
    name = name,
    price = Price(formattedPrice, discount()),
    imageUrl = mainImageUrl,
    store = store?.toDomain(),
    city = city,
    showroomCount = showroomCount,
    shareUrl = url,
)

private fun ProductStoreDto.toDomain(): ProductStore? =
    if (slug != null && name != null) ProductStore(slug, name, logoUrl) else null

private fun ProductDto.discount(): Discount? {
    // «Договорной» цене со старой ценой сервер насчитает скидку 100 %: показывать её нельзя.
    if (price == null || oldPrice == null || discountPercent == null || discountPercent <= 0) {
        return null
    }

    return Discount(discountPercent, "${groupThousands(oldPrice)} ${currencySymbol()}")
}

/** Готовым текстом приходит только новая цена. Знак валюты для старой берём из неё: «2 400 с.» → «с.» */
private fun ProductDto.currencySymbol(): String {
    // В «Бесплатно» цифр нет, и знака валюты тоже: тогда показываем её код.
    val symbol = if (formattedPrice.any(Char::isDigit)) formattedPrice.takeLastWhile { !it.isDigit() }.trim() else ""

    return symbol.ifEmpty { currency }
}

/** 12500 → «12 500», как на сайте. */
private fun groupThousands(amount: Double): String =
    amount.roundToLong().toString().reversed().chunked(3).joinToString(" ").reversed()
