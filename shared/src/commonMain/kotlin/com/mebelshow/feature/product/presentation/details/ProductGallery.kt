package com.mebelshow.feature.product.presentation.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mebelshow.core.design.components.DiscountBadge
import com.mebelshow.core.design.glass.glassChip
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.resources.Res
import com.mebelshow.resources.photo_number
import com.mebelshow.resources.video
import com.mebelshow.resources.zoom_in
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Как на сайте: фото 4:3, у продавцов они почти все горизонтальные. */
private const val PHOTO_RATIO = 4f / 3f
private val Inset = 12.dp

/**
 * Фото и видео товара лентой во всю ширину. Видео идут после фото.
 * Фото открывается на весь экран, видео — в плеере телефона.
 */
@Composable
internal fun ProductGallery(
    images: List<String>,
    videos: List<String>,
    discountPercent: Int?,
    pagerState: PagerState,
    onPhotoClick: (Int) -> Unit,
    onVideoClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val slideCount = images.size + videos.size

    Box(modifier.fillMaxWidth().aspectRatio(PHOTO_RATIO).background(AppTheme.colors.photo)) {
        if (slideCount == 0) {
            Icon(
                AppIcons.Sofa,
                contentDescription = null,
                modifier = Modifier.align(Alignment.Center).size(48.dp),
                tint = AppTheme.colors.textMuted,
            )
        } else {
            HorizontalPager(pagerState, Modifier.fillMaxSize()) { page ->
                if (page < images.size) {
                    Photo(images[page], page, images.size, onClick = { onPhotoClick(page) })
                } else {
                    VideoSlide(onClick = { onVideoClick(videos[page - images.size]) })
                }
            }
        }

        if (discountPercent != null) {
            DiscountBadge(discountPercent, Modifier.align(Alignment.BottomStart).padding(Inset))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.BottomEnd).padding(Inset),
        ) {
            // До видео долистывают не все, поэтому на фото есть ссылка прямо на него.
            if (videos.isNotEmpty() && images.isNotEmpty() && pagerState.currentPage < images.size) {
                OverlayChip(
                    text = stringResource(Res.string.video),
                    onClick = { scope.launch { pagerState.animateScrollToPage(images.size) } },
                )
            }

            if (slideCount > 1) {
                // Номер уже озвучивает само фото.
                OverlayChip("${pagerState.currentPage + 1} / $slideCount", Modifier.clearAndSetSemantics {})
            }
        }
    }
}

@Composable
private fun Photo(url: String, index: Int, count: Int, onClick: () -> Unit) {
    val label = stringResource(Res.string.photo_number, index + 1, count)
    val action = stringResource(Res.string.zoom_in)

    AsyncImage(
        model = url,
        contentDescription = label,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClickLabel = action, role = Role.Image, onClick = onClick),
    )
}

@Composable
private fun VideoSlide(onClick: () -> Unit) {
    val label = stringResource(Res.string.video)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).background(Color.White.copy(alpha = 0.9f), AppShapes.Pill),
        ) {
            Icon(AppIcons.Play, contentDescription = null, Modifier.size(26.dp), tint = Color.Black)
        }
        Text(label, color = Color.White, style = AppTheme.typography.chip)
    }
}

@Composable
private fun OverlayChip(text: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Text(
        text = text,
        color = AppTheme.colors.text,
        style = AppTheme.typography.chip,
        modifier = modifier
            .glassChip(AppShapes.Pill)
            .clip(AppShapes.Pill)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
