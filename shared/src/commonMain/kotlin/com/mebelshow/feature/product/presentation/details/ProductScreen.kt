package com.mebelshow.feature.product.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mebelshow.core.design.components.ContactsSheet
import com.mebelshow.core.design.components.EmptyState
import com.mebelshow.core.design.components.ErrorState
import com.mebelshow.core.design.components.GlassIconButton
import com.mebelshow.core.design.components.LoadingState
import com.mebelshow.core.design.glass.GlassScaffold
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.presentation.FavoriteMarks
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.presentation.platformActions
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.resources.Res
import com.mebelshow.resources.all_contacts
import com.mebelshow.resources.back
import com.mebelshow.resources.cannot_open
import com.mebelshow.resources.contacts_of
import com.mebelshow.resources.favorite_add
import com.mebelshow.resources.favorite_remove
import com.mebelshow.resources.product_gone
import com.mebelshow.resources.product_gone_hint
import com.mebelshow.resources.share
import com.mebelshow.resources.sku_copied
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val NOTICE_MILLIS = 2500L

/**
 * Страница товара.
 *
 * @param slug товар; может прийти и из внешней ссылки.
 * @param onProductClick товар из блока «Ещё из этого салона».
 * @param onStoreClick салон, который продаёт товар.
 */
@Composable
fun ProductScreen(
    slug: String,
    favorites: FavoriteMarks,
    onBack: () -> Unit,
    onProductClick: (slug: String) -> Unit,
    onStoreClick: (slug: String) -> Unit,
    viewModel: ProductViewModel = koinViewModel(key = slug) { parametersOf(slug) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ProductContent(
        state = state,
        onBack = onBack,
        onProductClick = onProductClick,
        onRetry = viewModel::retry,
        favorites = favorites,
        onStoreClick = onStoreClick,
        onLinkOpened = viewModel::linkOpened,
    )
}

/**
 * @param viewerPage фото, открытое на весь экран при показе. Для снимков экрана.
 */
@Composable
internal fun ProductContent(
    state: UiState<ProductDetails>,
    onBack: () -> Unit,
    onProductClick: (slug: String) -> Unit,
    onRetry: () -> Unit,
    favorites: FavoriteMarks = FavoriteMarks(),
    onStoreClick: (slug: String) -> Unit = {},
    onLinkOpened: (url: String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    viewerPage: Int? = null,
) {
    val details = (state as? UiState.Content)?.value
    val actions = platformActions()
    var notice by remember { mutableStateOf<String?>(null) }
    var isShowingContacts by rememberSaveable { mutableStateOf(false) }
    var openPhoto by rememberSaveable { mutableStateOf(viewerPage) }
    val cannotOpen = stringResource(Res.string.cannot_open)
    val copied = stringResource(Res.string.sku_copied)
    val open: (String) -> Unit = { url ->
        onLinkOpened(url)
        if (!actions.open(url)) notice = cannotOpen
    }

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(NOTICE_MILLIS)
            notice = null
        }
    }

    Box {
        GlassScaffold(
            topBar = {
                ProductTopBar(
                    onBack = onBack,
                    onShare = details?.let { { actions.share("${it.product.name}\n${it.product.shareUrl}") } },
                    isFavorite = details?.let { it.product.slug in favorites.slugs },
                    onFavoriteChange = { isFavorite -> details?.let { favorites.onChange(it.product, isFavorite) } },
                )
            },
            bottomBar = {
                Column {
                    Notice(notice)
                    if (details != null) {
                        ContactBar(details.contactActions(), open, onAllContacts = { isShowingContacts = true })
                    }
                }
            },
        ) { padding ->
            when (state) {
                UiState.Loading -> LoadingState(Modifier.padding(padding))
                is UiState.Error -> if (state.error == AppError.NotFound) {
                    EmptyState(
                        title = stringResource(Res.string.product_gone),
                        hint = stringResource(Res.string.product_gone_hint),
                        modifier = Modifier.padding(padding),
                    )
                } else {
                    ErrorState(state.error, onRetry, Modifier.padding(padding))
                }
                is UiState.Content -> ProductDetailsList(
                    details = state.value,
                    listState = listState,
                    bottomPadding = padding.calculateBottomPadding(),
                    openPhoto = openPhoto,
                    callbacks = DetailsCallbacks(
                        onPhotoClick = { openPhoto = it },
                        onOpen = open,
                        onCopy = { text ->
                            actions.copy(text)
                            notice = copied
                        },
                        onProductClick = onProductClick,
                        onStoreClick = onStoreClick,
                        favorites = favorites,
                    ),
                )
            }
        }

        val page = openPhoto
        if (details != null && page != null && page < details.imageUrls.size) {
            PhotoViewer(
                images = details.imageUrls,
                initialPage = page,
                title = details.product.name,
                onPageChange = { openPhoto = it },
                onClose = { openPhoto = null },
            )
        }
    }

    if (isShowingContacts && details != null) {
        val storeName = details.product.store?.name
        ContactsSheet(
            title = storeName?.let { stringResource(Res.string.contacts_of, it) } ?: stringResource(Res.string.all_contacts),
            contacts = details.contacts,
            onOpen = open,
            onDismiss = { isShowingContacts = false },
        )
    }
}

