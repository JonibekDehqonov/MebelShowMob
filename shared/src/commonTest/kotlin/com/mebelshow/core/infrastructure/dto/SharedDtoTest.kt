package com.mebelshow.core.infrastructure.dto

import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.GeoPoint
import com.mebelshow.core.domain.Page
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SharedDtoTest {
    @Test
    fun nextPageExistsOnlyBeforeTheLastOne() {
        assertEquals(Page(listOf("1"), nextPage = 2, total = 7), page(current = 1, last = 3).toDomain(Int::toString))
        assertNull(page(current = 3, last = 3).toDomain { it }.nextPage)
        // Список успел сократиться, пока его листали.
        assertNull(page(current = 9, last = 3).toDomain { it }.nextPage)
    }

    @Test
    fun everyContactTypeOfTheServerIsKnown() {
        val types = listOf("phone", "telegram", "whatsapp", "instagram", "email", "website")

        assertEquals(
            ContactType.entries - ContactType.Other,
            types.map { contact(type = it) }.toContacts().map(Contact::type),
        )
    }

    @Test
    fun newContactTypeStaysUsableAndOneWithoutLinkIsSkipped() {
        val contacts = listOf(contact(type = "viber"), contact(type = "phone", url = null)).toContacts()

        assertEquals(listOf(ContactType.Other), contacts.map(Contact::type))
    }

    @Test
    fun branchIsOnTheMapOnlyWithBothCoordinates() {
        assertEquals(GeoPoint(38.5, 68.7), branch(latitude = 38.5, longitude = 68.7).toBranch().location)
        assertNull(branch(latitude = 38.5, longitude = null).toBranch().location)
    }

    @Test
    fun blankWorkingHoursAreAbsent() {
        assertNull(branch(workingHours = " ").toBranch().workingHours)
        assertEquals("9:00–18:00", branch(workingHours = "9:00–18:00").toBranch().workingHours)
    }

    private fun page(current: Int, last: Int) = PageDto(listOf(1), PageMetaDto(current, last, total = 7))

    private fun contact(type: String, url: String? = "https://example.test") =
        ContactDto(id = 1, type = type, value = "value", url = url)

    private fun branch(latitude: Double? = null, longitude: Double? = null, workingHours: String? = null) =
        BranchDto(id = 1, address = "Address", workingHours = workingHours, latitude = latitude, longitude = longitude)
}
