package com.mebelshow.feature.favorites.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.feature.favorites.domain.FavoriteProducts
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Сердечки для всех экранов сразу: какие товары в избранном и как это поменять. */
class FavoriteMarksViewModel(private val favorites: FavoriteProducts) : ViewModel() {
    val slugs: StateFlow<Set<String>> = favorites.slugs
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun setFavorite(slug: String, isFavorite: Boolean) {
        viewModelScope.launch { favorites.setFavorite(slug, isFavorite) }
    }
}
