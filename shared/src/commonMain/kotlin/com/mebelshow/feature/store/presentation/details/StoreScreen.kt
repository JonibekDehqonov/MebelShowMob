package com.mebelshow.feature.store.presentation.details

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.mebelshow.core.design.components.ContactsSheet
import com.mebelshow.core.design.components.EmptyState
import com.mebelshow.core.design.components.ErrorState
import com.mebelshow.core.design.components.GlassIconButton
import com.mebelshow.core.design.components.LoadingState
import com.mebelshow.core.design.components.MetaItem
import com.mebelshow.core.design.components.PrimaryButton
import com.mebelshow.core.design.components.SectionHeader
import com.mebelshow.core.design.components.surfaceCard
import com.mebelshow.core.design.glass.GlassScaffold
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.callUrl
import com.mebelshow.core.presentation.FavoriteMarks
import com.mebelshow.core.presentation.ProductGrid
import com.mebelshow.core.presentation.ProductGridActions
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.presentation.platformActions
import com.mebelshow.feature.store.domain.Store
import com.mebelshow.feature.store.domain.StoreDetails
import com.mebelshow.feature.store.presentation.StoreLogo
import com.mebelshow.resources.Res
import com.mebelshow.resources.back
import com.mebelshow.resources.branches_count
import com.mebelshow.resources.contact_store
import com.mebelshow.resources.contacts_of
import com.mebelshow.resources.nothing_found
import com.mebelshow.resources.products_count
import com.mebelshow.resources.share
import com.mebelshow.resources.store_gone
import com.mebelshow.resources.store_gone_hint
import com.mebelshow.resources.store_products
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val COVER_RATIO = 2.4f
private val LogoSize = 76.dp
private val LogoRing = 3.dp

/**
 * Страница салона: обложка, адреса и контакты, ниже — все его товары.
 *
 * @param slug салон; может прийти и из внешней ссылки.
 */
@Composable
fun StoreScreen(
    slug: String,
    favorites: FavoriteMarks,
    onBack: () -> Unit,
    onProductClick: (slug: String) -> Unit,
    viewModel: StoreViewModel = koinViewModel(key = slug) { parametersOf(slug) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StoreContent(
        state = state,
        favorites = favorites.slugs,
        actions = ProductGridActions(
            onProductClick = { onProductClick(it.slug) },
            onFavoriteChange = favorites.onChange,
            onLoadMore = viewModel::loadMore,
            onRetry = viewModel::retry,
            onRefresh = viewModel::refresh,
        ),
        onBack = onBack,
        onLinkOpened = viewModel::linkOpened,
    )
}

@Composable
internal fun StoreContent(
    state: StoreUiState,
    favorites: Set<String>,
    actions: ProductGridActions,
    onBack: () -> Unit,
    onLinkOpened: (url: String) -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val details = (state.details as? UiState.Content)?.value
    val platform = platformActions()
    var isShowingContacts by rememberSaveable { mutableStateOf(false) }

    GlassScaffold(
        topBar = {
            StoreTopBar(
                onBack = onBack,
                onShare = details?.let { { platform.share("${it.store.name}\n${it.store.shareUrl}") } },
            )
        },
    ) { padding ->
        when (val loaded = state.details) {
            UiState.Loading -> LoadingState(Modifier.padding(padding))
            is UiState.Error -> if (loaded.error == AppError.NotFound) {
                EmptyState(
                    title = stringResource(Res.string.store_gone),
                    modifier = Modifier.padding(padding),
                    icon = AppIcons.Store,
                    hint = stringResource(Res.string.store_gone_hint),
                )
            } else {
                ErrorState(loaded.error, actions.onRetry, Modifier.padding(padding))
            }
            is UiState.Content -> ProductGrid(
                feed = state.products,
                query = loaded.value.store.slug,
                favorites = favorites,
                actions = actions,
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                gridState = gridState,
                emptyState = { EmptyState(stringResource(Res.string.nothing_found), it) },
            ) {
                StoreHeader(loaded.value, onContactClick = { isShowingContacts = true })
            }
        }
    }

    if (isShowingContacts && details != null) {
        ContactsSheet(
            title = stringResource(Res.string.contacts_of, details.store.name),
            contacts = details.contacts,
            onOpen = { url ->
                onLinkOpened(url)
                platform.open(url)
            },
            onDismiss = { isShowingContacts = false },
            branches = details.branches,
            branchCallUrl = { it.callUrl(details.contacts) },
        )
    }
}

@Composable
private fun StoreTopBar(onBack: () -> Unit, onShare: (() -> Unit)?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            // У круглых кнопок уже есть прозрачный край зоны нажатия.
            .padding(horizontal = AppDimens.ScreenPadding / 2, vertical = 4.dp),
    ) {
        GlassIconButton(AppIcons.Back, stringResource(Res.string.back), onBack)
        Spacer(Modifier.weight(1f))
        if (onShare != null) {
            GlassIconButton(AppIcons.Share, stringResource(Res.string.share), onShare)
        }
    }
}

/**
 * Всё о салоне над его товарами. Адреса и контакты не занимают страницу:
 * они в окне за одной кнопкой «Связаться».
 */
@Composable
private fun StoreHeader(details: StoreDetails, onContactClick: () -> Unit) {
    val store = details.store

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 4.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CoverAndLogo(store)
            Text(store.name, style = AppTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                store.city?.let { MetaItem(AppIcons.Pin, it) }
                details.branches.size.takeIf { it > 0 }?.let {
                    MetaItem(AppIcons.Store, stringResource(Res.string.branches_count, it))
                }
                store.productsCount?.let { MetaItem(AppIcons.Sofa, stringResource(Res.string.products_count, it)) }
            }
        }

        if (details.contacts.isNotEmpty() || details.branches.isNotEmpty()) {
            PrimaryButton(
                text = stringResource(Res.string.contact_store),
                onClick = onContactClick,
                icon = AppIcons.Phone,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        details.description?.let { description ->
            Text(description, style = AppTheme.typography.body, modifier = Modifier.surfaceCard())
        }

        SectionHeader(stringResource(Res.string.store_products))
    }
}

/** Логотип наполовину заходит на обложку, как в профилях. Без обложки он просто стоит сверху. */
@Composable
private fun CoverAndLogo(store: Store) {
    val logo: @Composable (Modifier) -> Unit = { modifier ->
        StoreLogo(
            name = store.name,
            logoUrl = store.logoUrl,
            size = LogoSize,
            // Кольцо цвета фона отделяет логотип от обложки.
            modifier = modifier.border(LogoRing, AppTheme.colors.background, AppShapes.Pill),
        )
    }
    val cover = store.coverUrl

    if (cover == null) {
        logo(Modifier)
        return
    }

    Box(Modifier.fillMaxWidth()) {
        AsyncImage(
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .padding(bottom = LogoSize / 2)
                .fillMaxWidth()
                .aspectRatio(COVER_RATIO)
                .clip(AppShapes.Card),
        )
        logo(Modifier.align(Alignment.BottomStart).padding(start = 16.dp))
    }
}
