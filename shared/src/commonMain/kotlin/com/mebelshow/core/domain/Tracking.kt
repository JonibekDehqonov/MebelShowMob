package com.mebelshow.core.domain

/** То, что приложение сообщает в статистику сайта. Её видят салоны в кабинете и админ. */
sealed interface TrackedEvent {
    data class ProductViewed(val productId: Long, val slug: String, val storeId: Long?) : TrackedEvent

    data class StoreViewed(val storeId: Long, val slug: String) : TrackedEvent

    /** «Позвонить» или «Написать»: салону важно знать, сколько покупателей с ним связались. */
    data class ContactClicked(val type: ContactType, val storeId: Long, val productId: Long? = null) : TrackedEvent
}

/**
 * Отправляет событие и не ждёт ответа. Не ушло — пропадает: ради статистики
 * не стоит ни задерживать экран, ни копить события на телефоне.
 */
fun interface Tracker {
    fun track(event: TrackedEvent)
}
