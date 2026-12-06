package com.mebelshow.feature.product.presentation.details

import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.Messengers
import com.mebelshow.core.domain.callUrl
import com.mebelshow.core.domain.primaryOf
import com.mebelshow.core.domain.socials
import com.mebelshow.feature.product.domain.ProductDetails

/**
 * Главные действия внизу страницы, как на сайте: звонок, мессенджер, маршрут
 * до главного адреса. Чего у салона нет, того и нет на экране.
 *
 * @param messenger null — вместо него кнопка «Все контакты».
 */
internal data class ContactActions(
    val callUrl: String?,
    val messenger: Contact?,
    val routeUrl: String?,
)

internal fun ProductDetails.contactActions(): ContactActions {
    // Первый адрес — главный: на сайте он тоже выделен и стоит первым.
    val nearest = showrooms.firstOrNull()

    return ContactActions(
        callUrl = nearest?.let { callUrl(it) } ?: contacts.primaryOf(ContactType.Phone)?.url,
        messenger = Messengers.firstNotNullOfOrNull { type -> contacts.firstOrNull { it.type == type } },
        routeUrl = nearest?.mapUrl,
    )
}

internal fun ProductDetails.callUrl(branch: Branch): String? = branch.callUrl(contacts)

internal fun ProductDetails.socials(): List<Contact> = contacts.socials()
