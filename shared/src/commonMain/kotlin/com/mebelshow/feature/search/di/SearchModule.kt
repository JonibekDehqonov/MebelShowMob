package com.mebelshow.feature.search.di

import com.mebelshow.feature.search.domain.PhotoSearch
import com.mebelshow.feature.search.domain.SearchHistory
import com.mebelshow.feature.search.infrastructure.DataStoreSearchHistory
import com.mebelshow.feature.search.infrastructure.KtorPhotoSearch
import com.mebelshow.feature.search.presentation.SearchViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

internal val searchModule = module {
    single<SearchHistory> { DataStoreSearchHistory(get()) }
    single<PhotoSearch> { KtorPhotoSearch(get()) }
    viewModel { (initialQuery: String) -> SearchViewModel(initialQuery, get(), get(), get(), get(), get()) }
}
