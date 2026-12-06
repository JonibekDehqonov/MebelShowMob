package com.mebelshow.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.components.AiButton
import com.mebelshow.core.design.components.BrandLogo
import com.mebelshow.core.design.components.PrimaryButton
import com.mebelshow.core.design.components.ProductCard
import com.mebelshow.core.design.components.ProductCardUi
import com.mebelshow.core.design.components.SecondaryButton
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.design.theme.pageBackground
import com.mebelshow.core.design.theme.statusBarScrim
import com.mebelshow.testing.ScreenshotConfig
import com.mebelshow.testing.renderScreenshot
import kotlin.test.Test
import kotlin.test.assertTrue

/** Элементы, у которых пока нет своего экрана: здесь видно, что они не сломались. */
class ComponentsScreenshotTest {
    @Test
    fun componentsAreDrawnInBothThemes() {
        forBothThemes("components") { Components() }
    }

    @Test
    fun statusBarScrimIsDrawnOverDarkAndLightPhotos() {
        forBothThemes("status-bar-scrim") {
            Box(Modifier.fillMaxSize().background(if (AppTheme.colors.isDark) Color.White else Color.Black)) {
                Box(Modifier.fillMaxWidth().statusBarScrim(WindowInsets(top = 52.dp))) {
                    Text("12:30", Modifier.padding(start = 24.dp, top = 16.dp))
                }
            }
        }
    }

    private fun forBothThemes(name: String, content: @Composable () -> Unit) {
        listOf(false, true).forEach { dark ->
            val theme = if (dark) "dark" else "light"
            val file = renderScreenshot("$name-$theme", ScreenshotConfig(darkTheme = dark), content)

            assertTrue(file.length() > 0)
        }
    }

    @Composable
    private fun Components() {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().pageBackground().padding(16.dp),
        ) {
            BrandLogo()
            // Редкие буквы таджикского и узбекского: нет в шрифте — будут видны квадраты.
            Text("Ғӣқӯҳҷ Oʻgʻ 12 500", style = AppTheme.typography.titleMedium)
            PrimaryButton("Позвонить", onClick = {}, icon = AppIcons.Phone)
            PrimaryButton("Позвонить", onClick = {}, enabled = false)
            SecondaryButton("Адреса", onClick = {}, icon = AppIcons.Pin)
            AiButton(onClick = {})
            // Сердечек на экранах нет до этапа 5.
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.GridGap)) {
                listOf(false, true).forEach { isFavorite ->
                    ProductCard(
                        product = ProductCardUi(id = 1, name = "Угловой диван", imageUrl = null, price = "4 800 с."),
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        isFavorite = isFavorite,
                        onFavoriteChange = {},
                    )
                }
            }
        }
    }
}
