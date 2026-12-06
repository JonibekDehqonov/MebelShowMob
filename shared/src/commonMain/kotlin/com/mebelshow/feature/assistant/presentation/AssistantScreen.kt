package com.mebelshow.feature.assistant.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mebelshow.core.design.components.ActionChip
import com.mebelshow.core.design.components.GlassIconButton
import com.mebelshow.core.design.glass.glass
import com.mebelshow.core.design.icons.AiSparkles
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.SiteLink
import com.mebelshow.core.domain.parseSiteLink
import com.mebelshow.feature.assistant.domain.ChatMessage
import com.mebelshow.feature.assistant.domain.ChatRole
import com.mebelshow.feature.assistant.domain.MAX_QUESTION_LENGTH
import com.mebelshow.resources.Res
import com.mebelshow.resources.assistant_busy
import com.mebelshow.resources.assistant_disclaimer
import com.mebelshow.resources.assistant_greeting
import com.mebelshow.resources.assistant_network
import com.mebelshow.resources.assistant_new_chat
import com.mebelshow.resources.assistant_placeholder
import com.mebelshow.resources.assistant_send
import com.mebelshow.resources.assistant_subtitle
import com.mebelshow.resources.assistant_suggestion_1
import com.mebelshow.resources.assistant_suggestion_2
import com.mebelshow.resources.assistant_suggestion_3
import com.mebelshow.resources.assistant_title
import com.mebelshow.resources.assistant_typing
import com.mebelshow.resources.assistant_unavailable
import com.mebelshow.resources.discounts
import com.mebelshow.resources.link_product
import com.mebelshow.resources.link_search
import com.mebelshow.resources.open_store
import com.mebelshow.resources.retry
import com.mebelshow.resources.search_field
import com.mebelshow.resources.tab_catalog
import com.mebelshow.resources.tab_favorites
import com.mebelshow.resources.tab_home
import com.mebelshow.resources.tab_stores
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Пузырь не во всю ширину: так видно, кто говорит. */
private const val BUBBLE_WIDTH_FRACTION = 0.86f

/** Длинную чужую ссылку показываем началом: целиком она займёт полэкрана. */
private const val EXTERNAL_LABEL_LENGTH = 40

/**
 * Раздел «Помощник». Ссылки в ответах открывают экраны приложения.
 *
 * @param contentPadding место под общей верхней и нижней панелями.
 * @param onLinkClick ссылка из ответа; куда она ведёт, решает приложение.
 */
@Composable
internal fun AssistantScreen(
    contentPadding: PaddingValues,
    onLinkClick: (SiteLink) -> Unit,
    viewModel: AssistantViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AssistantContent(
        state = state,
        actions = AssistantActions(
            onSend = viewModel::send,
            onRetry = viewModel::retry,
            onNewChat = viewModel::newChat,
            onLinkClick = { url -> onLinkClick(parseSiteLink(url)) },
        ),
        contentPadding = contentPadding,
    )
}

internal class AssistantActions(
    /** @return false — вопрос не ушёл, и текст должен остаться в поле. */
    val onSend: (String) -> Boolean,
    val onRetry: () -> Unit,
    val onNewChat: () -> Unit,
    val onLinkClick: (url: String) -> Unit,
)

