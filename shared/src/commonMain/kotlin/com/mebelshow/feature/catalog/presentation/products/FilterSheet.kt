package com.mebelshow.feature.catalog.presentation.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.components.AppSheet
import com.mebelshow.core.design.components.AppSwitch
import com.mebelshow.core.design.components.CategoryChip
import com.mebelshow.core.design.components.ErrorState
import com.mebelshow.core.design.components.LoadingState
import com.mebelshow.core.design.components.NumberField
import com.mebelshow.core.design.components.PrimaryButton
import com.mebelshow.core.design.components.SecondaryButton
import com.mebelshow.core.design.components.SectionAction
import com.mebelshow.core.design.components.SectionHeader
import com.mebelshow.core.design.components.SheetContent
import com.mebelshow.core.design.components.ToggleChip
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.FilterOptions
import com.mebelshow.feature.catalog.domain.PriceLimits
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.resources.Res
import com.mebelshow.resources.all
import com.mebelshow.resources.categories
import com.mebelshow.resources.color
import com.mebelshow.resources.filter
import com.mebelshow.resources.material
import com.mebelshow.resources.only_discounted
import com.mebelshow.resources.price
import com.mebelshow.resources.price_from
import com.mebelshow.resources.price_from_short
import com.mebelshow.resources.price_to
import com.mebelshow.resources.price_to_short
import com.mebelshow.resources.reset
import com.mebelshow.resources.show
import com.mebelshow.resources.show_all
import com.mebelshow.resources.show_less
import org.jetbrains.compose.resources.stringResource

/** Категорий почти пятьдесят: без этого до цены пришлось бы долго прокручивать. */
private const val COLLAPSED_CATEGORIES = 10

@Composable
internal fun FilterSheet(
    filter: ProductFilter,
    choices: FilterChoices,
    onLoadChoices: () -> Unit,
    onApply: (ProductFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by rememberSaveable(stateSaver = FilterDraftSaver) { mutableStateOf(filter.toDraft()) }

    LaunchedEffect(Unit) { onLoadChoices() }

    AppSheet(onDismiss) { close ->
        FilterSheetContent(
            draft = draft,
            choices = choices,
            onChange = { draft = it },
            onRetry = onLoadChoices,
            onShow = {
                onApply(draft.applyTo(filter))
                close()
            },
        )
    }
}

@Composable
internal fun FilterSheetContent(
    draft: FilterDraft,
    choices: FilterChoices,
    onChange: (FilterDraft) -> Unit,
    onRetry: () -> Unit,
    onShow: () -> Unit,
) {
    val options = (choices.options as? UiState.Content)?.value

    SheetContent(stringResource(Res.string.filter), Modifier.imePadding()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.SheetPadding)
                .padding(bottom = 16.dp),
        ) {
            OnlyDiscounted(draft.onlyDiscounted, onChange = { onChange(draft.copy(onlyDiscounted = it)) })
            PriceRange(draft, options?.prices, onChange)

            when (val categories = choices.categories) {
                UiState.Loading -> LoadingState(Modifier.heightIn(max = 80.dp))
                is UiState.Error -> ErrorState(categories.error, onRetry)
                is UiState.Content -> Categories(categories.value, draft, onChange)
            }
            // Ошибка одна на двоих: «Повторить» загрузит всё, чего не хватает.
            (choices.options as? UiState.Error)?.takeIf { choices.categories !is UiState.Error }?.let {
                ErrorState(it.error, onRetry)
            }
            if (options != null) {
                MaterialAndColor(options, draft, onChange)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.GridGap),
            modifier = Modifier.padding(horizontal = AppDimens.SheetPadding, vertical = 12.dp),
        ) {
            SecondaryButton(
                text = stringResource(Res.string.reset),
                onClick = { onChange(FilterDraft()) },
                enabled = draft != FilterDraft(),
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(stringResource(Res.string.show), onShow, Modifier.weight(1f))
        }
    }
}

@Composable
private fun OnlyDiscounted(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppDimens.RowHeight)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(
            text = stringResource(Res.string.only_discounted),
            style = AppTheme.typography.button,
            modifier = Modifier.weight(1f),
        )
        AppSwitch(checked, onCheckedChange = null)
    }
}

/** Валюты у полей нет: сервер считает пределы по всем странам сразу. */
@Composable
private fun PriceRange(draft: FilterDraft, limits: PriceLimits?, onChange: (FilterDraft) -> Unit) {
    FilterSection(stringResource(Res.string.price)) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.GridGap)) {
            NumberField(
                value = draft.minPrice,
                onValueChange = { onChange(draft.copy(minPrice = it.toPriceInput())) },
                prefix = stringResource(Res.string.price_from_short),
                placeholder = limits?.min?.toString().orEmpty(),
                description = stringResource(Res.string.price_from),
                modifier = Modifier.weight(1f),
            )
            NumberField(
                value = draft.maxPrice,
                onValueChange = { onChange(draft.copy(maxPrice = it.toPriceInput())) },
                prefix = stringResource(Res.string.price_to_short),
                placeholder = limits?.max?.toString().orEmpty(),
                description = stringResource(Res.string.price_to),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Categories(categories: List<Category>, draft: FilterDraft, onChange: (FilterDraft) -> Unit) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    // Выбранные видны и в свёрнутом списке. Набор не меняется, пока список не
    // развернут или не свернут заново: чип не должен исчезать из-под пальца.
    val alwaysShown = rememberSaveable(isExpanded) { draft.categories.toList() }
    val visible = categories.filterIndexed { index, category ->
        isExpanded || index < COLLAPSED_CATEGORIES || category.slug in alwaysShown
    }

    FilterSection(stringResource(Res.string.categories)) {
        Chips {
            visible.forEach { category ->
                ToggleChip(
                    text = category.name,
                    checked = category.slug in draft.categories,
                    onCheckedChange = { onChange(draft.withCategory(category.slug, it)) },
                )
            }
        }
        // Под списком, а не рядом с заголовком: крупным шрифтом они вместе не поместятся.
        if (categories.size > COLLAPSED_CATEGORIES) {
            SectionAction(
                text = if (isExpanded) {
                    stringResource(Res.string.show_less)
                } else {
                    stringResource(Res.string.show_all, categories.size)
                },
                onClick = { isExpanded = !isExpanded },
            )
        }
    }
}

@Composable
private fun MaterialAndColor(options: FilterOptions, draft: FilterDraft, onChange: (FilterDraft) -> Unit) {
    if (options.materials.isNotEmpty()) {
        OneOf(
            title = stringResource(Res.string.material),
            values = options.materials,
            selected = draft.material,
            onSelect = { onChange(draft.copy(material = it)) },
        )
    }
    if (options.colors.isNotEmpty()) {
        OneOf(
            title = stringResource(Res.string.color),
            values = options.colors,
            selected = draft.color,
            onSelect = { onChange(draft.copy(color = it)) },
        )
    }
}

/** Один вариант или «Все». */
@Composable
private fun OneOf(title: String, values: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    FilterSection(title) {
        Chips(Modifier.selectableGroup()) {
            CategoryChip(stringResource(Res.string.all), selected == null, onClick = { onSelect(null) })
            values.forEach { value ->
                CategoryChip(value, value == selected, onClick = { onSelect(value) })
            }
        }
    }
}

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionHeader(title)
        content()
    }
}

/** Между рядами зазора нет: его уже даёт 48-точечная зона нажатия чипа. */
@Composable
private fun Chips(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}