internal class DetailsCallbacks(
    val onPhotoClick: (Int) -> Unit,
    val onOpen: (String) -> Unit,
    val onCopy: (String) -> Unit,
    val onProductClick: (String) -> Unit,
    val onStoreClick: (String) -> Unit,
    val favorites: FavoriteMarks,
)

/**
 * Фото начинается под часами, а не за вырезом камеры: так его видно целиком.
 * Кнопки «Назад» и «Поделиться» лежат на его верхнем краю.
 */
@Composable
private fun ProductDetailsList(
    details: ProductDetails,
    listState: LazyListState,
    bottomPadding: Dp,
    openPhoto: Int?,
    callbacks: DetailsCallbacks,
) {
    val slides = details.imageUrls.size + details.videoUrls.size
    val pagerState = rememberPagerState(initialPage = openPhoto ?: 0) { slides }

    // Пролистали фото на весь экран — галерея под ним встаёт на то же место.
    LaunchedEffect(openPhoto) {
        if (openPhoto != null && openPhoto != pagerState.currentPage) {
            pagerState.scrollToPage(openPhoto)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = bottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "gallery") {
            ProductGallery(
                images = details.imageUrls,
                videos = details.videoUrls,
                discountPercent = details.product.price.discount?.percent,
                pagerState = pagerState,
                onPhotoClick = callbacks.onPhotoClick,
                onVideoClick = callbacks.onOpen,
            )
        }
        item(key = "header") { ProductHeader(details, callbacks.onCopy, Modifier.screenPadding()) }

        if (details.specs.isNotEmpty()) {
            item(key = "specs") { Specs(details.specs, Modifier.screenPadding()) }
        }

        details.descriptionHtml?.let { html ->
            item(key = "description") { Description(html, callbacks.onOpen, Modifier.screenPadding()) }
        }

        if (details.showrooms.isNotEmpty() || details.product.store != null) {
            item(key = "addresses") {
                Addresses(details, callbacks.onOpen, callbacks.onStoreClick, Modifier.screenPadding())
            }
        }

        if (details.related.isNotEmpty()) {
            item(key = "related") {
                Related(
                    products = details.related,
                    favorites = callbacks.favorites.slugs,
                    onFavoriteChange = callbacks.favorites.onChange,
                    onProductClick = callbacks.onProductClick,
                    modifier = Modifier.screenPadding(),
                )
            }
        }
    }
}

/** @param isFavorite null — товар ещё не загружен, и сердечка нет. */
@Composable
private fun ProductTopBar(
    onBack: () -> Unit,
    onShare: (() -> Unit)?,
    isFavorite: Boolean?,
    onFavoriteChange: (Boolean) -> Unit,
) {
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
        if (isFavorite != null) {
            // Как соседние кнопки, а не как сердечко на карточке: в ряду они одного размера.
            GlassIconButton(
                icon = if (isFavorite) AppIcons.HeartFilled else AppIcons.Heart,
                contentDescription = stringResource(if (isFavorite) Res.string.favorite_remove else Res.string.favorite_add),
                onClick = { onFavoriteChange(!isFavorite) },
                tint = if (isFavorite) AppTheme.colors.like else AppTheme.colors.text,
            )
        }
    }
}

internal fun Modifier.screenPadding() = padding(horizontal = AppDimens.ScreenPadding)
