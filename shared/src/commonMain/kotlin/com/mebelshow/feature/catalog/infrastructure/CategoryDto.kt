package com.mebelshow.feature.catalog.infrastructure

import com.mebelshow.feature.catalog.domain.Category
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ответ CategoryResource из mebel-pro. */
@Serializable
internal data class CategoryDto(
    val id: Long,
    val name: String,
    val slug: String,
    @SerialName("parent_id") val parentId: Long? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    val icon: String? = null,
)

internal fun CategoryDto.toDomain() = Category(
    id = id,
    name = name,
    slug = slug,
    parentId = parentId,
    imageUrl = imageUrl,
    icon = icon,
)
