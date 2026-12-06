package com.mebelshow.core.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mebelshow.resources.Res
import com.mebelshow.resources.onest_bold
import com.mebelshow.resources.onest_medium
import com.mebelshow.resources.onest_regular
import com.mebelshow.resources.onest_semibold
import org.jetbrains.compose.resources.Font

private val HeadingLineHeight = 1.2.em
private val TextLineHeight = 1.45.em

@Immutable
data class AppTypography(
    /** Заголовок экрана, цена на странице товара. */
    val titleLarge: TextStyle,
    /** Заголовок раздела. */
    val titleMedium: TextStyle,
    /** Описания и списки. */
    val body: TextStyle,
    /** Главная и вторичная кнопки. */
    val button: TextStyle,
    /** Название товара в карточке. */
    val cardName: TextStyle,
    /** Цена в карточке. */
    val price: TextStyle,
    /** Город, артикул, примечания, старая цена. */
    val small: TextStyle,
    /** Метка скидки. */
    val badge: TextStyle,
    val chip: TextStyle,
    /** Подпись пункта нижней панели. */
    val tab: TextStyle,
)

/** Onest знает и таджикские буквы (ғ, ӣ, қ, ӯ, ҳ, ҷ), и узбекские ʻ и ʼ. */
@Composable
internal fun rememberAppTypography(): AppTypography {
    val onest = FontFamily(
        Font(Res.font.onest_regular, FontWeight.Normal),
        Font(Res.font.onest_medium, FontWeight.Medium),
        Font(Res.font.onest_semibold, FontWeight.SemiBold),
        Font(Res.font.onest_bold, FontWeight.Bold),
    )

    return remember(onest) {
        fun style(size: Int, weight: FontWeight, lineHeight: TextUnit, spacing: TextUnit = TextUnit.Unspecified) =
            TextStyle(
                fontFamily = onest,
                fontSize = size.sp,
                fontWeight = weight,
                lineHeight = lineHeight,
                letterSpacing = spacing,
            )

        AppTypography(
            titleLarge = style(24, FontWeight.Bold, HeadingLineHeight, (-0.02).em),
            titleMedium = style(18, FontWeight.Bold, HeadingLineHeight, (-0.02).em),
            body = style(15, FontWeight.Normal, TextLineHeight),
            button = style(15, FontWeight.SemiBold, HeadingLineHeight),
            cardName = style(13, FontWeight.Medium, HeadingLineHeight),
            price = style(14, FontWeight.Bold, HeadingLineHeight),
            small = style(12, FontWeight.Normal, HeadingLineHeight),
            badge = style(12, FontWeight.Bold, HeadingLineHeight),
            chip = style(13, FontWeight.SemiBold, HeadingLineHeight),
            tab = style(11, FontWeight.SemiBold, HeadingLineHeight),
        )
    }
}
