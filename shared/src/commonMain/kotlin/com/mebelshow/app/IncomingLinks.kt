package com.mebelshow.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ссылки на сайт, которыми открыли приложение: из мессенджера, браузера, СМС.
 * Ссылка ждёт здесь, пока экраны не будут готовы её открыть, — при холодном запуске
 * она приходит раньше, чем появляется первый экран.
 */
class IncomingLinks {
    private val pending = MutableStateFlow<String?>(null)

    internal val next: StateFlow<String?> = pending.asStateFlow()

    fun open(url: String) {
        pending.value = url
    }

    /** Открыли — забываем, чтобы поворот экрана не открыл её ещё раз. */
    internal fun handled(url: String) {
        pending.compareAndSet(url, null)
    }
}
