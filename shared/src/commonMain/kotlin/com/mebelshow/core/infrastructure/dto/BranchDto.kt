package com.mebelshow.core.infrastructure.dto

import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.GeoPoint
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ответ BranchResource из mebel-pro. */
@Serializable
internal data class BranchDto(
    val id: Long,
    val city: String? = null,
    val address: String,
    @SerialName("working_hours") val workingHours: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("map_url") val mapUrl: String? = null,
    val contacts: List<ContactDto> = emptyList(),
)

internal fun BranchDto.toBranch() = Branch(
    id = id,
    city = city,
    address = address,
    workingHours = workingHours?.takeIf(String::isNotBlank),
    location = if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null,
    mapUrl = mapUrl,
    contacts = contacts.toContacts(),
)
