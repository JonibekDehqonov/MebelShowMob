package com.mebelshow.feature.search.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mebelshow.core.design.components.CategoryChip
import com.mebelshow.core.design.components.EmptyState
import com.mebelshow.core.design.components.GlassIconButton
import com.mebelshow.core.design.components.SectionHeader
import com.mebelshow.core.design.glass.GlassScaffold
import com.mebelshow.core.design.glass.glass
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.presentation.FavoriteMarks
import com.mebelshow.core.presentation.ProductGrid
import com.mebelshow.core.presentation.rememberCameraCapture
import com.mebelshow.core.presentation.rememberPhotoPicker
import com.mebelshow.core.presentation.ProductGridActions
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.search.domain.PhotoMatch
import com.mebelshow.resources.Res
import com.mebelshow.resources.back
import com.mebelshow.resources.nothing_found
import com.mebelshow.resources.products_count
import com.mebelshow.resources.search_categories
import com.mebelshow.resources.search_clear_history
import com.mebelshow.resources.search_clear_query
import com.mebelshow.resources.search_field
import com.mebelshow.resources.search_nothing_hint
import com.mebelshow.resources.search_placeholder
import com.mebelshow.resources.search_recent
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Куда ведут нажатия на экране поиска. */
internal class SearchCallbacks(
    val onBack: () -> Unit,
    val onCategoryClick: (slug: String) -> Unit,
)

/**
 * Поиск по названию и артикулу.
 *
 * @param initialQuery запрос из ссылки, например из ответа помощника. Пустой — поле ждёт ввода.
 */
@Composable
fun SearchScreen(
    initialQuery: String,
    favorites: FavoriteMarks,
    onBack: () -> Unit,
    onProductClick: (slug: String) -> Unit,
    onCategoryClick: (slug: String) -> Unit,
    onPhotoMatch: (PhotoMatch) -> Unit,
    viewModel: SearchViewModel = koinViewModel(key = "search:$initialQuery") { parametersOf(initialQuery) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pickFromGallery = rememberPhotoPicker(viewModel::searchByPhoto)
    val takePhoto = rememberCameraCapture(viewModel::searchByPhoto)
    var isChoosingSource by rememberSaveable { mutableStateOf(false) }
    // Есть и камера, и галерея — спрашиваем; есть что-то одно — сразу открываем его.
    val pickPhoto: (() -> Unit)? =
        if (takePhoto != null && pickFromGallery != null) {
            { isChoosingSource = true }
        } else {
            takePhoto ?: pickFromGallery
        }

    LaunchedEffect(state.photo) {
        val photo = state.photo
        if (photo is PhotoState.Found) {
            viewModel.photoHandled()
            onPhotoMatch(photo.match)
        }
    }

    SearchContent(
        state = state,
        favorites = favorites.slugs,
        actions = SearchActions(
            onType = viewModel::type,
            onSubmit = viewModel::submit,
            onRecentClick = viewModel::searchFor,
            onClearHistory = viewModel::clearHistory,
            grid = ProductGridActions(
                onProductClick = { product ->
                    viewModel.rememberQuery()
                    onProductClick(product.slug)
                },
                onFavoriteChange = favorites.onChange,
                onLoadMore = viewModel::loadMore,
                onRetry = viewModel::retry,
                onRefresh = viewModel::refresh,
            ),
            onPickPhoto = pickPhoto,
            onPhotoDismiss = viewModel::photoHandled,
        ),
        callbacks = SearchCallbacks(onBack, onCategoryClick),
        focusOnStart = initialQuery.isBlank(),
    )

    if (isChoosingSource && takePhoto != null && pickFromGallery != null) {
        PhotoSourceSheet(onCamera = takePhoto, onGallery = pickFromGallery, onDismiss = { isChoosingSource = false })
    }
}

internal class SearchActions(
    val onType: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onRecentClick: (String) -> Unit,
    val onClearHistory: () -> Unit,
    val grid: ProductGridActions,
    /** null — выбрать фото на этом устройстве нельзя, кнопки нет. */
    val onPickPhoto: (() -> Unit)? = null,
    val onPhotoDismiss: () -> Unit = {},
)

/** @param focusOnStart открыть сразу с клавиатурой: человек пришёл печатать. */
@Composable
internal fun SearchContent(
    state: SearchUiState,
    favorites: Set<String>,
    actions: SearchActions,
    callbacks: SearchCallbacks,
    focusOnStart: Boolean = false,
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Box(Modifier.fillMaxSize()) {
    GlassScaffold(
        topBar = {
            SearchBar(
                query = state.query,
                onType = actions.onType,
                onSubmit = {
                    keyboard?.hide()
                    actions.onSubmit()
                },
                onBack = callbacks.onBack,
                // Клавиатура закрывала бы и выбор фото, и ожидание ответа.
                onPickPhoto = actions.onPickPhoto?.let { pick -> { keyboard?.hide(); pick() } },
                focusOnStart = focusOnStart,
            )
        },
    ) { padding ->
        val results = state.results

        if (results == null) {
            Suggestions(state, actions, callbacks.onCategoryClick, padding)
        } else {
            val total = (results as? UiState.Content)?.value?.total

            ProductGrid(
                feed = results,
                query = state.query.trim(),
                favorites = favorites,
                actions = actions.grid,
                contentPadding = padding,
                gridState = gridState,
                emptyState = { modifier ->
                    EmptyState(
                        title = stringResource(Res.string.nothing_found),
                        modifier = modifier,
                        icon = AppIcons.Search,
                        hint = stringResource(Res.string.search_nothing_hint),
                    )
                },
                header = {
                    if (total != null && total > 0) {
                        SectionHeader(stringResource(Res.string.products_count, total), Modifier.padding(vertical = 4.dp))
                    }
                },
            )
        }
    }

    PhotoSearchStatus(state.photo, actions.onPickPhoto, actions.onPhotoDismiss)
    }
}

@Composable
private fun SearchBar(
    query: String,
    onType: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onPickPhoto: (() -> Unit)?,
    focusOnStart: Boolean,
) {
    val focus = remember { FocusRequester() }
    val fieldLabel = stringResource(Res.string.search_field)

    LaunchedEffect(Unit) {
        if (focusOnStart) {
            focus.requestFocus()
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = AppDimens.ScreenPadding / 2, end = AppDimens.ScreenPadding, top = 8.dp, bottom = 8.dp),
    ) {
        GlassIconButton(AppIcons.Back, stringResource(Res.string.back), onBack)

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = AppDimens.SearchBarHeight)
                .glass(AppShapes.Pill)
                .padding(start = 16.dp, end = 4.dp),
        ) {
            Icon(AppIcons.Search, contentDescription = null, Modifier.size(18.dp), tint = AppTheme.colors.onGlassMuted)

            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.search_placeholder),
                        color = AppTheme.colors.onGlassMuted,
                        style = AppTheme.typography.body,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onType,
                    singleLine = true,
                    textStyle = AppTheme.typography.body.copy(color = AppTheme.colors.text),
                    cursorBrush = SolidColor(AppTheme.colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus)
                        .semantics { contentDescription = fieldLabel },
                )
            }

            if (query.isNotEmpty()) {
                ClearButton(onClick = { onType("") })
            } else if (onPickPhoto != null) {
                PhotoButton(onClick = onPickPhoto)
            }
        }
    }
}