@Composable
internal fun AssistantContent(
    state: AssistantUiState,
    actions: AssistantActions,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val send: (String) -> Unit = { text -> if (actions.onSend(text)) draft = "" }
    // Клавиатура выше нижней панели: тогда поле ввода поднимается вместе с ней.
    val bottom = max(contentPadding.calculateBottomPadding(), WindowInsets.ime.asPaddingValues().calculateBottomPadding())
    val itemCount = state.messages.size + if (state.isWaiting || state.error != null) 1 else 0

    // Новое сообщение должно быть видно сразу, а не ниже края экрана.
    LaunchedEffect(itemCount, bottom) {
        listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
    }

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding(), bottom = bottom)) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = AppDimens.ScreenPadding, vertical = 8.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            item(key = "intro") { Intro(hasMessages = state.messages.isNotEmpty(), onNewChat = actions.onNewChat) }
            item(key = "greeting") { Bubble(ChatRole.Assistant) { Text(stringResource(Res.string.assistant_greeting), style = AppTheme.typography.body) } }

            if (state.messages.isEmpty()) {
                item(key = "suggestions") { Suggestions(onClick = send) }
            }

            itemsIndexed(state.messages, key = { index, _ -> "message:$index" }) { _, message ->
                MessageBubble(message, state.names, actions.onLinkClick)
            }

            when {
                state.isWaiting -> item(key = "typing") { Typing() }
                state.error != null -> item(key = "error") { ErrorRow(state.error, actions.onRetry) }
            }
        }

        InputBar(
            draft = draft,
            onDraftChange = { draft = it.take(MAX_QUESTION_LENGTH) },
            onSend = { send(draft) },
            canSend = draft.isNotBlank() && !state.isWaiting,
        )
    }
}

@Composable
private fun Intro(hasMessages: Boolean, onNewChat: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(44.dp).background(AppTheme.colors.surface, AppShapes.Pill),
        ) {
            AiSparkles(Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.assistant_title), style = AppTheme.typography.titleMedium)
            Text(stringResource(Res.string.assistant_subtitle), color = AppTheme.colors.textMuted, style = AppTheme.typography.small)
        }
        if (hasMessages) {
            // Одним значком: с надписью кнопка переносила название помощника на вторую строку.
            GlassIconButton(AppIcons.Refresh, stringResource(Res.string.assistant_new_chat), onNewChat)
        }
    }
}

@Composable
private fun Suggestions(onClick: (String) -> Unit) {
    val suggestions = listOf(
        stringResource(Res.string.assistant_suggestion_1),
        stringResource(Res.string.assistant_suggestion_2),
        stringResource(Res.string.assistant_suggestion_3),
    )

    // Справа, как сообщения покупателя: нажатие отправляет их от его имени.
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        suggestions.forEach { text -> ActionChip(text, onClick = { onClick(text) }) }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, names: LinkNames, onLinkClick: (String) -> Unit) {
    Bubble(message.role) {
        when (message.role) {
            ChatRole.User -> Text(message.text, color = AppTheme.colors.onAccent, style = AppTheme.typography.body)
            ChatRole.Assistant -> ReplyText(message.text, names, onLinkClick)
        }
    }
}

@Composable
private fun Bubble(role: ChatRole, content: @Composable () -> Unit) {
    val isUser = role == ChatRole.User

    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(
            Modifier
                .widthIn(max = maxWidth * BUBBLE_WIDTH_FRACTION)
                .background(if (isUser) AppTheme.colors.accent else AppTheme.colors.surface, AppShapes.Card)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            content()
        }
    }
}

/** Текст ответа: **жирное** выделено, ссылки подписаны по-человечески и открывают экраны приложения. */
@Composable
private fun ReplyText(text: String, names: LinkNames, onLinkClick: (String) -> Unit) {
    val parts = parseReply(text)
    val labels = parts.map { part -> (part as? ReplyPart.Link)?.let { it.label ?: linkLabel(parseSiteLink(it.url), names) } }
    val linkStyle = TextLinkStyles(
        SpanStyle(color = AppTheme.colors.text, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline),
    )

    val annotated = buildAnnotatedString {
        parts.forEachIndexed { index, part ->
            when (part) {
                is ReplyPart.Text -> if (part.isBold) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(part.text) }
                } else {
                    append(part.text)
                }
                is ReplyPart.Link -> withLink(LinkAnnotation.Clickable(part.url, linkStyle) { onLinkClick(part.url) }) {
                    append(labels[index])
                }
            }
        }
    }

    Text(annotated, style = AppTheme.typography.body)
}

