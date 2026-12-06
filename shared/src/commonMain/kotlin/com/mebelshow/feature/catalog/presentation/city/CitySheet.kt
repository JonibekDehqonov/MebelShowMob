package com.mebelshow.feature.catalog.presentation.city

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.components.AppSheet
import com.mebelshow.core.design.components.ChoiceRow
import com.mebelshow.core.design.components.ErrorState
import com.mebelshow.core.design.components.LoadingState
import com.mebelshow.core.design.components.SheetContent
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.catalog.domain.City
import com.mebelshow.resources.Res
import com.mebelshow.resources.all_cities
import com.mebelshow.resources.choose_city
import org.jetbrains.compose.resources.stringResource

private val MessageModifier = Modifier.heightIn(min = 240.dp, max = 320.dp)

@Composable
internal fun CitySheet(state: CityUiState, viewModel: CityViewModel, onDismiss: () -> Unit) {
    // При запуске список мог не загрузиться: пробуем ещё раз.
    LaunchedEffect(Unit) { viewModel.load() }

    AppSheet(onDismiss) { close ->
        CitySheetContent(
            state = state,
            onChoose = { slug ->
                viewModel.choose(slug)
                close()
            },
            onRetry = viewModel::load,
        )
    }
}

@Composable
internal fun CitySheetContent(state: CityUiState, onChoose: (String?) -> Unit, onRetry: () -> Unit) {
    SheetContent(stringResource(Res.string.choose_city)) {
        when (val cities = state.cities) {
            UiState.Loading -> LoadingState(MessageModifier)
            is UiState.Error -> ErrorState(cities.error, onRetry, MessageModifier)
            is UiState.Content -> CityList(cities.value, state.selectedSlug, onChoose)
        }
    }
}

@Composable
private fun CityList(cities: List<City>, selectedSlug: String?, onChoose: (String?) -> Unit) {
    LazyColumn {
        item {
            ChoiceRow(
                text = stringResource(Res.string.all_cities),
                selected = selectedSlug == null,
                onClick = { onChoose(null) },
            )
        }
        items(cities, key = City::id) { city ->
            ChoiceRow(
                text = city.name,
                selected = city.slug == selectedSlug,
                onClick = { onChoose(city.slug) },
            )
        }
    }
}
