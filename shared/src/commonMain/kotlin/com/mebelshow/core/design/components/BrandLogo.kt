package com.mebelshow.core.design.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.design.theme.BrandGold
import com.mebelshow.resources.Res
import com.mebelshow.resources.logo_mark
import org.jetbrains.compose.resources.painterResource

/** Знак MS и название, как на сайте. Имя не переводится — это бренд. */
@Composable
internal fun BrandLogo(modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Image(painterResource(Res.drawable.logo_mark), contentDescription = null, Modifier.size(36.dp))
        Text(
            text = buildAnnotatedString {
                append("Mebel")
                withStyle(SpanStyle(brush = Brush.verticalGradient(BrandGold))) { append("Show") }
            },
            color = AppTheme.colors.text,
            style = AppTheme.typography.titleLarge,
            maxLines = 1,
        )
    }
}
