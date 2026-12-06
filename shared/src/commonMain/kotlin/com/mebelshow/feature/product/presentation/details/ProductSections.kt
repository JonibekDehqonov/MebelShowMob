package com.mebelshow.feature.product.presentation.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.components.BranchItem
import com.mebelshow.core.design.components.MetaItem
import com.mebelshow.core.design.components.ProductCard
import com.mebelshow.core.design.components.ProductCardUi
import com.mebelshow.core.design.components.SectionHeader
import com.mebelshow.core.design.components.SocialChips
import com.mebelshow.core.design.components.surfaceCard
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.feature.product.domain.ProductSpec
import com.mebelshow.resources.Res
import com.mebelshow.resources.addresses
import com.mebelshow.resources.description
import com.mebelshow.resources.old_price
import com.mebelshow.resources.open_store
import com.mebelshow.resources.related
import com.mebelshow.resources.sku
import com.mebelshow.resources.sku_copy
import com.mebelshow.resources.specs
import com.mebelshow.resources.store_title
import org.jetbrains.compose.resources.stringResource

private const val RELATED_COLUMNS = 2

/** Название, цена, где посмотреть, артикул. */
@Composable
internal fun ProductHeader(details: ProductDetails, onCopy: (String) -> Unit, modifier: Modifier = Modifier) {
    val product = details.product
    val discount = product.price.discount

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(product.name, style = AppTheme.typography.titleMedium)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(product.price.text, style = AppTheme.typography.titleLarge)

            if (discount != null) {
                val label = stringResource(Res.string.old_price, discount.oldPriceText)

                Text(
                    text = discount.oldPriceText,
                    color = AppTheme.colors.textMuted,
                    style = AppTheme.typography.body,
                    textDecoration = TextDecoration.LineThrough,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            details.cities().takeIf { it.isNotEmpty() }?.let { cities ->
                MetaItem(AppIcons.Pin, cities.first() + if (cities.size > 1) " +${cities.size - 1}" else "")
            }
            details.sku?.let { sku -> Sku(sku, onCopy) }
        }
    }
}

/** Города, где товар можно посмотреть. Без адресов — город из карточки. */
private fun ProductDetails.cities(): List<String> =
    showrooms.mapNotNull(Branch::city).distinct().ifEmpty { listOfNotNull(product.city) }

/** Артикул называют салону по телефону, поэтому он копируется одним нажатием. */
@Composable
private fun Sku(sku: String, onCopy: (String) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = AppDimens.RowHeight)
            .clip(AppShapes.Pill)
            .clickable(onClickLabel = stringResource(Res.string.sku_copy), role = Role.Button) { onCopy(sku) }
            .padding(horizontal = 4.dp),
    ) {
        Text(stringResource(Res.string.sku), color = AppTheme.colors.textMuted, style = AppTheme.typography.small)
        Text(sku, style = AppTheme.typography.small)
        Icon(AppIcons.Copy, contentDescription = null, Modifier.size(14.dp), tint = AppTheme.colors.textMuted)
    }
}

@Composable
internal fun Specs(specs: List<ProductSpec>, modifier: Modifier = Modifier) {
    SectionCard(stringResource(Res.string.specs), modifier) {
        specs.forEachIndexed { index, spec ->
            if (index > 0) {
                HorizontalDivider(color = AppTheme.colors.line)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            ) {
                Text(
                    text = spec.name,
                    color = AppTheme.colors.textMuted,
                    style = AppTheme.typography.body,
                    modifier = Modifier.weight(1f),
                )
                Text(spec.value, style = AppTheme.typography.body, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun Description(html: String, onLink: (String) -> Unit, modifier: Modifier = Modifier) {
    val blocks = remember(html, onLink) { parseRichText(html, onLink) }

    if (blocks.isEmpty()) {
        return
    }

    SectionCard(stringResource(Res.string.description), modifier, spacing = 10.dp) {
        blocks.forEach { block -> RichBlockText(block) }
    }
}

@Composable
private fun RichBlockText(block: RichBlock) {
    when (block.kind) {
        RichBlock.Kind.Paragraph -> Text(block.text, style = AppTheme.typography.body)
        RichBlock.Kind.Heading -> Text(block.text, style = AppTheme.typography.titleMedium)
        RichBlock.Kind.ListItem -> Row {
            Text(block.marker.orEmpty(), style = AppTheme.typography.body, modifier = Modifier.width(22.dp))
            Text(block.text, style = AppTheme.typography.body)
        }
        RichBlock.Kind.Quote -> Row {
            Box(Modifier.width(3.dp).heightIn(min = 20.dp).background(AppTheme.colors.line))
            Spacer(Modifier.width(10.dp))
            Text(block.text, color = AppTheme.colors.textMuted, style = AppTheme.typography.body)
        }
    }
}

/**
 * Салон и адреса, где товар можно посмотреть вживую. Название салона ведёт
 * на его страницу.
 */
@Composable
internal fun Addresses(
    details: ProductDetails,
    onOpen: (String) -> Unit,
    onStoreClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val branches = details.showrooms
    val store = details.product.store

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Адресов нет, а салон есть — раздел всё равно нужен: из него переходят в салон.
        SectionHeader(
            if (branches.isEmpty()) stringResource(Res.string.store_title) else stringResource(Res.string.addresses, branches.size),
        )

        Column(Modifier.surfaceCard()) {
            if (store != null) {
                StoreLink(store.name, onClick = { onStoreClick(store.slug) })
            }

            branches.forEachIndexed { index, branch ->
                if (index > 0 || store != null) {
                    HorizontalDivider(Modifier.padding(vertical = 14.dp), color = AppTheme.colors.line)
                }
                BranchItem(branch, details.callUrl(branch), onOpen)
            }

            val socials = details.socials()
            if (socials.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = AppTheme.colors.line)
                SocialChips(socials, onOpen)
            }
        }
    }
}

/** Строка салона целиком нажимается: попасть в мелкую стрелку пальцем трудно. */
@Composable
private fun StoreLink(name: String, onClick: () -> Unit) {
    val action = stringResource(Res.string.open_store)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShapes.TextField)
            .clickable(onClickLabel = action, role = Role.Button, onClick = onClick),
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = AppTheme.typography.titleMedium)
            Text(
                // Сколько адресов, уже сказано в заголовке, а куда ведёт строка — нет.
                text = action,
                color = AppTheme.colors.textMuted,
                style = AppTheme.typography.small,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, Modifier.size(20.dp), tint = AppTheme.colors.textMuted)
    }
}

/** Ещё из этого салона: обычные карточки, по две в ряд. */
@Composable
internal fun Related(
    products: List<Product>,
    favorites: Set<String>,
    onFavoriteChange: (Product, Boolean) -> Unit,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(Res.string.related))

        products.chunked(RELATED_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.GridGap)) {
                row.forEach { product ->
                    ProductCard(
                        product = product.toCardUi(),
                        onClick = { onProductClick(product.slug) },
                        modifier = Modifier.weight(1f),
                        isFavorite = product.slug in favorites,
                        onFavoriteChange = { onFavoriteChange(product, it) },
                    )
                }
                repeat(RELATED_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun Product.toCardUi() = ProductCardUi(
    id = id,
    name = name,
    imageUrl = imageUrl,
    price = price.text,
    oldPrice = price.discount?.oldPriceText,
    discountPercent = price.discount?.percent,
    city = city,
)

@Composable
private fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title)
        Column(Modifier.surfaceCard(), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}
