package com.mebelshow.core.domain

/** Способ связаться с салоном. Нужен и товарам, и салонам, поэтому лежит в core. */
data class Contact(
    val id: Long,
    val type: ContactType,
    /** Как его показать: номер, имя пользователя, адрес сайта. */
    val value: String,
    /** Подпись продавца, например «Отдел кухонь». */
    val label: String?,
    val isPrimary: Boolean,
    /** Готовая ссылка для нажатия: tel:…, https://t.me/… */
    val url: String,
)

enum class ContactType {
    Phone,
    Telegram,
    WhatsApp,
    Instagram,
    Email,
    Website,

    /** Тип, которого эта версия приложения ещё не знает. */
    Other,
}

/** Мессенджеры в порядке важности: на них покупатели пишут салонам чаще всего. */
val Messengers = listOf(ContactType.Telegram, ContactType.WhatsApp)

/** Мессенджеры и соцсети салона — их показывают кнопками под адресами. */
fun List<Contact>.socials(): List<Contact> = filter { it.type in Messengers || it.type == ContactType.Instagram }

/** Основной контакт этого типа, если продавец его отметил, иначе первый. */
fun List<Contact>.primaryOf(type: ContactType): Contact? {
    val ofType = filter { it.type == type }

    return ofType.firstOrNull { it.isPrimary } ?: ofType.firstOrNull()
}

/**
 * Каким контактом салона открыли ссылку; null — это не контакт (видео, адрес на карте).
 * Звонок на номер филиала тоже звонок, хотя в списке контактов салона его может не быть.
 */
fun List<Contact>.contactTypeOf(url: String): ContactType? = when {
    url.startsWith("tel:") -> ContactType.Phone
    else -> firstOrNull { it.url == url }?.type?.takeIf { it != ContactType.Other }
}
