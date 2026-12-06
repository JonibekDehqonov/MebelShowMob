package com.mebelshow.feature.product.presentation.details

import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.cityToShow
import com.mebelshow.testing.branch
import com.mebelshow.testing.contact
import com.mebelshow.testing.productDetails
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProductContactsTest {
    private val storePhone = contact(1, ContactType.Phone, "tel:+992900000001")
    private val primaryPhone = contact(2, ContactType.Phone, "tel:+992900000002", isPrimary = true)
    private val whatsApp = contact(3, ContactType.WhatsApp, "https://wa.me/992900000003")
    private val telegram = contact(4, ContactType.Telegram, "https://t.me/armon")
    private val instagram = contact(5, ContactType.Instagram, "https://instagram.com/armon")
    private val email = contact(6, ContactType.Email, "mailto:shop@example.test")

    @Test
    fun branchPhoneIsCalledFirst() {
        val branchPhone = contact(7, ContactType.Phone, "tel:+992900000007")
        val details = productDetails(
            contacts = listOf(storePhone),
            showrooms = listOf(branch(1, contacts = listOf(branchPhone))),
        )

        assertEquals("tel:+992900000007", details.contactActions().callUrl)
    }

    @Test
    fun withoutBranchPhoneTheStorePrimaryPhoneIsCalled() {
        val details = productDetails(contacts = listOf(storePhone, primaryPhone), showrooms = listOf(branch(1)))

        assertEquals("tel:+992900000002", details.contactActions().callUrl)
        assertEquals("tel:+992900000002", details.callUrl(branch(2)))
    }

    @Test
    fun telegramIsPreferredOverWhatsApp() {
        val details = productDetails(contacts = listOf(whatsApp, telegram, instagram))

        assertEquals(telegram, details.contactActions().messenger)
        assertEquals(listOf(whatsApp, telegram, instagram), details.socials())
    }

    @Test
    fun instagramIsNotAMessengerForTheWriteButton() {
        val details = productDetails(contacts = listOf(instagram, email))

        assertNull(details.contactActions().messenger)
        assertEquals(listOf(instagram), details.socials())
    }

    /** Маршрут ведёт туда же, куда звонок, а не к случайному адресу. */
    @Test
    fun routeLeadsOnlyToTheFirstAddress() {
        val details = productDetails(showrooms = listOf(branch(1, mapUrl = null), branch(2)))

        assertNull(details.contactActions().routeUrl)
    }

    @Test
    fun productWithoutContactsAndAddressesHasNoActions() {
        val details = productDetails(contacts = emptyList(), showrooms = emptyList())

        assertEquals(ContactActions(callUrl = null, messenger = null, routeUrl = null), details.contactActions())
    }

    @Test
    fun cityIsNotRepeatedWhenTheAddressAlreadyNamesIt() {
        assertNull(branch(1, city = "Душанбе", address = "душанбе ").cityToShow())
        assertNull(branch(2, city = "Душанбе", address = "Душанбе, ул. Рудаки, 5").cityToShow())
        assertEquals("Душанбе", branch(3, city = "Душанбе", address = "ул. Рудаки, 5").cityToShow())
        assertNull(branch(4, city = null).cityToShow())
    }
}
