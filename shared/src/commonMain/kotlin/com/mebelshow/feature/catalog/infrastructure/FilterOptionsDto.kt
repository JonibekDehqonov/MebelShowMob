package com.mebelshow.feature.catalog.infrastructure

import com.mebelshow.feature.catalog.domain.FilterOptions
import com.mebelshow.feature.catalog.domain.PriceLimits
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ответ GetFilterOptionsUseCase из mebel-pro. */
@Serializable
internal data class FilterOptionsDto(
    val materials: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    @SerialName("price_range") val priceRange: PriceRangeDto? = null,
)

@Serializable
internal data class PriceRangeDto(val min: Int, val max: Int)

internal fun FilterOptionsDto.toDomain() = FilterOptions(
    materials = materials,
    colors = colors,
    prices = priceRange?.toDomain(),
)

/** Когда цен нет, сервер присылает нули: выбирать не из чего. */
private fun PriceRangeDto.toDomain(): PriceLimits? = if (max > 0) PriceLimits(min, max) else null
