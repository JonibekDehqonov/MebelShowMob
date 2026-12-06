package com.mebelshow.feature.product.presentation.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.components.AppSheet
import com.mebelshow.core.design.components.ButtonPadding
import com.mebelshow.core.design.components.GlassIconButton
import com.mebelshow.core.design.components.PrimaryButton
import com.mebelshow.core.design.components.SecondaryButton
import com.mebelshow.core.design.components.SheetContent
import com.mebelshow.core.design.components.icon
import com.mebelshow.core.design.components.typeLabel
import com.mebelshow.core.design.components.rememberButtonWidth
import com.mebelshow.core.design.glass.glass
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.ContactType
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.resources.Res
import com.mebelshow.resources.all_contacts
import com.mebelshow.resources.call
import com.mebelshow.resources.contacts_empty
import com.mebelshow.resources.contacts_of
import com.mebelshow.resources.route
import com.mebelshow.resources.write
import org.jetbrains.compose.resources.stringResource

/**
 * Закреплённая панель внизу, как на сайте в телефоне: позвонить, написать,
 * маршрут. Чёрная кнопка одна — главное действие.
 */
@Composable
internal fun ContactBar(actions: ContactActions, onOpen: (String) -> Unit, onAllContacts: () -> Unit) {
    val callLabel = stringResource(Res.string.call)
    val writeLabel = stringResource(if (actions.messenger != null) Res.string.write else Res.string.all_contacts)
    val onWrite: () -> Unit = actions.messenger?.let { messenger -> { onOpen(messenger.url) } } ?: onAllContacts
    val writeIcon = actions.messenger?.type?.icon ?: AppIcons.Message
    val buttonWidth = rememberButtonWidth()

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = AppDimens.BottomBarMargin, vertical = 10.dp),
    ) {
        val routeSlot = if (actions.routeUrl != null) RoundButtonSlot + BarGap else 0.dp
        val room = maxWidth - BarPadding * 2 - routeSlot
        val fit = if (actions.callUrl != null) {
            fitCallAndWrite(room, { icon, padding -> buttonWidth(callLabel, icon, padding) }) { padding ->
                buttonWidth(writeLabel, true, padding)
            }
        } else {
            fitWriteOnly(room) { icon, padding -> buttonWidth(writeLabel, icon, padding) }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(BarGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().glass(AppShapes.Pill).padding(BarPadding),
        ) {
            if (actions.callUrl != null) {
                PrimaryButton(
                    text = callLabel,
                    onClick = { onOpen(actions.callUrl) },
                    icon = AppIcons.Phone.takeIf { fit.primaryHasIcon },
                    padding = fit.padding,
                    modifier = Modifier.weight(1f),
                )
                if (fit.writeHasLabel) {
                    SecondaryButton(writeLabel, onWrite, Modifier.weight(1f), icon = writeIcon, padding = fit.padding)
                } else {
                    GlassIconButton(writeIcon, writeLabel, onClick = onWrite)
                }
            } else {
                PrimaryButton(
                    text = writeLabel,
                    onClick = onWrite,
                    icon = writeIcon.takeIf { fit.primaryHasIcon },
                    padding = fit.padding,
                    modifier = Modifier.weight(1f),
                )
            }

            actions.routeUrl?.let { url ->
                GlassIconButton(AppIcons.Route, stringResource(Res.string.route), onClick = { onOpen(url) })
            }
        }
    }
}

private val BarGap = 6.dp
private val BarPadding = 6.dp

/** Круглая кнопка вместе с полем для пальца: видно 36 dp, а места она занимает 48. */
private val RoundButtonSlot = 48.dp

/** Как кнопки уместились на панели. */
private data class BarFit(val padding: ButtonPadding, val primaryHasIcon: Boolean, val writeHasLabel: Boolean = true)

/**
 * Слово, разорванное на слоги («Позвонит-ь»), читается хуже, чем значок без подписи.
 * Поэтому на узком телефоне сперва сужаем поля, потом у «Написать» оставляем только значок,
 * и лишь затем убираем трубку у «Позвонить».
 */
private fun fitCallAndWrite(
    room: Dp,
    callWidth: (hasIcon: Boolean, padding: ButtonPadding) -> Dp,
    writeWidth: (padding: ButtonPadding) -> Dp,
): BarFit {
    ButtonPadding.entries.forEach { padding ->
        // Кнопки делят панель поровну, так что каждой должна хватить половина.
        val half = (room - BarGap) / 2
        if (callWidth(true, padding) <= half && writeWidth(padding) <= half) {
            return BarFit(padding, primaryHasIcon = true)
        }
    }
    val callRoom = room - RoundButtonSlot - BarGap

    return BarFit(
        padding = ButtonPadding.Compact,
        primaryHasIcon = callWidth(true, ButtonPadding.Compact) <= callRoom,
        writeHasLabel = false,
    )
}

private fun fitWriteOnly(room: Dp, writeWidth: (hasIcon: Boolean, padding: ButtonPadding) -> Dp): BarFit {
    ButtonPadding.entries.forEach { padding ->
        if (writeWidth(true, padding) <= room) {
            return BarFit(padding, primaryHasIcon = true)
        }
    }

    return BarFit(ButtonPadding.Compact, primaryHasIcon = false)
}

/** Короткое сообщение над панелью: «Артикул скопирован». Его же зачитывает экранный диктор. */
@Composable
internal fun Notice(text: String?) {
    // Последний текст держим, пока сообщение плавно исчезает.
    var shown by remember { mutableStateOf(text.orEmpty()) }
    if (text != null) {
        shown = text
    }

    AnimatedVisibility(text != null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = AppDimens.ScreenPadding), contentAlignment = Alignment.Center) {
            Text(
                text = shown,
                color = AppTheme.colors.onAccent,
                style = AppTheme.typography.body,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(AppTheme.colors.accent, AppShapes.PriceChip)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

