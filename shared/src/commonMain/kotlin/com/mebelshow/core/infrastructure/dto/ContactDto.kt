package com.mebelshow.core.infrastructure.dto

import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.ContactType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ответ ContactResource из mebel-pro. */
@Serializable
internal data class ContactDto(
    val id: Long,
    val type: String,
    val value: String,
    val label: String? = null,
    @SerialName("is_primary") val isPrimary: Boolean = false,
    val url: String? = null,
)

/** Ссылки нет только у пустого контакта и у неизвестного серверу типа: нажимать там не на что. */
internal fun List<ContactDto>.toContacts(): List<Contact> = mapNotNull { contact ->
    contact.url?.let { url ->
        Contact(
            id = contact.id,
            type = contact.type.toContactType(),
            value = contact.value,
            label = contact.label,
            isPrimary = contact.isPrimary,
            url = url,
        )
    }
}

private fun String.toContactType(): ContactType = when (this) {
    "phone" -> ContactType.Phone
    "telegram" -> ContactType.Telegram
    "whatsapp" -> ContactType.WhatsApp
    "instagram" -> ContactType.Instagram
    "email" -> ContactType.Email
    "website" -> ContactType.Website
    else -> ContactType.Other
}
