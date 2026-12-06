package com.mebelshow.core.domain

import com.mebelshow.testing.contact
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ContactTest {
    private val contacts = listOf(
        contact(1, ContactType.Telegram, "https://t.me/armon"),
        contact(2, ContactType.Email, "mailto:shop@example.test"),
        contact(3, ContactType.Other, "https://vk.com/armon"),
    )

    @Test
    fun linkIsRecognisedByTheContactItCameFrom() {
        assertEquals(ContactType.Telegram, contacts.contactTypeOf("https://t.me/armon"))
        assertEquals(ContactType.Email, contacts.contactTypeOf("mailto:shop@example.test"))
    }

    @Test
    fun anyPhoneNumberIsACall() {
        assertEquals(ContactType.Phone, emptyList<Contact>().contactTypeOf("tel:+992900000001"))
    }

    @Test
    fun unknownTypesAndOtherLinksAreNotContacts() {
        assertNull(contacts.contactTypeOf("https://vk.com/armon"))
        assertNull(contacts.contactTypeOf("https://maps.example.test/1"))
    }
}
