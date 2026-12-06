package com.mebelshow.core.design.glass

import platform.UIKit.UIAccessibilityIsReduceTransparencyEnabled

internal actual fun platformGlassSupport(): GlassSupport =
    if (UIAccessibilityIsReduceTransparencyEnabled()) GlassSupport.None else GlassSupport.Refraction
