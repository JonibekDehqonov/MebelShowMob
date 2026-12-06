package com.mebelshow.core.design.glass

import kotlin.test.Test
import kotlin.test.assertTrue

class DropletLensTest {
    /** Ошибка в тексте шейдера видна только при запуске: компилятор Kotlin его не проверяет. */
    @Test
    fun lensShaderCompilesAndTakesDroplet() {
        val droplet = dropletBetween(head = 2f, tail = 1f, count = 5, width = 350f, height = 52f)

        assertTrue(createDropletLens().renderEffect(droplet).isSupported())
    }
}
