package com.mebelshow.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.cityToShow
import com.mebelshow.resources.Res
import com.mebelshow.resources.addresses
import com.mebelshow.resources.call
import com.mebelshow.resources.contacts_empty
import com.mebelshow.resources.route
import org.jetbrains.compose.resources.stringResource

private val IconBoxSize = 40.dp

/**
 * Все контакты салона в одном окне, как «Контакты» на сайте: телефоны и мессенджеры,
 * а ниже — адреса с кнопками «Позвонить» и «Маршрут».
 *
 * @param branchCallUrl телефон конкретного адреса; null — звонить некуда.
 */
@Composable
internal fun ContactsSheet(
    title: String,
    contacts: List<Contact>,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
    branches: List<Branch> = emptyList(),
    branchCallUrl: (Branch) -> String? = { null },
) {
    AppSheet(onDismiss) {
        SheetContent(title = title, modifier = Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (contacts.isEmpty() && branches.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.contacts_empty),
                        color = AppTheme.colors.textMuted,
                        style = AppTheme.typography.body,
                        modifier = Modifier.padding(horizontal = AppDimens.SheetPadding),
                    )
                }
                contacts.forEach { contact -> ContactRow(contact, onClick = { onOpen(contact.url) }) }

                if (branches.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.addresses, branches.size),
                        color = AppTheme.colors.textMuted,
                        style = AppTheme.typography.small,
                        modifier = Modifier.padding(
                            start = AppDimens.SheetPadding,
                            end = AppDimens.SheetPadding,
                            top = if (contacts.isEmpty()) 0.dp else 16.dp,
                            bottom = 4.dp,
                        ),
                    )
                    branches.forEach { branch -> BranchRow(branch, branchCallUrl(branch), onOpen) }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(contact: Contact, onClick: () -> Unit) {
    val isPhone = contact.type == ContactType.Phone

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppDimens.RowHeight + 12.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = AppDimens.SheetPadding, vertical = 8.dp),
    ) {
        IconBox(contact.type.icon, isAccent = isPhone)
        Column(Modifier.weight(1f)) {
            Text(contact.typeLabel(), style = AppTheme.typography.chip)
            Text(
                text = listOfNotNull(contact.value, contact.label).joinToString(" · "),
                color = AppTheme.colors.textMuted,
                style = AppTheme.typography.small,
            )
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, Modifier.size(18.dp), tint = AppTheme.colors.textMuted)
    }
}

/** Адрес и две круглые кнопки справа: строка не разрастается, сколько бы адресов ни было. */
@Composable
private fun BranchRow(branch: Branch, callUrl: String?, onOpen: (String) -> Unit) {
    val details = listOfNotNull(branch.cityToShow(), branch.workingHours).joinToString(" · ")

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppDimens.RowHeight + 12.dp)
            .padding(start = AppDimens.SheetPadding, end = AppDimens.SheetPadding / 2, top = 8.dp, bottom = 8.dp),
    ) {
        IconBox(AppIcons.Pin, isAccent = false)
        Column(Modifier.weight(1f)) {
            Text(branch.address, style = AppTheme.typography.chip)
            if (details.isNotEmpty()) {
                Text(details, color = AppTheme.colors.textMuted, style = AppTheme.typography.small)
            }
        }
        callUrl?.let { url -> RoundAction(AppIcons.Phone, stringResource(Res.string.call), onClick = { onOpen(url) }) }
        branch.mapUrl?.let { url -> RoundAction(AppIcons.Route, stringResource(Res.string.route), onClick = { onOpen(url) }) }
    }
}

@Composable
private fun IconBox(icon: ImageVector, isAccent: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(IconBoxSize)
            .background(if (isAccent) AppTheme.colors.accent else AppTheme.colors.surface, AppShapes.TextField),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (isAccent) AppTheme.colors.onAccent else AppTheme.colors.text,
        )
    }
}

/** Видно 40 dp, нажимается 48. */
@Composable
private fun RoundAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(IconBoxSize)
            .clip(AppShapes.Pill)
            .background(AppTheme.colors.surface)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
    ) {
        Icon(icon, contentDescription = label, Modifier.size(18.dp), tint = AppTheme.colors.text)
    }
}
