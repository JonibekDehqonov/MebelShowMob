package com.mebelshow.core.domain

/** Филиал салона. Нужен и товарам, и салонам, поэтому лежит в core. */
data class Branch(
    val id: Long,
    val city: String?,
    val address: String,
    /** Продавец пишет часы работы в свободной форме: «открыто сейчас» по ним не посчитать. */
    val workingHours: String?,
    val location: GeoPoint?,
    val mapUrl: String?,
    val contacts: List<Contact>,
)

data class GeoPoint(val latitude: Double, val longitude: Double)

/** Телефон адреса, а если своего у адреса нет — салона. */
fun Branch.callUrl(storeContacts: List<Contact>): String? =
    (contacts.primaryOf(ContactType.Phone) ?: storeContacts.primaryOf(ContactType.Phone))?.url

/**
 * Город под адресом, если адрес сам его ещё не называет. Продавцы часто пишут
 * в адрес только город («Душанбе»), и тогда строка повторялась бы дважды.
 */
fun Branch.cityToShow(): String? = city?.takeUnless { city ->
    val street = address.trim()
    val name = city.trim()

    street.equals(name, ignoreCase = true) || street.startsWith("$name,", ignoreCase = true)
}
