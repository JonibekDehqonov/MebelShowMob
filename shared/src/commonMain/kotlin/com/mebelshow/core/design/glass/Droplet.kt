package com.mebelshow.core.design.glass

import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Насколько растянутая капля худеет на концах и в талии. */
private const val END_SQUEEZE = 0.18f
private const val WAIST_SQUEEZE = 0.75f

/** Насколько капля может вдавиться в край панели, в долях ячейки: дальше её зазор кончается. */
private const val MAX_OVERSHOOT = 0.06f

private const val OUTLINE_STEPS = 48

/**
 * Форма капли в пикселях. В покое это обычная капсула, на ходу она тянется
 * между «головой» и «хвостом» и худеет посередине, как вода.
 */
internal data class Droplet(
    val left: Float,
    val right: Float,
    val centerY: Float,
    /** Половина высоты у концов. */
    val radius: Float,
    /** 0 — талии нет, 1 — капля разорвалась бы пополам. */
    val waist: Float,
    /** 0 — капля в покое, 1 — сильно растянута. По нему включается линза. */
    val motion: Float,
) {
    /** Половина высоты капли в точке [x]. Ту же формулу повторяет [DROPLET_LENS_SHADER]. */
    fun halfHeightAt(x: Float): Float {
        val fromEnd = min(x - left, right - x)

        if (fromEnd <= 0f) return 0f

        val cap = if (fromEnd < radius) sqrt(radius * radius - (radius - fromEnd) * (radius - fromEnd)) else radius
        val bump = sin(PI.toFloat() * (x - left) / (right - left))

        return cap * (1f - waist * bump * bump * bump * bump)
    }

    /** Переписывает [path]: капля рисуется каждый кадр, и новые объекты ей не нужны. */
    fun outlineTo(path: Path) {
        path.rewind()
        path.moveTo(left, centerY)

        for (step in 1..OUTLINE_STEPS) path.lineToEdge(step, -1f)
        for (step in OUTLINE_STEPS - 1 downTo 0) path.lineToEdge(step, 1f)

        path.close()
    }

    private fun Path.lineToEdge(step: Int, side: Float) {
        // У концов край почти вертикальный, поэтому точки там стоят чаще.
        val progress = (1f - cos(PI.toFloat() * step / OUTLINE_STEPS)) / 2f
        val x = left + (right - left) * progress

        lineTo(x, centerY + side * halfHeightAt(x))
    }
}

/**
 * Капля между [head] и [tail] — местами в ряду из [count] ячеек (0 — первая).
 * Голова приходит первой, хвост её догоняет: чем они дальше, тем тоньше талия.
 */
internal fun dropletBetween(head: Float, tail: Float, count: Int, width: Float, height: Float): Droplet {
    val last = (count - 1).toFloat()
    val from = softLimit(min(head, tail), last)
    val to = softLimit(max(head, tail), last)
    val stretch = to - from
    // Дальний переход тянет каплю сильнее, но не рвёт её.
    val squeeze = stretch / (stretch + 0.8f)
    val cell = width / count

    return Droplet(
        left = from * cell,
        right = (to + 1f) * cell,
        centerY = height / 2f,
        radius = min(height * (1f - END_SQUEEZE * squeeze), cell) / 2f,
        waist = WAIST_SQUEEZE * squeeze,
        motion = min(1f, stretch * 2.5f),
    )
}

/** Пружина пролетает мимо крайней ячейки. Капля мягко упирается в край, а не замирает на нём. */
private fun softLimit(place: Float, last: Float): Float {
    val inside = place.coerceIn(0f, last)
    val over = place - inside

    return inside + over / (1f + abs(over) / MAX_OVERSHOOT)
}
