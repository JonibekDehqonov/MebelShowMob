package com.mebelshow.core.design.glass

import androidx.compose.ui.graphics.RenderEffect

/** Вода в капле: увеличивает и изгибает то, над чем она проплывает. */
internal interface DropletLens {
    fun renderEffect(droplet: Droplet): RenderEffect
}

/** Шейдеры есть там же, где преломление, поэтому вызывать только при [GlassSupport.Refraction]. */
internal expect fun createDropletLens(): DropletLens

internal const val LENS_CONTENT = "content"
internal const val LENS_ENDS = "ends"
internal const val LENS_SHAPE = "shape"
internal const val LENS_MOTION = "motion"

/**
 * Один текст подходит и Android (AGSL), и остальным (SkSL).
 * ends — левый и правый край; shape — середина по высоте, радиус и талия.
 */
internal const val DROPLET_LENS_SHADER = """
uniform shader content;
uniform float2 ends;
uniform float3 shape;
uniform float motion;

float halfHeightAt(float x) {
    float radius = shape.y;
    float inner = radius - min(min(x - ends.x, ends.y - x), radius);
    float cap = sqrt(max(radius * radius - inner * inner, 0.0));
    float bump = sin(3.14159265 * (x - ends.x) / (ends.y - ends.x));
    return cap * (1.0 - shape.z * bump * bump * bump * bump);
}

half4 main(float2 point) {
    if (point.x <= ends.x || point.x >= ends.y) return content.eval(point);

    float edge = halfHeightAt(point.x);
    float2 axis = float2(clamp(point.x, ends.x + shape.y, ends.y - shape.y), shape.x);
    float depth = length(point - axis) / max(min(edge, shape.y), 1.0);

    if (depth >= 1.0) return content.eval(point);

    // Середина увеличивает, а к краю сдвиг сходит на нет: надпись изгибается, но не рвётся.
    float bulge = (1.0 - depth * depth) * motion;
    float2 source = point - (point - axis) * bulge * 0.30;
    float2 spread = (point - axis) * bulge * depth * 0.035;

    half4 red = content.eval(source + spread);
    half4 green = content.eval(source);
    half4 blue = content.eval(source - spread);

    return half4(red.r, green.g, blue.b, max(green.a, max(red.a, blue.a)));
}
"""
