package com.mebelshow.core.design.glass

import android.os.Build

/** Преломлению нужны шейдеры AGSL (API 33), размытию — RenderEffect (API 31). */
internal actual fun platformGlassSupport(): GlassSupport = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> GlassSupport.Refraction
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> GlassSupport.Blur
    else -> GlassSupport.None
}