/** Видно маленький крестик, нажимается 48 dp. */
@Composable
private fun ClearButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(AppDimens.RowHeight)
            .clip(AppShapes.Pill)
            .clickable(onClickLabel = stringResource(Res.string.search_clear_query), role = Role.Button, onClick = onClick),
    ) {
        Icon(AppIcons.Close, stringResource(Res.string.search_clear_query), Modifier.size(16.dp), tint = AppTheme.colors.text)
    }
}

/** Пока запрос короткий: недавние запросы и главные разделы каталога. */
@Composable
private fun Suggestions(
    state: SearchUiState,
    actions: SearchActions,
    onCategoryClick: (String) -> Unit,
    padding: PaddingValues,
) {
    LazyColumn(
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding() + 4.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (state.recent.isNotEmpty()) {
            item(key = "recent-header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = AppDimens.ScreenPadding, end = 4.dp),
                ) {
                    SectionHeader(stringResource(Res.string.search_recent), Modifier.weight(1f))
                    Text(
                        text = stringResource(Res.string.search_clear_history),
                        color = AppTheme.colors.textMuted,
                        style = AppTheme.typography.small,
                        modifier = Modifier
                            .clip(AppShapes.Pill)
                            .clickable(role = Role.Button, onClick = actions.onClearHistory)
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                    )
                }
            }
            items(state.recent, key = { "recent:$it" }) { query ->
                RecentRow(query, onClick = { actions.onRecentClick(query) })
            }
        }

        if (state.categories.isNotEmpty()) {
            item(key = "categories") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = AppDimens.ScreenPadding, vertical = 12.dp),
                ) {
                    SectionHeader(stringResource(Res.string.search_categories))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.categories.forEach { category ->
                            CategoryChip(category.name, selected = false, onClick = { onCategoryClick(category.slug) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentRow(query: String, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppDimens.RowHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = AppDimens.ScreenPadding),
    ) {
        Icon(AppIcons.Clock, contentDescription = null, Modifier.size(18.dp), tint = AppTheme.colors.textMuted)
        Text(query, style = AppTheme.typography.body, maxLines = 1, modifier = Modifier.weight(1f))
    }
}