@Composable
private fun linkLabel(link: SiteLink, names: LinkNames): String = when (link) {
    SiteLink.Home -> stringResource(Res.string.tab_home)
    is SiteLink.Catalog -> {
        val title = when {
            link.onlyDiscounted -> stringResource(Res.string.discounts)
            link.category != null -> names.categories[link.category] ?: stringResource(Res.string.tab_catalog)
            else -> stringResource(Res.string.tab_catalog)
        }
        val city = link.city?.let { names.cities[it] }

        listOfNotNull(title, city).joinToString(" · ")
    }
    is SiteLink.Search -> if (link.query.isBlank()) {
        stringResource(Res.string.search_field)
    } else {
        stringResource(Res.string.link_search, link.query)
    }
    SiteLink.Stores -> stringResource(Res.string.tab_stores)
    SiteLink.Favorites -> stringResource(Res.string.tab_favorites)
    is SiteLink.Product -> stringResource(Res.string.link_product)
    is SiteLink.Store -> stringResource(Res.string.open_store)
    is SiteLink.External -> link.url.substringAfter("://").removeSuffix("/").let {
        if (it.length > EXTERNAL_LABEL_LENGTH) it.take(EXTERNAL_LABEL_LENGTH) + "…" else it
    }
}

@Composable
private fun Typing() {
    Bubble(ChatRole.Assistant) {
        Text(
            text = stringResource(Res.string.assistant_typing),
            color = AppTheme.colors.textMuted,
            style = AppTheme.typography.body,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun ErrorRow(error: AppError, onRetry: () -> Unit) {
    val message = when (error) {
        AppError.Offline -> stringResource(Res.string.assistant_network)
        AppError.Busy -> stringResource(Res.string.assistant_busy)
        AppError.NotFound, AppError.InvalidRequest, AppError.Unexpected -> stringResource(Res.string.assistant_unavailable)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Text(
            text = message,
            color = AppTheme.colors.textMuted,
            style = AppTheme.typography.small,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        ActionChip(stringResource(Res.string.retry), onClick = onRetry, icon = AppIcons.Refresh)
    }
}

@Composable
private fun InputBar(draft: String, onDraftChange: (String) -> Unit, onSend: () -> Unit, canSend: Boolean) {
    val placeholder = stringResource(Res.string.assistant_placeholder)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = AppDimens.ScreenPadding, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppDimens.SearchBarHeight)
                .glass(AppShapes.Card)
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Box(Modifier.weight(1f).padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                if (draft.isEmpty()) {
                    Text(placeholder, color = AppTheme.colors.onGlassMuted, style = AppTheme.typography.body)
                }
                BasicTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    maxLines = 5,
                    textStyle = AppTheme.typography.body.copy(color = AppTheme.colors.text),
                    cursorBrush = SolidColor(AppTheme.colors.accent),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = placeholder },
                )
            }
            SendButton(enabled = canSend, onClick = onSend)
        }
        Text(
            text = stringResource(Res.string.assistant_disclaimer),
            color = AppTheme.colors.textMuted,
            style = AppTheme.typography.small,
            textAlign = TextAlign.Center,
        )
    }
}

/** Чёрный круг, как главная кнопка; пока писать нечего — бледный. */
@Composable
private fun SendButton(enabled: Boolean, onClick: () -> Unit, size: Dp = 36.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(AppDimens.RowHeight)
            .clip(AppShapes.Pill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .background(if (enabled) AppTheme.colors.accent else AppTheme.colors.line, AppShapes.Pill),
        ) {
            Icon(
                imageVector = AppIcons.ArrowUp,
                contentDescription = stringResource(Res.string.assistant_send),
                modifier = Modifier.size(18.dp),
                tint = if (enabled) AppTheme.colors.onAccent else AppTheme.colors.textMuted,
            )
        }
    }
}
