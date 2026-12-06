package com.mebelshow.feature.catalog.di

import com.mebelshow.feature.catalog.application.DropMissingFiltersUseCase
import com.mebelshow.feature.catalog.application.GetTopCategoriesUseCase
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.catalog.infrastructure.DataStoreCityChoice
import com.mebelshow.feature.catalog.infrastructure.KtorCatalogRepository
import com.mebelshow.feature.catalog.presentation.CatalogFilter
import com.mebelshow.feature.catalog.presentation.city.CityViewModel
import com.mebelshow.feature.catalog.presentation.home.HomeViewModel
import com.mebelshow.feature.catalog.presentation.products.CatalogViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val catalogModule = module {
    single<CatalogRepository> { KtorCatalogRepository(get(), get()) }
    single<CityChoice> { DataStoreCityChoice(get()) }
    single { CatalogFilter() }
    factory { GetTopCategoriesUseCase(get()) }
    factory { DropMissingFiltersUseCase(get(), get()) }
    viewModelOf(::HomeViewModel)
    viewModelOf(::CatalogViewModel)
    viewModelOf(::CityViewModel)
}
