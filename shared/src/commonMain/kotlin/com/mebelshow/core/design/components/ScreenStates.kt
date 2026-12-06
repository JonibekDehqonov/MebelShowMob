package com.mebelshow.core.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.AppError
import com.mebelshow.resources.Res
import com.mebelshow.resources.error_busy
import com.mebelshow.resources.error_offline
import com.mebelshow.resources.error_unexpected
import com.mebelshow.resources.retry
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = AppTheme.colors.accent, modifier = Modifier.size(36.dp))
    }
}

@Composable
internal fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = AppIcons.Sofa,
    hint: String? = null,
    action: @Composable () -> Unit = {},
) {
    StateMessage(modifier) {
        Icon(icon, contentDescription = null, Modifier.size(40.dp), tint = AppTheme.colors.textMuted)
        Text(title, style = AppTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (hint != null) {
            Text(
                text = hint,
                color = AppTheme.colors.textMuted,
                style = AppTheme.typography.body,
                textAlign = TextAlign.Center,
            )
        }
        action()
    }
}

@Composable
internal fun ErrorState(error: AppError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    // Экран упал из-за сети — как только связь вернулась, пробуем сами, без кнопки.
    if (error == AppError.Offline) {
        val isOnline = LocalIsOnline.current
        val retry by rememberUpdatedState(onRetry)
        var wasOffline by remember { mutableStateOf(!isOnline) }
        LaunchedEffect(isOnline) {
            if (!isOnline) {
                wasOffline = true
            } else if (wasOffline) {
                wasOffline = false
                retry()
            }
        }
    }

    StateMessage(modifier) {
        Text(error.message(), style = AppTheme.typography.body, textAlign = TextAlign.Center)
        SecondaryButton(stringResource(Res.string.retry), onRetry)
    }
}

@Composable
private fun AppError.message(): String = when (this) {
    AppError.Offline -> stringResource(Res.string.error_offline)
    AppError.Busy -> stringResource(Res.string.error_busy)
    AppError.NotFound, AppError.InvalidRequest, AppError.Unexpected -> stringResource(Res.string.error_unexpected)
}

@Composable
private fun StateMessage(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize().padding(24.dp),
    ) {
        content()
    }
}
