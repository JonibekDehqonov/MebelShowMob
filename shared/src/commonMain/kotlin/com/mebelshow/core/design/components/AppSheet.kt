package com.mebelshow.core.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import kotlinx.coroutines.launch

/**
 * Окно, которое выезжает снизу.
 *
 * @param content получает close: плавно закрывает окно. Без него окно исчезло бы рывком.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = AppShapes.Sheet,
        containerColor = AppTheme.colors.background,
        contentColor = AppTheme.colors.text,
    ) {
        content(close)
    }
}

/** Содержимое окна: заголовок остаётся на месте, остальное прокручивает [content]. */
@Composable
internal fun SheetContent(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = AppTheme.typography.titleLarge,
            modifier = Modifier
                .padding(horizontal = AppDimens.SheetPadding)
                .padding(bottom = 12.dp)
                .semantics { heading() },
        )
        content()
    }
}

/** Строка, когда выбирают одно из списка. Выбранная отмечена галочкой. */
@Composable
internal fun ChoiceRow(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AppDimens.RowHeight)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = AppDimens.SheetPadding, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = if (selected) AppTheme.typography.button else AppTheme.typography.body,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(AppIcons.Check, contentDescription = null, Modifier.size(20.dp), tint = AppTheme.colors.accent)
        }
    }
}
