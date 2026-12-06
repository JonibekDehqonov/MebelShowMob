package com.mebelshow.core.design.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Размеры из дизайн-системы: в dp здесь и в px на сайте они одинаковые. */
object AppDimens {
    val ScreenPadding = 12.dp
    val GridGap = 10.dp
    val SheetPadding = 20.dp

    val SearchBarHeight = 44.dp
    val ChipHeight = 34.dp
    val ButtonHeight = 48.dp

    /** Строка, на которую нажимают целиком: выбор города, порядка товаров. */
    val RowHeight = 48.dp

    /** Видимый размер; область нажатия у обеих кнопок — не меньше 48 dp. */
    val IconButtonSize = 36.dp
    val FavoriteButtonSize = 40.dp

    val BottomBarHeight = 64.dp
    val BottomBarMargin = 14.dp
}

object AppShapes {
    val Card = RoundedCornerShape(20.dp)
    val PriceChip = RoundedCornerShape(14.dp)
    val TextField = RoundedCornerShape(14.dp)

    /** Окно, которое выезжает снизу. */
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    /** Поиск, чипы, кнопки, нижняя панель. */
    val Pill: RoundedCornerShape = CircleShape
}
