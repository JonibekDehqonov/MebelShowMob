package com.mebelshow.core.presentation

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome

/** Состояние экрана с данными. Пустой список — это Content: что показать, решает сам экран. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    data class Content<T>(val value: T) : UiState<T>

    data class Error(val error: AppError) : UiState<Nothing>
}

fun <T> Outcome<T>.toUiState(): UiState<T> = when (this) {
    is Outcome.Success -> UiState.Content(value)
    is Outcome.Failure -> UiState.Error(error)
}
