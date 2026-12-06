package com.mebelshow.core.design.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.design.theme.pageBackground
import com.mebelshow.core.design.theme.statusBarScrim
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Каркас экрана: содержимое уходит под стеклянные панели, а отступ, чтобы его
 * начало и конец не прятались под ними, приходит в [content].
 *
 * Стекло работает только внутри [topBar] и [bottomBar]: в [content] оно
 * оказалось бы внутри собственного фона, а такое Haze не поддерживает.
 */
@Composable
internal fun GlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = rememberHazeState()
    // Где стекла нет, незачем и записывать содержимое в отдельный слой.
    val source = if (LocalGlassSupport.current == GlassSupport.None) Modifier else Modifier.hazeSource(backdrop)

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = AppTheme.colors.text,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
                // fillMaxWidth: подложка под часами нужна и экранам без верхней панели.
                Box(Modifier.fillMaxWidth().statusBarScrim()) { topBar() }
            }
        },
        bottomBar = { CompositionLocalProvider(LocalGlassBackdrop provides backdrop, content = bottomBar) },
    ) { padding ->
        Box(source.fillMaxSize().pageBackground()) {
            content(padding)
        }
    }
}
