package com.mebelshow.core.design.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mebelshow.core.design.glass.glassChip
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.resources.Res
import com.mebelshow.resources.old_price
import org.jetbrains.compose.resources.stringResource

private const val PHOTO_RATIO = 3f / 4f
private val PhotoInset = 8.dp

/** Готовое к показу: цены уже с пробелами и валютой страны магазина. */
@Immutable
data class ProductCardUi(
    val id: Long,
    val name: String,
    val imageUrl: String?,
    val price: String,
    val oldPrice: String? = null,
    val discountPercent: Int? = null,
    val city: String? = null,
)

/**
 * Карточка товара: фото 3:4, цена плашкой на нём, ниже название и город.
 * Сердечко лежит рядом с нажимаемой областью, а не внутри неё: иначе
 * TalkBack и VoiceOver читают обе кнопки как одну.
 *
 * @param onFavoriteChange null — без сердечка.
 */
@Composable
internal fun ProductCard(
    product: ProductCardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onFavoriteChange: ((Boolean) -> Unit)? = null,
) {
    // Одна группа: экранный диктор прочитает товар и сразу его сердечко, а не все сердечка ряда подряд.
    Box(modifier.semantics { isTraversalGroup = true }) {
        Column(Modifier.fillMaxWidth().clip(AppShapes.Card).clickable(onClick = onClick)) {
            Box(Modifier.fillMaxWidth().aspectRatio(PHOTO_RATIO).clip(AppShapes.Card)) {
                ProductPhoto(product.imageUrl)

                product.discountPercent?.let { percent ->
                    DiscountBadge(percent, Modifier.align(Alignment.TopStart).padding(PhotoInset))
                }

                PriceChip(
                    price = product.price,
                    oldPrice = product.oldPrice,
                    modifier = Modifier.align(Alignment.BottomStart).padding(PhotoInset),
                )
            }

            ProductCaption(product.name, product.city)
        }

        if (onFavoriteChange != null) {
            // Прозрачные края 48-точечной зоны нажатия уже дают 4 из 8 dp отступа.
            FavoriteButton(isFavorite, onFavoriteChange, Modifier.align(Alignment.TopEnd).padding(PhotoInset / 2))
        }
    }
}

@Composable
internal fun DiscountBadge(percent: Int, modifier: Modifier = Modifier) {
    Text(
        text = "−$percent%",
        color = AppTheme.colors.onAccent,
        style = AppTheme.typography.badge,
        modifier = modifier
            .background(AppTheme.colors.accent, AppShapes.Pill)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun ProductPhoto(url: String?) {
    var isLoaded by remember(url) { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(AppTheme.colors.photo), contentAlignment = Alignment.Center) {
        if (!isLoaded) {
            Icon(AppIcons.Sofa, contentDescription = null, Modifier.size(40.dp), tint = AppTheme.colors.textMuted)
        }

        AsyncImage(
            model = url,
            // Название написано под фото: второй раз его озвучивать незачем.
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { isLoaded = true },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Цену не обрезаем никогда. Если старой рядом тесно, её не показываем: в две строки
 * плашка закрывала пол-фото, а скидку и так видно по значку «−20%» сверху.
 */
@Composable
private fun PriceChip(price: String, oldPrice: String?, modifier: Modifier = Modifier) {
    Layout(
        modifier = modifier
            .glassChip(AppShapes.PriceChip)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        content = { PriceTexts(price, oldPrice) },
    ) { measurables, constraints ->
        val free = constraints.copy(minWidth = 0, minHeight = 0)
        val current = measurables[0].measure(free)
        val gap = PriceGap.roundToPx()
        val old = measurables.getOrNull(1)?.measure(free)
            ?.takeIf { current.width + gap + it.width <= constraints.maxWidth }
        val width = current.width + (old?.let { gap + it.width } ?: 0)
        val height = maxOf(current.height, old?.height ?: 0)

        layout(width, height) {
            current.place(0, (height - current.height) / 2)
            old?.place(current.width + gap, (height - old.height) / 2)
        }
    }
}

private val PriceGap = 6.dp

@Composable
private fun PriceTexts(price: String, oldPrice: String?) {
    Text(price, color = AppTheme.colors.text, style = AppTheme.typography.price)

    if (oldPrice != null) {
        val label = stringResource(Res.string.old_price, oldPrice)

        Text(
            text = oldPrice,
            color = AppTheme.colors.onGlassMuted,
            style = AppTheme.typography.small,
            textDecoration = TextDecoration.LineThrough,
            // Зачёркивание не слышно: озвучиваем «Старая цена: …».
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

@Composable
private fun ProductCaption(name: String, city: String?) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
    ) {
        Text(
            text = name,
            color = AppTheme.colors.text,
            style = AppTheme.typography.cardName,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (city != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Pin, contentDescription = null, Modifier.size(12.dp), tint = AppTheme.colors.textMuted)
                Text(
                    text = city,
                    color = AppTheme.colors.textMuted,
                    style = AppTheme.typography.small,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
