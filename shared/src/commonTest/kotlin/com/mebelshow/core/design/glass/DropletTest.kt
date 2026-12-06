package com.mebelshow.core.design.glass

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val COUNT = 5
private const val WIDTH = 350f
private const val HEIGHT = 52f
private const val CELL = WIDTH / COUNT

class DropletTest {
    @Test
    fun restingDropletIsCapsuleOverItsTab() {
        val droplet = droplet(head = 1f, tail = 1f)

        assertEquals(CELL, droplet.left)
        assertEquals(2 * CELL, droplet.right)
        assertEquals(HEIGHT / 2, droplet.halfHeightAt(1.5f * CELL))
        assertEquals(0f, droplet.motion, "В покое линза должна быть выключена")
    }

    @Test
    fun movingDropletStretchesAndGetsThinnerInTheMiddle() {
        val droplet = droplet(head = 2f, tail = 1f)
        val middle = (droplet.left + droplet.right) / 2

        assertEquals(CELL, droplet.left)
        assertEquals(3 * CELL, droplet.right)
        assertTrue(droplet.halfHeightAt(middle) < droplet.halfHeightAt(droplet.left + droplet.radius))
        assertTrue(droplet.radius < HEIGHT / 2, "Растянутая капля должна похудеть")
        assertTrue(droplet.motion > 0f)
    }

    @Test
    fun directionDoesNotChangeShape() = assertEquals(droplet(head = 3f, tail = 1f), droplet(head = 1f, tail = 3f))

    @Test
    fun longestStretchDoesNotTearDroplet() {
        val droplet = droplet(head = 4f, tail = 0f)

        assertTrue(droplet.halfHeightAt(WIDTH / 2) > HEIGHT / 10)
    }

    @Test
    fun overshootStaysInsideBar() {
        // Вокруг капли в панели 6 точек свободного места.
        val overshoots = listOf(droplet(head = 4.9f, tail = 4.9f), droplet(head = -0.9f, tail = -0.9f))

        overshoots.forEach { droplet ->
            assertTrue(droplet.left > -6f, "Вышла за левый край: ${droplet.left}")
            assertTrue(droplet.right < WIDTH + 6f, "Вышла за правый край: ${droplet.right}")
        }
    }

    private fun droplet(head: Float, tail: Float) = dropletBetween(head, tail, COUNT, WIDTH, HEIGHT)
}
