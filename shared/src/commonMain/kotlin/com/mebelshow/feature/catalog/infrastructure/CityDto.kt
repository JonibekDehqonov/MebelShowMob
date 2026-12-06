package com.mebelshow.feature.catalog.infrastructure

import com.mebelshow.feature.catalog.domain.City
import kotlinx.serialization.Serializable

/** Ответ CityResource из mebel-pro. */
@Serializable
internal data class CityDto(val id: Long, val name: String, val slug: String)

internal fun CityDto.toDomain() = City(id = id, name = name, slug = slug)
