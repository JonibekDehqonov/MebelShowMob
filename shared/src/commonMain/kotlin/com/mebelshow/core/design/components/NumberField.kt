package com.mebelshow.core.design.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme

/**
 * Поле для целого числа. Лишние символы убирает [onValueChange].
 *
 * @param prefix короткая подпись внутри поля: «от».
 * @param description полная подпись для TalkBack и VoiceOver: «Цена от».
 */
@Composable
internal fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    prefix: String,
    placeholder: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val textStyle = AppTheme.typography.body

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = textStyle,
        prefix = { Text("$prefix ", style = textStyle) },
        placeholder = { Text(placeholder, style = textStyle) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        singleLine = true,
        shape = AppShapes.TextField,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.line,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedPlaceholderColor = colors.textMuted,
            unfocusedPlaceholderColor = colors.textMuted,
            focusedPrefixColor = colors.textMuted,
            unfocusedPrefixColor = colors.textMuted,
        ),
        modifier = modifier.semantics { contentDescription = description },
    )
}
