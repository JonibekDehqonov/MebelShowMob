package com.mebelshow.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/** Для тестов с нажатиями: надписи ищем по-русски, какой бы язык ни был на компьютере. */
abstract class UiTest : MainDispatcherTest() {
    /**
     * Навигация на компьютере узнаёт главный поток, запуская задачу на Dispatchers.Main прямо из
     * потока окна. Очередь StandardTestDispatcher разбирает поток теста, а он в это время сам ждёт
     * окно — тест зависал навсегда. Незамкнутый диспетчер выполняет такую задачу сразу.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun mainDispatcher(): TestDispatcher = UnconfinedTestDispatcher()

    private val previousLocale = Locale.getDefault()

    @BeforeTest
    fun useRussian() = Locale.setDefault(Locale.forLanguageTag("ru"))

    @AfterTest
    fun restoreLocale() = Locale.setDefault(previousLocale)
}
