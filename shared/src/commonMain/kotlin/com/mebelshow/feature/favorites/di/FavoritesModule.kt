package com.mebelshow.feature.favorites.di

import com.mebelshow.feature.favorites.domain.FavoriteProducts
import com.mebelshow.feature.favorites.infrastructure.DataStoreFavoriteProducts
import com.mebelshow.feature.favorites.presentation.FavoriteMarksViewModel
import com.mebelshow.feature.favorites.presentation.FavoritesViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val favoritesModule = module {
    single<FavoriteProducts> { DataStoreFavoriteProducts(get()) }
    viewModelOf(::FavoriteMarksViewModel)
    viewModelOf(::FavoritesViewModel)
}
