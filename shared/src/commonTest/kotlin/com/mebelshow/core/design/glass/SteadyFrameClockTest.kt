package com.mebelshow.core.design.glass

import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FRAME = 16_000_000L

class SteadyFrameClockTest {
    @Test
    fun normalFramesKeepTheirPace() = runTest {
        val clock = SteadyFrameClock(FakeClock(1_000L, 1_000L + FRAME, 1_000L + 2 * FRAME))

        assertEquals(listOf(0L, FRAME, 2 * FRAME), List(3) { clock.withFrameNanos { it } })
    }

    @Test
    fun longPauseDoesNotMakeAnimationJump() = runTest {
        val clock = SteadyFrameClock(FakeClock(0L, 300_000_000L, 300_000_000L + FRAME))

        assertEquals(listOf(0L, MAX_STEP_NANOS, MAX_STEP_NANOS + FRAME), List(3) { clock.withFrameNanos { it } })
    }

    @Test
    fun animationsInOneFrameSeeSameTime() = runTest {
        val clock = SteadyFrameClock(FakeClock(0L, FRAME, FRAME))

        assertEquals(listOf(0L, FRAME, FRAME), List(3) { clock.withFrameNanos { it } })
    }

    private class FakeClock(vararg frames: Long) : MonotonicFrameClock {
        private val times = frames.iterator()

        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R = onFrame(times.next())
    }
}
