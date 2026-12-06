package com.mebelshow.feature.store.di

import com.mebelshow.feature.store.domain.StoreRepository
import com.mebelshow.feature.store.infrastructure.KtorStoreRepository
import com.mebelshow.feature.store.presentation.details.StoreViewModel
import com.mebelshow.feature.store.presentation.list.StoresViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val storeModule = module {
    single<StoreRepository> { KtorStoreRepository(get()) }
    viewModelOf(::StoresViewModel)
    viewModel { (slug: String) -> StoreViewModel(slug, get(), get(), get()) }
}
