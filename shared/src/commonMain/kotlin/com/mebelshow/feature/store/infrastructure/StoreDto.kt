package com.mebelshow.feature.store.infrastructure

import com.mebelshow.core.infrastructure.dto.BranchDto
import com.mebelshow.core.infrastructure.dto.ContactDto
import com.mebelshow.core.infrastructure.dto.toBranch
import com.mebelshow.core.infrastructure.dto.toContacts
import com.mebelshow.feature.store.domain.Store
import com.mebelshow.feature.store.domain.StoreDetails
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Ответ StoreCardResource из mebel-pro. Начиная с description идут поля
 * страницы салона (StoreResource), в списках их нет.
 */
@Serializable
internal data class StoreDto(
    val id: Long,
    val name: String,
    val slug: String,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    val city: String? = null,
    @SerialName("branch_count") val branchCount: Int? = null,
    @SerialName("products_count") val productsCount: Int? = null,
    val url: String,
    val description: String? = null,
    val branches: List<BranchDto> = emptyList(),
    val contacts: List<ContactDto> = emptyList(),
)

internal fun StoreDto.toDomain() = Store(
    id = id,
    slug = slug,
    name = name,
    logoUrl = logoUrl,
    coverUrl = coverUrl,
    city = city,
    branchCount = branchCount,
    productsCount = productsCount,
    shareUrl = url,
)

internal fun StoreDto.toDetails() = StoreDetails(
    store = toDomain(),
    description = description?.takeIf(String::isNotBlank),
    branches = branches.map(BranchDto::toBranch),
    contacts = contacts.toContacts(),
)
