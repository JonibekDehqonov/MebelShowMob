package com.mebelshow.feature.search.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.components.AppSheet
import com.mebelshow.core.design.components.PrimaryButton
import com.mebelshow.core.design.components.SecondaryButton
import com.mebelshow.core.design.components.SheetContent
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.AppError
import com.mebelshow.resources.Res
import com.mebelshow.resources.photo_search_another
import com.mebelshow.resources.photo_search_busy
import com.mebelshow.resources.photo_search_format
import com.mebelshow.resources.photo_search_loading
import com.mebelshow.resources.photo_search_loading_hint
import com.mebelshow.resources.photo_search_network
import com.mebelshow.resources.photo_search_not_found
import com.mebelshow.resources.photo_search_open
import com.mebelshow.resources.photo_search_unavailable
import com.mebelshow.resources.photo_source_camera
import com.mebelshow.resources.photo_source_gallery
import org.jetbrains.compose.resources.stringResource

/** Кнопка в поле поиска: видно иконку, нажимается 48 dp. */
@Composable
internal fun PhotoButton(onClick: () -> Unit) {
    val label = stringResource(Res.string.photo_search_open)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(AppDimens.RowHeight)
            .clip(AppShapes.Pill)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
    ) {
        Icon(AppIcons.Camera, label, Modifier.size(20.dp), tint = AppTheme.colors.text)
    }
}

/** Откуда взять фото: снять сейчас или взять готовое из галереи. Камера — главное действие. */
@Composable
internal fun PhotoSourceSheet(onCamera: () -> Unit, onGallery: () -> Unit, onDismiss: () -> Unit) {
    AppSheet(onDismiss) { close ->
        SheetContent(
            title = stringResource(Res.string.photo_search_open),
            modifier = Modifier.navigationBarsPadding().padding(bottom = 16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = AppDimens.SheetPadding),
            ) {
                PrimaryButton(
                    text = stringResource(Res.string.photo_source_camera),
                    onClick = {
                        close()
                        onCamera()
                    },
                    icon = AppIcons.Camera,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    text = stringResource(Res.string.photo_source_gallery),
                    onClick = {
                        close()
                        onGallery()
                    },
                    icon = AppIcons.Image,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Что происходит с поиском по фото: ожидание поверх экрана или окно с причиной неудачи.
 *
 * @param onPickAnother null — выбрать фото на этом устройстве нельзя.
 */
@Composable
internal fun PhotoSearchStatus(photo: PhotoState, onPickAnother: (() -> Unit)?, onDismiss: () -> Unit) {
    when (photo) {
        PhotoState.Idle, is PhotoState.Found -> Unit
        PhotoState.Searching -> PhotoSearching()
        PhotoState.NotFound -> PhotoProblem(stringResource(Res.string.photo_search_not_found), onPickAnother, onDismiss)
        PhotoState.Unreadable -> PhotoProblem(stringResource(Res.string.photo_search_format), onPickAnother, onDismiss)
        is PhotoState.Failed -> PhotoProblem(photo.error.photoMessage(), onPickAnother, onDismiss)
    }
}

/** Закрывает экран целиком: пока ИИ смотрит на фото, нажимать под ним нечего. */
@Composable
private fun PhotoSearching() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.background.copy(alpha = 0.92f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .padding(horizontal = AppDimens.ScreenPadding * 2)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            CircularProgressIndicator(color = AppTheme.colors.accent, modifier = Modifier.size(36.dp))
            Text(
                text = stringResource(Res.string.photo_search_loading),
                style = AppTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.photo_search_loading_hint),
                color = AppTheme.colors.textMuted,
                style = AppTheme.typography.small,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PhotoProblem(message: String, onPickAnother: (() -> Unit)?, onDismiss: () -> Unit) {
    AppSheet(onDismiss) { close ->
        SheetContent(
            title = stringResource(Res.string.photo_search_open),
            modifier = Modifier.navigationBarsPadding().padding(bottom = 16.dp),
        ) {
            Text(
                text = message,
                color = AppTheme.colors.textMuted,
                style = AppTheme.typography.body,
                modifier = Modifier.padding(horizontal = AppDimens.SheetPadding),
            )
            if (onPickAnother != null) {
                PrimaryButton(
                    text = stringResource(Res.string.photo_search_another),
                    onClick = {
                        close()
                        onPickAnother()
                    },
                    icon = AppIcons.Camera,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = AppDimens.SheetPadding, end = AppDimens.SheetPadding, top = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun AppError.photoMessage(): String = when (this) {
    AppError.Offline -> stringResource(Res.string.photo_search_network)
    AppError.Busy -> stringResource(Res.string.photo_search_busy)
    // Сервер не принял файл — значит, с самим снимком что-то не так.
    AppError.InvalidRequest -> stringResource(Res.string.photo_search_format)
    AppError.NotFound, AppError.Unexpected -> stringResource(Res.string.photo_search_unavailable)
}
