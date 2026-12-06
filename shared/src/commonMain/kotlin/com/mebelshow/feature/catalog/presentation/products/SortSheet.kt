package com.mebelshow.feature.catalog.presentation.products

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mebelshow.core.design.components.AppSheet
import com.mebelshow.core.design.components.ChoiceRow
import com.mebelshow.core.design.components.SheetContent
import com.mebelshow.feature.product.domain.ProductSort
import com.mebelshow.resources.Res
import com.mebelshow.resources.sort
import com.mebelshow.resources.sort_cheap
import com.mebelshow.resources.sort_discount
import com.mebelshow.resources.sort_expensive
import com.mebelshow.resources.sort_new
import com.mebelshow.resources.sort_recommended
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Без порядка сервер тоже начинает с рекомендуемых. */
internal val ProductSort?.label: StringResource
    get() = when (this) {
        null, ProductSort.Recommended -> Res.string.sort_recommended
        ProductSort.New -> Res.string.sort_new
        ProductSort.Cheap -> Res.string.sort_cheap
        ProductSort.Expensive -> Res.string.sort_expensive
        ProductSort.Discount -> Res.string.sort_discount
    }

@Composable
internal fun SortSheet(selected: ProductSort?, onChoose: (ProductSort) -> Unit, onDismiss: () -> Unit) {
    AppSheet(onDismiss) { close ->
        SortSheetContent(
            selected = selected,
            onChoose = { sort ->
                onChoose(sort)
                close()
            },
        )
    }
}

@Composable
internal fun SortSheetContent(selected: ProductSort?, onChoose: (ProductSort) -> Unit) {
    SheetContent(stringResource(Res.string.sort)) {
        Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
            ProductSort.entries.forEach { sort ->
                ChoiceRow(
                    text = stringResource(sort.label),
                    selected = sort == (selected ?: ProductSort.Recommended),
                    onClick = { onChoose(sort) },
                )
            }
        }
    }
}
