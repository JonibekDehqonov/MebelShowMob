package com.mebelshow.feature.product.presentation.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coil3.compose.AsyncImage
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.presentation.LightSystemBarIcons
import com.mebelshow.resources.Res
import com.mebelshow.resources.close
import com.mebelshow.resources.photo_number
import com.mebelshow.resources.zoom_in
import com.mebelshow.resources.zoom_out
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** На какую долю высоты экрана нужно утянуть фото, чтобы оно закрылось. */
private const val DISMISS_FRACTION = 0.18f
private const val DISMISS_VELOCITY = 1800f
private const val MAX_BACKDROP_FADE = 0.7f
private val ChromeColor = Color.White
private val ChromeBackground = Color.Black.copy(alpha = 0.45f)

/**
 * Фото на весь экран, как в Telegram и на сайте: листать в стороны, щипок или
 * двойное нажатие — увеличить, утянуть вверх или вниз — закрыть, одно нажатие —
 * спрятать панели. Фон всегда тёмный, в любой теме: так фото лучше видно.
 *
 * @param onPageChange галерея под окном встаёт на то же фото.
 */
@Composable
internal fun PhotoViewer(
    images: List<String>,
    initialPage: Int,
    title: String,
    onPageChange: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage) { images.size }
    val zooms = remember(images) { List(images.size) { PhotoZoom() } }
    val scope = rememberCoroutineScope()
    var isChromeVisible by remember { mutableStateOf(true) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableFloatStateOf(1f) }
    val current = zooms[pagerState.currentPage]

    LightSystemBarIcons()

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = onClose,
    )

    // Пролистанное фото возвращается к обычному виду.
    LaunchedEffect(pagerState.settledPage) {
        zooms.forEachIndexed { index, zoom -> if (index != pagerState.settledPage) zoom.reset() }
        onPageChange(pagerState.settledPage)
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { height = it.height.toFloat().coerceAtLeast(1f) }
            .background(Color.Black.copy(alpha = 1f - (abs(dragY) / height).coerceIn(0f, MAX_BACKDROP_FADE)))
            .draggable(
                state = rememberDraggableState { dragY += it },
                orientation = Orientation.Vertical,
                enabled = !current.isZoomed,
                onDragStopped = { velocity ->
                    if (abs(dragY) > height * DISMISS_FRACTION || abs(velocity) > DISMISS_VELOCITY) {
                        onClose()
                    } else {
                        animate(dragY, 0f) { value, _ -> dragY = value }
                    }
                },
            ),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !current.isZoomed,
            modifier = Modifier.fillMaxSize().graphicsLayer { translationY = dragY },
        ) { page ->
            ZoomablePhoto(
                url = images[page],
                label = stringResource(Res.string.photo_number, page + 1, images.size),
                zoom = zooms[page],
                onTap = { isChromeVisible = !isChromeVisible },
            )
        }

        AnimatedVisibility(
            visible = isChromeVisible && dragY == 0f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            ViewerTopBar(
                title = title,
                counter = if (images.size > 1) "${pagerState.currentPage + 1} / ${images.size}" else null,
                isZoomed = current.isZoomed,
                onClose = onClose,
                onZoomClick = { scope.launch { current.toggle(Offset.Zero) } },
            )
        }
    }
}

@Composable
private fun ZoomablePhoto(url: String, label: String, zoom: PhotoZoom, onTap: () -> Unit) {
    val scope = rememberCoroutineScope()

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { zoom.bounds = it.toSize() }
            .pointerInput(zoom) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { position ->
                        val center = Offset(size.width / 2f, size.height / 2f)

                        scope.launch { zoom.toggle(position - center) }
                    },
                )
            }
            .pointerInput(zoom) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)

                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }

                        // Одним пальцем по обычному фото листают и закрывают окно — это не наше.
                        if (fingers > 1 || zoom.isZoomed) {
                            val center = Offset(size.width / 2f, size.height / 2f)

                            zoom.transform(event.calculateZoom(), event.calculatePan(), event.calculateCentroid() - center)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        AsyncImage(
            model = url,
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom.scale
                    scaleY = zoom.scale
                    translationX = zoom.offset.x
                    translationY = zoom.offset.y
                },
        )
    }
}

@Composable
private fun ViewerTopBar(
    title: String,
    counter: String?,
    isZoomed: Boolean,
    onClose: () -> Unit,
    onZoomClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(ChromeBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(4.dp),
    ) {
        ChromeButton(AppIcons.Back, stringResource(Res.string.close), onClose)
        Column(Modifier.weight(1f)) {
            if (counter != null) {
                Text(counter, color = ChromeColor, style = AppTheme.typography.chip)
            }
            Text(
                text = title,
                color = ChromeColor.copy(alpha = 0.8f),
                style = AppTheme.typography.small,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ChromeButton(
            icon = if (isZoomed) AppIcons.ZoomOut else AppIcons.ZoomIn,
            contentDescription = stringResource(if (isZoomed) Res.string.zoom_out else Res.string.zoom_in),
            onClick = onZoomClick,
        )
    }
}

@Composable
private fun ChromeButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(AppShapes.Pill)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Icon(icon, contentDescription = null, Modifier.size(22.dp), tint = ChromeColor)
    }
}
