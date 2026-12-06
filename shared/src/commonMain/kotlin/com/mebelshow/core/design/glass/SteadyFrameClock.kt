package com.mebelshow.core.design.glass

import androidx.compose.runtime.MonotonicFrameClock
import kotlin.math.min

/** Чуть больше кадра на 60 Гц: обычные кадры часы не замедляют. */
internal const val MAX_STEP_NANOS = 24_000_000L

/**
 * Часы, которые не навёрстывают пропущенные кадры. Открытие раздела надолго
 * занимает телефон, и по обычным часам анимация после паузы перескакивает
 * вперёд. По этим она продолжается с того же места.
 */
internal class SteadyFrameClock(private val source: MonotonicFrameClock) : MonotonicFrameClock {
    private var lastFrame: Long? = null
    private var now = 0L

    override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R =
        source.withFrameNanos { frame ->
            // В одном кадре часы спрашивают несколько анимаций: второй раз шаг нулевой.
            now += min(frame - (lastFrame ?: frame), MAX_STEP_NANOS)
            lastFrame = frame

            onFrame(now)
        }
}
