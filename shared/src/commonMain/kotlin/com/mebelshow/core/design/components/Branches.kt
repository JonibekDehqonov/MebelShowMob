package com.mebelshow.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.cityToShow
import com.mebelshow.resources.Res
import com.mebelshow.resources.call
import com.mebelshow.resources.contact_email
import com.mebelshow.resources.contact_phone
import com.mebelshow.resources.contact_website
import com.mebelshow.resources.route
import org.jetbrains.compose.resources.stringResource

private val CardPadding = 16.dp

/** Текстовые блоки — на простом фоне, не на стекле: так их легко читать. */
@Composable
internal fun Modifier.surfaceCard() = fillMaxWidth()
    .background(AppTheme.colors.surface, AppShapes.Card)
    .padding(CardPadding)

/** Мелкая приглушённая подпись со значком: город, часы работы. */
@Composable
internal fun MetaItem(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, Modifier.size(14.dp), tint = AppTheme.colors.textMuted)
        Text(text, color = AppTheme.colors.textMuted, style = AppTheme.typography.small)
    }
}

/**
 * Один адрес салона: улица, город, часы и кнопки «Позвонить» и «Маршрут».
 * Карта на телефоне не рисуется: «Маршрут» открывает карты, которые у человека уже есть.
 */
@Composable
internal fun BranchItem(branch: Branch, callUrl: String?, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(branch.address, style = AppTheme.typography.body)

        val city = branch.cityToShow()
        // Пустой ряд всё равно занял бы отступ, и кнопки отъехали бы от адреса.
        if (city != null || branch.workingHours != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                city?.let { MetaItem(AppIcons.Pin, it) }
                branch.workingHours?.let { MetaItem(AppIcons.Clock, it) }
            }
        }

        if (callUrl != null || branch.mapUrl != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                callUrl?.let { url ->
                    ActionChip(stringResource(Res.string.call), onClick = { onOpen(url) }, icon = AppIcons.Phone)
                }
                branch.mapUrl?.let { url ->
                    ActionChip(stringResource(Res.string.route), onClick = { onOpen(url) }, icon = AppIcons.Route)
                }
            }
        }
    }
}

/** Мессенджеры и соцсети кнопками в ряд. */
@Composable
internal fun SocialChips(socials: List<Contact>, onOpen: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        socials.forEach { contact ->
            ActionChip(contact.typeLabel(), onClick = { onOpen(contact.url) }, icon = contact.type.icon)
        }
    }
}

@Composable
internal fun Contact.typeLabel(): String = when (type) {
    ContactType.Phone -> stringResource(Res.string.contact_phone)
    ContactType.Telegram -> "Telegram"
    ContactType.WhatsApp -> "WhatsApp"
    ContactType.Instagram -> "Instagram"
    ContactType.Email -> stringResource(Res.string.contact_email)
    ContactType.Website, ContactType.Other -> stringResource(Res.string.contact_website)
}

internal val ContactType.icon: ImageVector
    get() = when (this) {
        ContactType.Phone -> AppIcons.Phone
        ContactType.Telegram -> AppIcons.Telegram
        ContactType.WhatsApp -> AppIcons.WhatsApp
        ContactType.Instagram -> AppIcons.Instagram
        ContactType.Email -> AppIcons.Email
        ContactType.Website, ContactType.Other -> AppIcons.Globe
    }
